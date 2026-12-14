package fr.antoinehory.greenbeedarts.data.playgames

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudSaveMergerTest {

    @Test
    fun merge_keepsMaxCounters_minFastest501_andUnionsWonModes() {
        val local = CloudSavePayload(
            updatedAtEpochMs = 1_000L,
            stats = mapOf(
                "VIRTUAL_DARTS" to PlayerStatsSnapshot(
                    matchesPlayed = 10,
                    matchesWon = 6,
                    totalDartsThrown = 420,
                    bestCheckout = 120,
                    count180s = 2,
                    segmentCounts = mapOf("T20" to 15, "D16" to 4),
                    fastest501Darts = 18,
                    bestHighScore = 410,
                    pubLegendWins = 1,
                    wonModes = setOf("X01", "CRICKET"),
                ),
            ),
            unlockedCosmeticIds = setOf("GREEN_BEE_CLASSIC"),
        )
        val remote = CloudSavePayload(
            updatedAtEpochMs = 2_000L,
            stats = mapOf(
                "VIRTUAL_DARTS" to PlayerStatsSnapshot(
                    matchesPlayed = 8,
                    matchesWon = 7,
                    totalDartsThrown = 500,
                    bestCheckout = 141,
                    count180s = 1,
                    segmentCounts = mapOf("T20" to 12, "DBULL" to 3),
                    fastest501Darts = 14,
                    bestHighScore = 390,
                    pubLegendWins = 3,
                    wonModes = setOf("CRICKET", "SHANGHAI"),
                ),
            ),
            unlockedCosmeticIds = setOf("BEENNESS_BRASS"),
        )

        val merged = CloudSaveMerger.merge(local, remote, nowEpochMs = 3_000L)
        val stats = merged.stats["VIRTUAL_DARTS"]
        assertNotNull(stats)
        assertEquals(10, stats?.matchesPlayed)
        assertEquals(7, stats?.matchesWon)
        assertEquals(500, stats?.totalDartsThrown)
        assertEquals(141, stats?.bestCheckout)
        assertEquals(2, stats?.count180s)
        assertEquals(14, stats?.fastest501Darts) // plus bas = meilleur
        assertEquals(410, stats?.bestHighScore)
        assertEquals(3, stats?.pubLegendWins)
        assertEquals(mapOf("T20" to 15, "D16" to 4, "DBULL" to 3), stats?.segmentCounts)
        assertEquals(setOf("X01", "CRICKET", "SHANGHAI"), stats?.wonModes)
        assertEquals(setOf("GREEN_BEE_CLASSIC", "BEENNESS_BRASS"), merged.unlockedCosmeticIds)
    }

    @Test
    fun merge_achievements_unionUnlock_earliestTimestamp_maxLifetime() {
        val local = CloudSavePayload(
            achievements = mapOf(
                "FIRST_POUR" to AchievementProgressSnapshot(true, 100L, 1, 12),
                "PUB_REGULAR" to AchievementProgressSnapshot(false, null, 340, 340),
            ),
        )
        val remote = CloudSavePayload(
            achievements = mapOf(
                "FIRST_POUR" to AchievementProgressSnapshot(true, 50L, 1, 8),
                "PUB_REGULAR" to AchievementProgressSnapshot(false, null, 520, 520),
                "THE_BIG_FISH" to AchievementProgressSnapshot(true, 200L, 1, 1),
            ),
        )

        val merged = CloudSaveMerger.merge(local, remote, nowEpochMs = 999L)
        val fp = merged.achievements["FIRST_POUR"]
        assertEquals(true, fp?.isUnlocked)
        assertEquals(50L, fp?.unlockedAtEpochMs)
        assertEquals(12, fp?.lifetimeCount)

        val pr = merged.achievements["PUB_REGULAR"]
        assertEquals(520, pr?.progressSteps)
        assertEquals(520, pr?.lifetimeCount)

        assertEquals(true, merged.achievements["THE_BIG_FISH"]?.isUnlocked)
    }

    @Test
    fun merge_favorites_lastWriteWins_andDeleteTombstonePropagates() {
        val favA = RulesFavoriteSnapshot("id-1", "Pub 301", "VIRTUAL_DARTS", "X01", "{}", 10L, 100L, isDeleted = false)
        val favADeleted = favA.copy(updatedAtEpochMs = 200L, isDeleted = true)
        val favB = RulesFavoriteSnapshot("id-2", "Fast Cricket", "REAL_BOARD_SCORER", "CRICKET", "{}", 20L, 150L, isDeleted = false)

        val merged = CloudSaveMerger.merge(
            local = CloudSavePayload(rulesFavorites = listOf(favA)),
            remote = CloudSavePayload(rulesFavorites = listOf(favADeleted, favB)),
        )

        assertEquals(2, merged.rulesFavorites.size)
        assertTrue(merged.rulesFavorites.first { it.id == "id-1" }.isDeleted)
        assertEquals("Fast Cricket", merged.rulesFavorites.first { it.id == "id-2" }.name)
    }

    @Test
    fun encodeAndDecode_roundTripPreservesPayload() {
        val original = CloudSavePayload(
            updatedAtEpochMs = 42_000L,
            stats = mapOf("VIRTUAL_DARTS" to PlayerStatsSnapshot(matchesPlayed = 3, count180s = 1)),
            achievements = mapOf("FIRST_POUR" to AchievementProgressSnapshot(true, 1000L, 1, 3)),
            unlockedCosmeticIds = setOf("GREEN_BEE_CLASSIC"),
        )
        val encoded = CloudSavePayload.encode(original)
        val decoded = CloudSavePayload.decodeOrNull(encoded)
        assertEquals(original, decoded)
    }
}
