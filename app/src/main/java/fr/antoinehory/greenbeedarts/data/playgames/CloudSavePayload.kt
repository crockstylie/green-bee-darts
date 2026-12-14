package fr.antoinehory.greenbeedarts.data.playgames

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.max
import kotlin.math.min

/**
 * Snapshot compact JSON (< 50 Ko) pour Google Play Jeux v2 (`SnapshotsClient`).
 * Conçu pour la fusion déterministe sans conflit ([CloudSaveMerger]).
 */
@Serializable
data class CloudSavePayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val updatedAtEpochMs: Long = 0L,
    val stats: Map<String, PlayerStatsSnapshot> = emptyMap(),
    val achievements: Map<String, AchievementProgressSnapshot> = emptyMap(),
    val rulesFavorites: List<RulesFavoriteSnapshot> = emptyList(),
    val unlockedCosmeticIds: Set<String> = emptySet(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val SNAPSHOT_NAME = "green_bee_darts_profile_v1"

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun encode(payload: CloudSavePayload): ByteArray =
            json.encodeToString(serializer(), payload).encodeToByteArray()

        fun decodeOrNull(bytes: ByteArray): CloudSavePayload? = runCatching {
            if (bytes.isEmpty()) return null
            json.decodeFromString(serializer(), bytes.decodeToString())
        }.getOrNull()
    }
}

@Serializable
data class PlayerStatsSnapshot(
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val totalDartsThrown: Int = 0,
    val totalPointsScored: Int = 0,
    val totalFirst9Points: Int = 0,
    val totalFirst9Darts: Int = 0,
    val bestCheckout: Int = 0,
    val count180s: Int = 0,
    val count140Plus: Int = 0,
    val count100Plus: Int = 0,
    val recent3da: List<Float> = emptyList(),
    val segmentCounts: Map<String, Int> = emptyMap(),
    val bestHighScore: Int = 0,
    val best501ThreeDaX100: Long = 0L,
    val fastest501Darts: Int? = null,
    val bobs27HighScore: Int = 0,
    val pubLegendWins: Int = 0,
    val wonModes: Set<String> = emptySet(),
)

@Serializable
data class AchievementProgressSnapshot(
    val isUnlocked: Boolean = false,
    val unlockedAtEpochMs: Long? = null,
    val progressSteps: Int = 0,
    val lifetimeCount: Int = 0,
)

@Serializable
data class RulesFavoriteSnapshot(
    val id: String,
    val name: String,
    val sessionType: String,
    val mode: String,
    val rulesJson: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val isDeleted: Boolean = false,
)

/**
 * Fusion déterministe sans conflit entre sauvegarde locale et distante (`PLAY_GAMES_SPEC.md` §5).
 */
object CloudSaveMerger {

    fun merge(
        local: CloudSavePayload,
        remote: CloudSavePayload,
        nowEpochMs: Long = max(local.updatedAtEpochMs, remote.updatedAtEpochMs),
    ): CloudSavePayload {
        val allScopes = local.stats.keys + remote.stats.keys
        val mergedStats = buildMap {
            for (scope in allScopes) {
                val l = local.stats[scope]
                val r = remote.stats[scope]
                val merged = when {
                    l != null && r != null -> mergeStats(l, r, preferRemoteHistory = remote.updatedAtEpochMs > local.updatedAtEpochMs)
                    l != null -> l
                    r != null -> r
                    else -> continue
                }
                put(scope, merged)
            }
        }

        val allAchIds = local.achievements.keys + remote.achievements.keys
        val mergedAchievements = buildMap {
            for (id in allAchIds) {
                val l = local.achievements[id]
                val r = remote.achievements[id]
                val merged = when {
                    l != null && r != null -> mergeAchievement(l, r)
                    l != null -> l
                    r != null -> r
                    else -> continue
                }
                put(id, merged)
            }
        }

        val mergedFavorites = mergeFavorites(local.rulesFavorites, remote.rulesFavorites)

        return CloudSavePayload(
            schemaVersion = max(local.schemaVersion, remote.schemaVersion),
            updatedAtEpochMs = nowEpochMs,
            stats = mergedStats,
            achievements = mergedAchievements,
            rulesFavorites = mergedFavorites,
            unlockedCosmeticIds = local.unlockedCosmeticIds + remote.unlockedCosmeticIds,
        )
    }

    private fun mergeStats(
        local: PlayerStatsSnapshot,
        remote: PlayerStatsSnapshot,
        preferRemoteHistory: Boolean,
    ): PlayerStatsSnapshot {
        val mergedSegments = (local.segmentCounts.keys + remote.segmentCounts.keys).associateWith { seg ->
            max(local.segmentCounts[seg] ?: 0, remote.segmentCounts[seg] ?: 0)
        }
        val history = when {
            remote.recent3da.size > local.recent3da.size -> remote.recent3da
            local.recent3da.size > remote.recent3da.size -> local.recent3da
            preferRemoteHistory -> remote.recent3da
            else -> local.recent3da
        }.takeLast(30)

        return PlayerStatsSnapshot(
            matchesPlayed = max(local.matchesPlayed, remote.matchesPlayed),
            matchesWon = max(local.matchesWon, remote.matchesWon),
            totalDartsThrown = max(local.totalDartsThrown, remote.totalDartsThrown),
            totalPointsScored = max(local.totalPointsScored, remote.totalPointsScored),
            totalFirst9Points = max(local.totalFirst9Points, remote.totalFirst9Points),
            totalFirst9Darts = max(local.totalFirst9Darts, remote.totalFirst9Darts),
            bestCheckout = max(local.bestCheckout, remote.bestCheckout),
            count180s = max(local.count180s, remote.count180s),
            count140Plus = max(local.count140Plus, remote.count140Plus),
            count100Plus = max(local.count100Plus, remote.count100Plus),
            recent3da = history,
            segmentCounts = mergedSegments,
            bestHighScore = max(local.bestHighScore, remote.bestHighScore),
            best501ThreeDaX100 = max(local.best501ThreeDaX100, remote.best501ThreeDaX100),
            fastest501Darts = minNonNull(local.fastest501Darts, remote.fastest501Darts),
            bobs27HighScore = max(local.bobs27HighScore, remote.bobs27HighScore),
            pubLegendWins = max(local.pubLegendWins, remote.pubLegendWins),
            wonModes = local.wonModes + remote.wonModes,
        )
    }

    private fun mergeAchievement(
        local: AchievementProgressSnapshot,
        remote: AchievementProgressSnapshot,
    ): AchievementProgressSnapshot {
        val isUnlocked = local.isUnlocked || remote.isUnlocked
        val unlockedAt = if (isUnlocked) {
            minNonNull(local.unlockedAtEpochMs, remote.unlockedAtEpochMs)
        } else {
            null
        }
        return AchievementProgressSnapshot(
            isUnlocked = isUnlocked,
            unlockedAtEpochMs = unlockedAt,
            progressSteps = max(local.progressSteps, remote.progressSteps),
            lifetimeCount = max(local.lifetimeCount, remote.lifetimeCount),
        )
    }

    private fun mergeFavorites(
        local: List<RulesFavoriteSnapshot>,
        remote: List<RulesFavoriteSnapshot>,
    ): List<RulesFavoriteSnapshot> {
        val byId = linkedMapOf<String, RulesFavoriteSnapshot>()
        for (fav in local) byId[fav.id] = fav
        for (fav in remote) {
            val existing = byId[fav.id]
            if (existing == null || fav.updatedAtEpochMs > existing.updatedAtEpochMs) {
                byId[fav.id] = fav
            } else if (fav.updatedAtEpochMs == existing.updatedAtEpochMs && fav.isDeleted && !existing.isDeleted) {
                // Déterministe en cas d'égalité de timestamp : la suppression l'emporte.
                byId[fav.id] = fav
            }
        }
        return byId.values.sortedByDescending { it.updatedAtEpochMs }
    }

    private fun minNonNull(a: Int?, b: Int?): Int? = when {
        a == null -> b
        b == null -> a
        else -> min(a, b)
    }

    private fun minNonNull(a: Long?, b: Long?): Long? = when {
        a == null -> b
        b == null -> a
        else -> min(a, b)
    }
}
