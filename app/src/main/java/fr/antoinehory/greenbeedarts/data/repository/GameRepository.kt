package fr.antoinehory.greenbeedarts.data.repository

import android.app.Activity
import fr.antoinehory.greenbeedarts.data.local.AppDatabase
import fr.antoinehory.greenbeedarts.data.local.MatchSerialization
import fr.antoinehory.greenbeedarts.data.local.entity.AchievementEntity
import fr.antoinehory.greenbeedarts.data.local.entity.PendingPlayEventEntity
import fr.antoinehory.greenbeedarts.data.local.entity.PlayerStatsEntity
import fr.antoinehory.greenbeedarts.data.local.entity.RulesFavoriteEntity
import fr.antoinehory.greenbeedarts.data.local.entity.SavedMatchEntity
import fr.antoinehory.greenbeedarts.data.playgames.AchievementProgressSnapshot
import fr.antoinehory.greenbeedarts.data.playgames.CloudSavePayload
import fr.antoinehory.greenbeedarts.data.playgames.CloudSyncResult
import fr.antoinehory.greenbeedarts.data.playgames.PlayGamesService
import fr.antoinehory.greenbeedarts.data.playgames.PlayerStatsSnapshot
import fr.antoinehory.greenbeedarts.data.playgames.RulesFavoriteSnapshot
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementEvaluationResult
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementId
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementProgress
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementType
import fr.antoinehory.greenbeedarts.domain.achievement.LeaderboardId
import fr.antoinehory.greenbeedarts.domain.achievement.PlayEventId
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
import kotlin.math.max
import kotlin.math.min

/**
 * Orchestrateur SSOT Room pour la persistance locale & la sync Google Play Jeux v2 :
 * - Sauvegarde/reprise automatique des parties
 * - Statistiques séparées Virtuel vs Mode Compteur (humains uniquement)
 * - 25 Succès (compteurs infinis + file d'attente hors-ligne)
 * - 6 Classements, 8 Événements et Sauvegarde Cloud Snapshots
 * - Favoris nommés de règles (tombstone pour fusion Cloud)
 */
class GameRepository(
    private val database: AppDatabase,
    private val playGamesService: PlayGamesService? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val matchDao = database.matchDao()
    private val statsDao = database.statsDao()
    private val favoriteDao = database.rulesFavoriteDao()
    private val achievementDao = database.achievementDao()
    private val pendingEventDao = database.pendingPlayEventDao()

    fun observeLatestInProgress(): Flow<SavedMatchSummary?> =
        matchDao.observeLatestInProgress().map { it?.toSummary() }

    fun observeFinishedMatches(): Flow<List<SavedMatchSummary>> =
        matchDao.observeFinishedMatches().map { list -> list.map { it.toSummary() } }

    fun observeStats(scope: PlaySessionType): Flow<ScopeStatsSummary> =
        statsDao.observeByScope(scope.name).map { entity -> entity?.toSummary() ?: ScopeStatsSummary(scope) }

    fun observeFavorites(): Flow<List<SavedRulesFavorite>> =
        favoriteDao.observeAll().map { list -> list.map { it.toDomain() } }

    /**
     * Observe toujours les 25 succès dans l'ordre officiel, fusionnés avec l'état Room local.
     */
    fun observeAchievements(): Flow<List<AchievementProgress>> =
        achievementDao.observeAll().map { rows ->
            val byId = rows.associateBy { it.id }
            AchievementId.entries
                .sortedBy { it.displayOrder }
                .map { achId ->
                    val row = byId[achId.name]
                    AchievementProgress(
                        id = achId,
                        isUnlocked = row?.isUnlocked ?: false,
                        unlockedAtEpochMs = row?.unlockedAtEpochMs,
                        progressSteps = row?.progressSteps ?: 0,
                        lifetimeCount = row?.lifetimeCount ?: 0,
                        syncedWithPlayGames = row?.syncedWithPlayGames ?: true,
                    )
                }
        }

    suspend fun loadMatchState(matchId: String): MatchState? = withContext(Dispatchers.IO) {
        val entity = matchDao.getById(matchId) ?: return@withContext null
        MatchSerialization.decodeMatch(entity.payloadJson)
    }

    suspend fun getWonModes(scope: PlaySessionType): Set<GameModeId> = withContext(Dispatchers.IO) {
        val raw = statsDao.getByScope(scope.name)?.wonModesJson ?: return@withContext emptySet()
        decodeStringSet(raw).mapNotNull { name -> GameModeId.entries.firstOrNull { it.name == name } }.toSet()
    }

    suspend fun getAllWonModes(): Set<GameModeId> = withContext(Dispatchers.IO) {
        getWonModes(PlaySessionType.VIRTUAL_DARTS) + getWonModes(PlaySessionType.REAL_BOARD_SCORER)
    }

    suspend fun getVirtualStatsRecords(): Triple<Int, Int, Int?> = withContext(Dispatchers.IO) {
        val v = statsDao.getByScope(PlaySessionType.VIRTUAL_DARTS.name)
        Triple(v?.count180s ?: 0, v?.pubLegendWins ?: 0, v?.fastest501Darts)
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

    /**
     * Applique un résultat d'évaluation de succès/événements/classements dans Room immédiatement,
     * puis tente une synchronisation silencieuse avec Google Play Jeux si connecté.
     * Retourne uniquement les succès nouvellement débloqués (pour `AchievementToastBanner`).
     */
    suspend fun applyAchievementEvaluation(
        result: AchievementEvaluationResult,
        sessionType: PlaySessionType,
        activity: Activity? = null,
    ): List<AchievementProgress> = withContext(Dispatchers.IO) {
        if (result.isEmpty && result.newlyWonMode == null && !result.beatPubLegend &&
            result.fast501Darts == null && result.best501ThreeDaX100 == null &&
            result.highScoreValue == null && result.bobs27Value == null
        ) {
            return@withContext emptyList()
        }

        val now = clockMs()
        val newlyUnlocked = mutableListOf<AchievementProgress>()

        // 1. Mise à jour des enregistrements / modes gagnés sur PlayerStatsEntity
        if (result.newlyWonMode != null || result.beatPubLegend ||
            result.fast501Darts != null || result.best501ThreeDaX100 != null ||
            result.highScoreValue != null || result.bobs27Value != null
        ) {
            val current = statsDao.getByScope(sessionType.name) ?: PlayerStatsEntity(scope = sessionType.name)
            val wonModes = decodeStringSet(current.wonModesJson).toMutableSet()
            result.newlyWonMode?.let { wonModes.add(it.name) }

            val newFastest = when {
                result.fast501Darts == null -> current.fastest501Darts
                current.fastest501Darts == null -> result.fast501Darts
                else -> min(current.fastest501Darts, result.fast501Darts)
            }

            statsDao.upsert(
                current.copy(
                    bestHighScore = max(current.bestHighScore, result.highScoreValue ?: 0),
                    best501ThreeDaX100 = max(current.best501ThreeDaX100, result.best501ThreeDaX100 ?: 0L),
                    fastest501Darts = newFastest,
                    bobs27HighScore = max(current.bobs27HighScore, result.bobs27Value ?: 0),
                    pubLegendWins = current.pubLegendWins + if (result.beatPubLegend) 1 else 0,
                    wonModesJson = encodeStringSet(wonModes),
                ),
            )
        }

        // 2. Mise à jour des 25 succès dans Room (file d'attente syncedWithPlayGames = false)
        val affectedIds = result.unlockedIds +
            result.incrementalDeltas.keys +
            result.lifetimeDeltas.keys +
            result.absoluteSteps.keys

        for (achId in affectedIds) {
            val existing = achievementDao.getById(achId.name) ?: AchievementEntity(id = achId.name)
            val lifetimeDelta = result.lifetimeDeltas[achId] ?: 0
            val newLifetime = existing.lifetimeCount + lifetimeDelta

            val incDelta = result.incrementalDeltas[achId] ?: 0
            val absStep = result.absoluteSteps[achId]
            val candidateSteps = when {
                absStep != null -> max(existing.progressSteps, absStep)
                incDelta > 0 -> existing.progressSteps + incDelta
                else -> existing.progressSteps
            }.coerceAtMost(achId.targetSteps)

            val shouldUnlock = achId in result.unlockedIds ||
                (achId.type == AchievementType.INCREMENTAL && candidateSteps >= achId.targetSteps)
            val isNowUnlocked = existing.isUnlocked || shouldUnlock
            val becameUnlockedNow = !existing.isUnlocked && isNowUnlocked
            val progressChanged = candidateSteps > existing.progressSteps

            val needsSync = !existing.syncedWithPlayGames || becameUnlockedNow || progressChanged
            val updated = existing.copy(
                isUnlocked = isNowUnlocked,
                unlockedAtEpochMs = if (becameUnlockedNow) now else existing.unlockedAtEpochMs,
                progressSteps = if (isNowUnlocked && achId.type == AchievementType.STANDARD) 1 else candidateSteps,
                lifetimeCount = newLifetime,
                syncedWithPlayGames = !needsSync,
            )
            achievementDao.upsert(updated)

            if (becameUnlockedNow) {
                newlyUnlocked += AchievementProgress(
                    id = achId,
                    isUnlocked = true,
                    unlockedAtEpochMs = updated.unlockedAtEpochMs,
                    progressSteps = updated.progressSteps,
                    lifetimeCount = updated.lifetimeCount,
                    syncedWithPlayGames = updated.syncedWithPlayGames,
                )
            }
        }

        // 3. Mise en file d'attente hors-ligne des événements Play Jeux
        for ((eventId, delta) in result.eventsToIncrement) {
            if (delta <= 0) continue
            val existing = pendingEventDao.getById(eventId.name)
            pendingEventDao.upsert(
                PendingPlayEventEntity(
                    eventId = eventId.name,
                    pendingDelta = (existing?.pendingDelta ?: 0) + delta,
                ),
            )
        }

        // 4. Sync immédiate silencieuse si Play Jeux est connecté
        if (activity != null && playGamesService?.connectionState?.value?.isAuthenticated == true) {
            replayPendingSyncInternal(activity)
            for ((lbId, score) in result.leaderboardScores) {
                playGamesService.submitLeaderboardScore(activity, lbId, score)
            }
        }

        newlyUnlocked
    }

    /**
     * Rejoue tous les succès/événements hors-ligne et les meilleurs scores de classements.
     */
    suspend fun replayPendingSync(activity: Activity): Int = withContext(Dispatchers.IO) {
        replayPendingSyncInternal(activity)
    }

    private suspend fun replayPendingSyncInternal(activity: Activity): Int {
        val service = playGamesService ?: return 0
        if (!service.connectionState.value.isAuthenticated) return 0

        var syncedCount = 0
        val pendingAchievements = achievementDao.getPendingSync()
        for (row in pendingAchievements) {
            val achId = AchievementId.entries.firstOrNull { it.name == row.id } ?: continue
            val ok = if (achId.type == AchievementType.INCREMENTAL) {
                val stepsOk = if (row.progressSteps > 0) {
                    service.setAchievementSteps(activity, achId, row.progressSteps)
                } else {
                    true
                }
                val unlockOk = if (row.isUnlocked) service.unlockAchievement(activity, achId) else true
                stepsOk && unlockOk
            } else if (row.isUnlocked) {
                service.unlockAchievement(activity, achId)
            } else {
                true
            }
            if (ok) {
                achievementDao.markSynced(row.id)
                syncedCount++
            }
        }

        val pendingEvents = pendingEventDao.getAllPending()
        for (ev in pendingEvents) {
            val eventId = PlayEventId.entries.firstOrNull { it.name == ev.eventId } ?: continue
            if (service.incrementEvent(activity, eventId, ev.pendingDelta)) {
                pendingEventDao.deleteById(ev.eventId)
                syncedCount++
            }
        }

        // Soumission de sécurité des meilleurs records virtuels courants
        val virtual = statsDao.getByScope(PlaySessionType.VIRTUAL_DARTS.name)
        if (virtual != null) {
            if (virtual.bestHighScore > 0) {
                service.submitLeaderboardScore(activity, LeaderboardId.BEST_HIGH_SCORE, virtual.bestHighScore.toLong())
            }
            if (virtual.best501ThreeDaX100 > 0L) {
                service.submitLeaderboardScore(activity, LeaderboardId.BEST_501_3DART_AVERAGE, virtual.best501ThreeDaX100)
            }
            virtual.fastest501Darts?.takeIf { it >= 9 }?.let {
                service.submitLeaderboardScore(activity, LeaderboardId.FASTEST_501_DARTS, it.toLong())
            }
            if (virtual.count180s > 0) {
                service.submitLeaderboardScore(activity, LeaderboardId.TOTAL_180S, virtual.count180s.toLong())
            }
            if (virtual.bobs27HighScore > 0) {
                service.submitLeaderboardScore(activity, LeaderboardId.BOBS_27_HIGH_SCORE, virtual.bobs27HighScore.toLong())
            }
            if (virtual.pubLegendWins > 0) {
                service.submitLeaderboardScore(activity, LeaderboardId.PUB_LEGEND_WINS, virtual.pubLegendWins.toLong())
            }
        }

        return syncedCount
    }

    /**
     * Exécute une synchronisation complète du Snapshot Cloud avec fusion déterministe
     * puis persiste le résultat fusionné dans Room.
     */
    suspend fun syncCloudSave(activity: Activity): CloudSyncResult = withContext(Dispatchers.IO) {
        val service = playGamesService ?: return@withContext CloudSyncResult.NotAuthenticated
        val localPayload = buildCloudSavePayload()
        val result = service.syncCloudSave(activity, localPayload)
        if (result is CloudSyncResult.Success) {
            applyCloudSavePayload(result.mergedPayload)
            replayPendingSyncInternal(activity)
        }
        result
    }

    suspend fun buildCloudSavePayload(): CloudSavePayload = withContext(Dispatchers.IO) {
        val scopes = listOf(PlaySessionType.VIRTUAL_DARTS.name, PlaySessionType.REAL_BOARD_SCORER.name)
        val statsMap = buildMap {
            for (scope in scopes) {
                val entity = statsDao.getByScope(scope) ?: continue
                put(
                    scope,
                    PlayerStatsSnapshot(
                        matchesPlayed = entity.matchesPlayed,
                        matchesWon = entity.matchesWon,
                        totalDartsThrown = entity.totalDartsThrown,
                        totalPointsScored = entity.totalPointsScored,
                        totalFirst9Points = entity.totalFirst9Points,
                        totalFirst9Darts = entity.totalFirst9Darts,
                        bestCheckout = entity.bestCheckout,
                        count180s = entity.count180s,
                        count140Plus = entity.count140Plus,
                        count100Plus = entity.count100Plus,
                        recent3da = MatchSerialization.decodeFloatList(entity.recent3daJson),
                        segmentCounts = MatchSerialization.decodeStringIntMap(entity.segmentCountsJson),
                        bestHighScore = entity.bestHighScore,
                        best501ThreeDaX100 = entity.best501ThreeDaX100,
                        fastest501Darts = entity.fastest501Darts,
                        bobs27HighScore = entity.bobs27HighScore,
                        pubLegendWins = entity.pubLegendWins,
                        wonModes = decodeStringSet(entity.wonModesJson),
                    ),
                )
            }
        }

        val achMap = achievementDao.getAll().associate { row ->
            row.id to AchievementProgressSnapshot(
                isUnlocked = row.isUnlocked,
                unlockedAtEpochMs = row.unlockedAtEpochMs,
                progressSteps = row.progressSteps,
                lifetimeCount = row.lifetimeCount,
            )
        }

        val favSnapshots = favoriteDao.getAllIncludingDeleted().map { fav ->
            RulesFavoriteSnapshot(
                id = fav.id,
                name = fav.name,
                sessionType = fav.sessionType,
                mode = fav.mode,
                rulesJson = fav.rulesJson,
                createdAtEpochMs = fav.createdAtEpochMs,
                updatedAtEpochMs = fav.updatedAtEpochMs,
                isDeleted = fav.isDeleted,
            )
        }

        val unlockedCosmetics = statsDao.getByScope(PlaySessionType.VIRTUAL_DARTS.name)
            ?.unlockedCosmeticsJson
            ?.let { decodeStringSet(it) }
            ?: emptySet()

        CloudSavePayload(
            updatedAtEpochMs = clockMs(),
            stats = statsMap,
            achievements = achMap,
            rulesFavorites = favSnapshots,
            unlockedCosmeticIds = unlockedCosmetics,
        )
    }

    private suspend fun applyCloudSavePayload(merged: CloudSavePayload) {
        val cosmeticJson = encodeStringSet(merged.unlockedCosmeticIds)
        for ((scope, snap) in merged.stats) {
            val existingHeatmap = statsDao.getByScope(scope)?.heatmapPointsJson ?: "[]"
            statsDao.upsert(
                PlayerStatsEntity(
                    scope = scope,
                    matchesPlayed = snap.matchesPlayed,
                    matchesWon = snap.matchesWon,
                    totalDartsThrown = snap.totalDartsThrown,
                    totalPointsScored = snap.totalPointsScored,
                    totalFirst9Points = snap.totalFirst9Points,
                    totalFirst9Darts = snap.totalFirst9Darts,
                    bestCheckout = snap.bestCheckout,
                    count180s = snap.count180s,
                    count140Plus = snap.count140Plus,
                    count100Plus = snap.count100Plus,
                    recent3daJson = MatchSerialization.encodeFloatList(snap.recent3da),
                    segmentCountsJson = MatchSerialization.encodeStringIntMap(snap.segmentCounts),
                    heatmapPointsJson = existingHeatmap,
                    bestHighScore = snap.bestHighScore,
                    best501ThreeDaX100 = snap.best501ThreeDaX100,
                    fastest501Darts = snap.fastest501Darts,
                    bobs27HighScore = snap.bobs27HighScore,
                    pubLegendWins = snap.pubLegendWins,
                    wonModesJson = encodeStringSet(snap.wonModes),
                    unlockedCosmeticsJson = if (scope == PlaySessionType.VIRTUAL_DARTS.name) cosmeticJson else "[]",
                ),
            )
        }

        val achEntities = merged.achievements.mapNotNull { (id, snap) ->
            if (AchievementId.entries.none { it.name == id }) return@mapNotNull null
            val existing = achievementDao.getById(id)
            AchievementEntity(
                id = id,
                isUnlocked = snap.isUnlocked,
                unlockedAtEpochMs = snap.unlockedAtEpochMs,
                progressSteps = snap.progressSteps,
                lifetimeCount = snap.lifetimeCount,
                syncedWithPlayGames = existing?.syncedWithPlayGames ?: true,
            )
        }
        if (achEntities.isNotEmpty()) achievementDao.upsertAll(achEntities)

        val favEntities = merged.rulesFavorites.map { fav ->
            RulesFavoriteEntity(
                id = fav.id,
                name = fav.name,
                sessionType = fav.sessionType,
                mode = fav.mode,
                rulesJson = fav.rulesJson,
                createdAtEpochMs = fav.createdAtEpochMs,
                updatedAtEpochMs = fav.updatedAtEpochMs,
                isDeleted = fav.isDeleted,
            )
        }
        if (favEntities.isNotEmpty()) favoriteDao.upsertAll(favEntities)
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
            isDeleted = false,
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
        favoriteDao.markDeleted(id, clockMs())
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

    private fun decodeStringSet(raw: String): Set<String> = runCatching {
        MatchSerialization.json.decodeFromString<List<String>>(raw).toSet()
    }.getOrDefault(emptySet())

    private fun encodeStringSet(values: Set<String>): String =
        MatchSerialization.json.encodeToString(values.toList().sorted())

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
        private fun titleCaseEnum(raw: String): String =
            raw.lowercase().split('_').joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }

        fun buildMatchTitle(rules: DartRulesConfig): String = when (rules.mode) {
            GameModeId.X01 -> "${rules.x01StartScore} ${titleCaseEnum(rules.x01OutMode.name)}"
            GameModeId.CRICKET -> "Cricket ${titleCaseEnum(rules.cricketMode.name)}"
            GameModeId.AROUND_THE_CLOCK -> "Around the Clock"
            GameModeId.SHANGHAI -> "Shanghai ${rules.shanghaiStartRound}-${rules.shanghaiEndRound}"
            GameModeId.KILLER -> "Killer (${rules.killerStartingLives} lives)"
            GameModeId.HALVE_IT -> "Halve-It"
            GameModeId.BOBS_27 -> "Bob's 27"
            GameModeId.HIGH_SCORE -> "High Score (${rules.highScoreVisits})"
            GameModeId.CUSTOM -> rules.customName.ifBlank { "Custom ${titleCaseEnum(rules.customBaseType.name)}" }
        }
    }
}
