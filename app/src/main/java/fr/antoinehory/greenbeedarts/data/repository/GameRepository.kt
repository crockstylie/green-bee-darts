package fr.antoinehory.greenbeedarts.data.repository

import fr.antoinehory.greenbeedarts.data.local.AppDatabase
import fr.antoinehory.greenbeedarts.data.local.MatchSerialization
import fr.antoinehory.greenbeedarts.data.local.entity.PlayerStatsEntity
import fr.antoinehory.greenbeedarts.data.local.entity.RulesFavoriteEntity
import fr.antoinehory.greenbeedarts.data.local.entity.SavedMatchEntity
import fr.antoinehory.greenbeedarts.domain.model.HeatmapPoint
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.model.SavedMatchSummary
import fr.antoinehory.greenbeedarts.domain.model.SavedRulesFavorite
import fr.antoinehory.greenbeedarts.domain.model.ScopeStatsSummary
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Orchestrateur SSOT Room pour la persistance locale :
 * - Sauvegarde/reprise automatique des parties
 * - Statistiques séparées Virtuel vs Mode Compteur (humains uniquement)
 * - Favoris nommés de règles (Standard ou Custom)
 */
class GameRepository(
    private val database: AppDatabase,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val matchDao = database.matchDao()
    private val statsDao = database.statsDao()
    private val favoriteDao = database.rulesFavoriteDao()

    fun observeLatestInProgress(): Flow<SavedMatchSummary?> =
        matchDao.observeLatestInProgress().map { it?.toSummary() }

    fun observeFinishedMatches(): Flow<List<SavedMatchSummary>> =
        matchDao.observeFinishedMatches().map { list -> list.map { it.toSummary() } }

    fun observeStats(scope: PlaySessionType): Flow<ScopeStatsSummary> =
        statsDao.observeByScope(scope.name).map { entity -> entity?.toSummary() ?: ScopeStatsSummary(scope) }

    fun observeFavorites(): Flow<List<SavedRulesFavorite>> =
        favoriteDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun loadMatchState(matchId: String): MatchState? = withContext(Dispatchers.IO) {
        val entity = matchDao.getById(matchId) ?: return@withContext null
        MatchSerialization.decodeMatch(entity.payloadJson)
    }

    suspend fun saveMatchProgress(
        state: MatchState,
        recordFinishedStats: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        val now = clockMs()
        val isFinished = state.status == MatchStatus.MATCH_FINISHED
        val title = buildMatchTitle(state.rules)
        val playerNames = state.players.joinToString(" vs ") { it.name }
        val scoresPreview = state.players.joinToString(" • ") { "${it.name}: ${it.score}" }

        val entity = SavedMatchEntity(
            matchId = state.matchId,
            sessionType = state.sessionType.name,
            mode = state.rules.mode.name,
            title = title,
            playerNamesSummary = playerNames,
            scoresPreview = scoresPreview,
            winnerName = state.winner?.name,
            isFinished = isFinished,
            payloadJson = MatchSerialization.encodeMatch(state),
            updatedAtEpochMs = now,
        )
        matchDao.upsert(entity)

        if (isFinished && recordFinishedStats) {
            recordMatchStats(state)
        }
    }

    suspend fun deleteMatch(matchId: String) = withContext(Dispatchers.IO) {
        matchDao.deleteById(matchId)
    }

    suspend fun clearFinishedHistory() = withContext(Dispatchers.IO) {
        matchDao.clearFinishedHistory()
    }

    suspend fun saveFavorite(
        name: String,
        rules: DartRulesConfig,
        sessionType: PlaySessionType,
        existingId: String? = null,
    ): SavedRulesFavorite = withContext(Dispatchers.IO) {
        val now = clockMs()
        val trimmed = name.trim().ifEmpty { buildMatchTitle(rules) }
        val existing = existingId?.let { favoriteDao.getById(it) }
        val id = existing?.id ?: UUID.randomUUID().toString()
        val entity = RulesFavoriteEntity(
            id = id,
            name = trimmed.take(32),
            sessionType = sessionType.name,
            mode = rules.mode.name,
            rulesJson = MatchSerialization.encodeRules(rules),
            createdAtEpochMs = existing?.createdAtEpochMs ?: now,
            updatedAtEpochMs = now,
        )
        favoriteDao.upsert(entity)
        entity.toDomain()
    }

    suspend fun duplicateFavorite(favorite: SavedRulesFavorite): SavedRulesFavorite = withContext(Dispatchers.IO) {
        saveFavorite(
            name = "${favorite.name.take(26)} (2)",
            rules = favorite.rules,
            sessionType = favorite.sessionType,
            existingId = null,
        )
    }

    suspend fun deleteFavorite(id: String) = withContext(Dispatchers.IO) {
        favoriteDao.deleteById(id)
    }

    suspend fun resetStats(scope: PlaySessionType?) = withContext(Dispatchers.IO) {
        if (scope == null) statsDao.resetAll()
        else statsDao.resetScope(scope.name)
    }

    private suspend fun recordMatchStats(state: MatchState) {
        val humanPlayers = state.players.filter { it.type == PlayerType.HUMAN }
        if (humanPlayers.isEmpty()) return

        val scopeKey = state.sessionType.name
        val current = statsDao.getByScope(scopeKey) ?: PlayerStatsEntity(scope = scopeKey)
        val humanIds = humanPlayers.map { it.id }.toSet()

        val primaryHuman = humanPlayers.first()
        val matchWonByHuman = state.winnerId != null && state.winnerId in humanIds
        val dartsAdded = humanPlayers.sumOf { it.totalDartsThrown }
        val pointsAdded = humanPlayers.sumOf { it.totalPointsScored }
        val f9PointsAdded = humanPlayers.sumOf { it.first9Points }
        val f9DartsAdded = humanPlayers.sumOf { it.first9Darts }

        var c180 = 0
        var c140 = 0
        var c100 = 0
        var bestCheckout = current.bestCheckout

        val segmentCounts = MatchSerialization.decodeStringIntMap(current.segmentCountsJson).toMutableMap()
        val heatmap = MatchSerialization.decodeHeatmapPoints(current.heatmapPointsJson).toMutableList()

        val humanVisits = state.history.filter { it.playerId in humanIds }
        for (visit in humanVisits) {
            if (!visit.wasBust) {
                when {
                    visit.netScore >= 180 -> c180++
                    visit.netScore >= 140 -> c140++
                    visit.netScore >= 100 -> c100++
                }
                if (visit.wasCheckout && state.rules.mode == GameModeId.X01 && visit.netScore > bestCheckout) {
                    bestCheckout = visit.netScore
                }
            }
            for (dart in visit.throws) {
                if (dart.wasBounceOut || dart.wasRobinHood) continue
                val key = dart.segment.label
                segmentCounts[key] = (segmentCounts[key] ?: 0) + 1
                val ix = dart.impactX
                val iy = dart.impactY
                if (ix != null && iy != null) {
                    heatmap.add(HeatmapPoint(ix, iy, 1))
                }
            }
        }

        // Conserve les 400 derniers impacts pour garder la Heatmap rapide et légère
        val trimmedHeatmap = if (heatmap.size > 400) heatmap.takeLast(400) else heatmap
        val recent3da = MatchSerialization.decodeFloatList(current.recent3daJson).toMutableList()
        recent3da.add(primaryHuman.threeDartAverage)
        val trimmed3da = if (recent3da.size > 30) recent3da.takeLast(30) else recent3da

        statsDao.upsert(
            current.copy(
                matchesPlayed = current.matchesPlayed + 1,
                matchesWon = current.matchesWon + if (matchWonByHuman) 1 else 0,
                totalDartsThrown = current.totalDartsThrown + dartsAdded,
                totalPointsScored = current.totalPointsScored + pointsAdded,
                totalFirst9Points = current.totalFirst9Points + f9PointsAdded,
                totalFirst9Darts = current.totalFirst9Darts + f9DartsAdded,
                bestCheckout = bestCheckout,
                count180s = current.count180s + c180,
                count140Plus = current.count140Plus + c140,
                count100Plus = current.count100Plus + c100,
                recent3daJson = MatchSerialization.encodeFloatList(trimmed3da),
                segmentCountsJson = MatchSerialization.encodeStringIntMap(segmentCounts),
                heatmapPointsJson = MatchSerialization.encodeHeatmapPoints(trimmedHeatmap),
            ),
        )
    }

    private fun SavedMatchEntity.toSummary(): SavedMatchSummary {
        val decoded = MatchSerialization.decodeMatch(payloadJson)
        return SavedMatchSummary(
            matchId = matchId,
            sessionType = PlaySessionType.entries.firstOrNull { it.name == sessionType }
                ?: PlaySessionType.VIRTUAL_DARTS,
            mode = GameModeId.entries.firstOrNull { it.name == mode } ?: GameModeId.X01,
            title = title,
            playerNames = playerNamesSummary.split(" vs ").filter { it.isNotBlank() },
            scoresPreview = scoresPreview,
            winnerName = winnerName,
            isFinished = isFinished,
            updatedAtEpochMs = updatedAtEpochMs,
            visits = decoded?.history ?: emptyList(),
        )
    }

    private fun PlayerStatsEntity.toSummary(): ScopeStatsSummary =
        ScopeStatsSummary(
            scope = PlaySessionType.entries.firstOrNull { it.name == scope } ?: PlaySessionType.VIRTUAL_DARTS,
            matchesPlayed = matchesPlayed,
            matchesWon = matchesWon,
            totalDartsThrown = totalDartsThrown,
            totalPointsScored = totalPointsScored,
            totalFirst9Points = totalFirst9Points,
            totalFirst9Darts = totalFirst9Darts,
            bestCheckout = bestCheckout,
            count180s = count180s,
            count140Plus = count140Plus,
            count100Plus = count100Plus,
            averageHistory3da = MatchSerialization.decodeFloatList(recent3daJson),
            segmentCounts = MatchSerialization.decodeStringIntMap(segmentCountsJson),
            heatmapPoints = MatchSerialization.decodeHeatmapPoints(heatmapPointsJson),
        )

    private fun RulesFavoriteEntity.toDomain(): SavedRulesFavorite =
        SavedRulesFavorite(
            id = id,
            name = name,
            rules = MatchSerialization.decodeRules(rulesJson),
            sessionType = PlaySessionType.entries.firstOrNull { it.name == sessionType }
                ?: PlaySessionType.VIRTUAL_DARTS,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs,
        )

    companion object {
        fun buildMatchTitle(rules: DartRulesConfig): String = when (rules.mode) {
            GameModeId.X01 -> "${rules.x01StartScore} ${rules.x01OutMode.name.replace('_', ' ')}"
            GameModeId.CRICKET -> "Cricket ${rules.cricketMode.name.replace('_', ' ')}"
            GameModeId.AROUND_THE_CLOCK -> "Around the Clock"
            GameModeId.SHANGHAI -> "Shanghai ${rules.shanghaiStartRound}-${rules.shanghaiEndRound}"
            GameModeId.KILLER -> "Killer (${rules.killerStartingLives} lives)"
            GameModeId.HALVE_IT -> "Halve-It"
            GameModeId.BOBS_27 -> "Bob's 27"
            GameModeId.HIGH_SCORE -> "High Score (${rules.highScoreVisits})"
            GameModeId.CUSTOM -> rules.customName.ifBlank { "Custom ${rules.customBaseType.name}" }
        }
    }
}
