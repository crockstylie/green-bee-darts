package fr.antoinehory.greenbeedarts.domain.achievement

import fr.antoinehory.greenbeedarts.domain.board.DartPhysicsConfig
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.rules.DartRuleEngine
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementEvaluatorTest {

    private val engine = DartRuleEngine()

    @Test
    fun catalog_has25Achievements_exact1000Xp_andUniqueIds() {
        assertEquals(25, AchievementId.entries.size)
        assertEquals(1000, AchievementId.entries.sumOf { it.xpPoints })
        assertEquals(25, AchievementId.entries.map { it.xmlKey }.distinct().size)
        assertEquals(25, AchievementId.entries.map { it.fallbackPlayGamesId }.distinct().size)
        assertEquals(6, LeaderboardId.entries.size)
        assertEquals(6, LeaderboardId.entries.map { it.fallbackPlayGamesId }.distinct().size)
        assertEquals(8, PlayEventId.entries.size)
        assertEquals(8, PlayEventId.entries.map { it.fallbackPlayGamesId }.distinct().size)
    }

    @Test
    fun botThrow_neverTriggersAchievementsOrEvents() {
        val state = engine.createMatch(
            matchId = "m1",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quick501(),
            players = listOf(PlayerState("b1", "Paddy", PlayerType.BOT, botDifficulty = DifficultyLevel.PUB_LEGEND)),
        )
        val t20 = DartSegment(20, RingType.TRIPLE)
        val after = engine.applyThrow(state, t20)
        val res = AchievementEvaluator.evaluateThrow(state, after, DartThrowRecord(t20, 60))

        assertTrue(res.isEmpty)
    }

    @Test
    fun scorerMode_neverUnlocksVirtualOnlyAchievements() {
        val state = engine.createMatch(
            matchId = "m2",
            sessionType = PlaySessionType.REAL_BOARD_SCORER,
            rules = DartRulesConfig.quick501(),
            players = listOf(PlayerState("p1", "Crock", PlayerType.HUMAN)),
        )
        val t20 = DartSegment(20, RingType.TRIPLE)
        val s1 = engine.applyThrow(state, t20)
        val s2 = engine.applyThrow(s1, t20)
        val s3 = engine.applyThrow(s2, t20)
        val res = AchievementEvaluator.evaluateThrow(s2, s3, DartThrowRecord(t20, 60))

        assertTrue(res.isEmpty)
    }

    @Test
    fun virtual180_unlocksOnTheOche_TonUp_Ton40_And180() {
        val t20 = DartSegment(20, RingType.TRIPLE)
        var state = engine.createMatch(
            matchId = "m3",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quick501(),
            players = listOf(PlayerState("p1", "Crock", PlayerType.HUMAN)),
        )
        state = engine.applyThrow(state, t20)
        state = engine.applyThrow(state, t20)
        val beforeThird = state
        state = engine.applyThrow(state, t20)

        val res = AchievementEvaluator.evaluateThrow(beforeThird, state, DartThrowRecord(t20, 60))
        assertTrue(AchievementId.ON_THE_OCHE in res.unlockedIds)
        assertTrue(AchievementId.TON_UP in res.unlockedIds)
        assertTrue(AchievementId.TON_40 in res.unlockedIds)
        assertTrue(AchievementId.ONE_HUNDRED_AND_EIGHTY in res.unlockedIds)
        assertEquals(1, res.eventsToIncrement[PlayEventId.ONE_EIGHTIES_SCORED])
        assertEquals(1, res.incrementalDeltas[AchievementId.PUB_REGULAR])
    }

    @Test
    fun bigFish170Checkout_unlocksSecretAchievementAndEvent() {
        val base = engine.createMatch(
            matchId = "m4",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quick501(),
            players = listOf(PlayerState("p1", "Crock", PlayerType.HUMAN)),
        )
        val ready = base.copy(players = listOf(base.players.first().copy(score = 170)))
        val t20 = DartSegment(20, RingType.TRIPLE)
        val dBull = DartSegment(25, RingType.DOUBLE_BULL)
        var s = engine.applyThrow(ready, t20)
        s = engine.applyThrow(s, t20)
        val beforeFinal = s
        s = engine.applyThrow(s, dBull)

        val res = AchievementEvaluator.evaluateThrow(beforeFinal, s, DartThrowRecord(dBull, 50))
        assertEquals(MatchStatus.MATCH_FINISHED, s.status)
        assertTrue(AchievementId.THE_BIG_FISH in res.unlockedIds)
        assertTrue(AchievementId.TON_CHECKOUT in res.unlockedIds)
        assertEquals(1, res.eventsToIncrement[PlayEventId.CHECKOUTS_COMPLETED])
        assertEquals(1, res.eventsToIncrement[PlayEventId.BULLSEYES_HIT])
    }

    @Test
    fun cricketWhiteHorse_unlocksOnThreeDistinctOpenTriples() {
        val t20 = DartSegment(20, RingType.TRIPLE)
        val t19 = DartSegment(19, RingType.TRIPLE)
        val t18 = DartSegment(18, RingType.TRIPLE)
        var state = engine.createMatch(
            matchId = "m5",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quickCricket(),
            players = listOf(PlayerState("p1", "Crock", PlayerType.HUMAN)),
        )
        state = engine.applyThrow(state, t20)
        state = engine.applyThrow(state, t19)
        val beforeThird = state
        state = engine.applyThrow(state, t18)

        val res = AchievementEvaluator.evaluateThrow(beforeThird, state, DartThrowRecord(t18, 54))
        assertTrue(AchievementId.WHITE_HORSE in res.unlockedIds)
    }

    @Test
    fun robinHoodAndWireBounce_respectPhysicsToggles() {
        val disabledRules = DartRulesConfig.quick501().copy(
            physicsConfig = DartPhysicsConfig(wireBounceEnabled = false, dartCollisionEnabled = false),
        )
        val sOff = engine.createMatch("m6", PlaySessionType.VIRTUAL_DARTS, disabledRules, listOf(PlayerState("p1", "Crock")))
        val afterOff = engine.applyThrow(sOff, DartSegment(20, RingType.SINGLE_OUTER), wasBounceOut = true, wasRobinHood = true)
        val resOff = AchievementEvaluator.evaluateThrow(sOff, afterOff, DartThrowRecord(DartSegment(20, RingType.SINGLE_OUTER), 0, wasBounceOut = true, wasRobinHood = true))
        assertFalse(AchievementId.ROBIN_HOOD in resOff.unlockedIds)
        assertFalse(AchievementId.CURSE_OF_THE_WIRE in resOff.unlockedIds)

        val enabledRules = DartRulesConfig.quick501().copy(
            physicsConfig = DartPhysicsConfig(wireBounceEnabled = true, dartCollisionEnabled = true),
        )
        val sOn = engine.createMatch("m7", PlaySessionType.VIRTUAL_DARTS, enabledRules, listOf(PlayerState("p1", "Crock")))
        val afterOn = engine.applyThrow(sOn, DartSegment(20, RingType.SINGLE_OUTER), wasBounceOut = true, wasRobinHood = true)
        val resOn = AchievementEvaluator.evaluateThrow(sOn, afterOn, DartThrowRecord(DartSegment(20, RingType.SINGLE_OUTER), 0, wasBounceOut = true, wasRobinHood = true))
        assertTrue(AchievementId.ROBIN_HOOD in resOn.unlockedIds)
        assertTrue(AchievementId.CURSE_OF_THE_WIRE in resOn.unlockedIds)
        assertEquals(1, resOn.eventsToIncrement[PlayEventId.WIRE_BOUNCEOUTS])
    }

    @Test
    fun matchFinished_scorerIncrementsChalkKeeperOnly_notVirtualLeaderboards() {
        val base = engine.createMatch(
            matchId = "m8",
            sessionType = PlaySessionType.REAL_BOARD_SCORER,
            rules = DartRulesConfig.quickCricket(),
            players = listOf(PlayerState("p1", "Crock"), PlayerState("p2", "Sean")),
        )
        val finished = base.copy(status = MatchStatus.MATCH_FINISHED, winnerId = "p1")
        val res = AchievementEvaluator.evaluateMatchFinished(
            state = finished,
            usedSensorAim = true,
            previouslyWonModes = emptySet(),
            total180sAfterMatch = 5,
            pubLegendWinsAfterMatch = 2,
        )

        assertTrue(AchievementId.FIRST_POUR in res.unlockedIds)
        assertTrue(AchievementId.A_ROUND_FOR_FRIENDS in res.unlockedIds)
        assertEquals(1, res.incrementalDeltas[AchievementId.CHALK_KEEPER])
        assertFalse(AchievementId.CRICKET_MASTER in res.unlockedIds)
        assertFalse(AchievementId.STEADY_HAND in res.unlockedIds)
        assertTrue(res.leaderboardScores.isEmpty())
    }

    @Test
    fun matchFinished_virtualBeatPubLegendWithSensor_unlocksAllAndSubmitsLeaderboards() {
        val rules = DartRulesConfig.quick501(difficulty = DifficultyLevel.PUB_LEGEND)
        val base = engine.createMatch(
            matchId = "m9",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = rules,
            players = listOf(
                PlayerState("p1", "Crock", PlayerType.HUMAN, totalDartsThrown = 15, totalPointsScored = 501),
                PlayerState("b1", "MacNamara", PlayerType.BOT, botDifficulty = DifficultyLevel.PUB_LEGEND),
            ),
        )
        val finished = base.copy(
            players = base.players.map {
                if (it.id == "p1") it.copy(totalDartsThrown = 15, totalPointsScored = 501) else it
            },
            status = MatchStatus.MATCH_FINISHED,
            winnerId = "p1",
        )
        val res = AchievementEvaluator.evaluateMatchFinished(
            state = finished,
            usedSensorAim = true,
            previouslyWonModes = setOf(GameModeId.CRICKET, GameModeId.KILLER, GameModeId.SHANGHAI, GameModeId.HIGH_SCORE),
            total180sAfterMatch = 3,
            pubLegendWinsAfterMatch = 4,
        )

        assertTrue(AchievementId.BEENNESS_LEGEND in res.unlockedIds)
        assertTrue(AchievementId.STEADY_HAND in res.unlockedIds)
        assertTrue(AchievementId.RULE_CONNOISSEUR in res.unlockedIds)
        assertEquals(5, res.absoluteSteps[AchievementId.RULE_CONNOISSEUR])
        assertEquals(15L, res.leaderboardScores[LeaderboardId.FASTEST_501_DARTS])
        assertEquals(3L, res.leaderboardScores[LeaderboardId.TOTAL_180S])
        assertEquals(5L, res.leaderboardScores[LeaderboardId.PUB_LEGEND_WINS])
    }

    @Test
    fun masteryRanks_followSpecThresholds() {
        assertEquals(MasteryRank.NONE, MasteryRank.fromLifetimeCount(0))
        assertEquals(MasteryRank.COPPER, MasteryRank.fromLifetimeCount(1))
        assertEquals(MasteryRank.BRASS, MasteryRank.fromLifetimeCount(5))
        assertEquals(MasteryRank.SILVER, MasteryRank.fromLifetimeCount(15))
        assertEquals(MasteryRank.GOLD, MasteryRank.fromLifetimeCount(50))
        assertEquals(MasteryRank.BEENNESS_RESERVE, MasteryRank.fromLifetimeCount(100))
    }
}
