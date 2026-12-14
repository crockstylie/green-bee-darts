package fr.antoinehory.greenbeedarts.domain.rules

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Lot2RuleHandlersTest {

    private fun twoPlayers() = listOf(
        PlayerState(id = "p1", name = "Crock"),
        PlayerState(id = "p2", name = "Sean"),
    )

    @Test
    fun aroundTheClock_skipBonusAndFinish() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(
            mode = GameModeId.AROUND_THE_CLOCK,
            atcOrder = AroundTheClockOrder.ASC_1_20,
            atcSkipBonus = true,
            atcRingFilter = AllowedRingFilter.ALL,
        )
        var state = engine.createMatch("m1", PlaySessionType.VIRTUAL_DARTS, rules, listOf(PlayerState("p1", "Crock")))
        assertEquals(listOf(VariantTargetSpec.number(1)), engine.recommendedTargets(state))

        // Triple 1 avance de 3 cases (1 -> 4)
        state = engine.applyThrow(state, DartSegment.triple(1))
        assertEquals(3, state.currentPlayer.targetIndex)
        assertEquals(listOf(VariantTargetSpec.number(4)), engine.recommendedTargets(state))

        // Double 4 avance de 2 cases (4 -> 6)
        state = engine.applyThrow(state, DartSegment.double(4))
        assertEquals(5, state.currentPlayer.targetIndex)

        // Rater la cible active n'avance pas
        state = engine.applyThrow(state, DartSegment.single(20))
        assertEquals(5, state.currentPlayer.targetIndex)
    }

    @Test
    fun aroundTheClock_doublesOnlyFilter() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(
            mode = GameModeId.AROUND_THE_CLOCK,
            atcRingFilter = AllowedRingFilter.DOUBLES_ONLY,
        )
        var state = engine.createMatch("m2", PlaySessionType.VIRTUAL_DARTS, rules, listOf(PlayerState("p1", "Crock")))
        state = engine.applyThrow(state, DartSegment.single(1))
        assertEquals(0, state.currentPlayer.targetIndex)
        state = engine.applyThrow(state, DartSegment.double(1))
        assertEquals(1, state.currentPlayer.targetIndex)
    }

    @Test
    fun shanghai_instantWinWhenSingleDoubleTripleHit() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(
            mode = GameModeId.SHANGHAI,
            shanghaiStartRound = 1,
            shanghaiEndRound = 7,
            shanghaiInstantWin = true,
        )
        var state = engine.createMatch("m3", PlaySessionType.VIRTUAL_DARTS, rules, twoPlayers())
        state = engine.applyThrow(state, DartSegment.single(1))
        state = engine.applyThrow(state, DartSegment.double(1))
        state = engine.applyThrow(state, DartSegment.triple(1))

        assertEquals(MatchStatus.MATCH_FINISHED, state.status)
        assertEquals("p1", state.winnerId)
        assertTrue(state.lastFeedback is RuleFeedbackEvent.Shanghai)
        assertEquals(6, state.players.first().score)
    }

    @Test
    fun killer_chargeAttackAndEliminateWithSuicideOption() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(
            mode = GameModeId.KILLER,
            killerStartingLives = 2,
            killerChargeOnDoubleOnly = true,
            killerSelfHitSuicide = true,
        )
        var state = engine.createMatch("m4", PlaySessionType.VIRTUAL_DARTS, rules, twoPlayers(), randomSeed = 7L)
        val p1Num = state.players[0].killerNumber
        val p2Num = state.players[1].killerNumber
        assertNotNull(p1Num)
        assertNotNull(p2Num)

        // Charge P1 sur double de son numéro (2 vies -> Killer)
        state = engine.applyThrow(state, DartSegment.double(p1Num!!))
        assertEquals(1, state.players[0].killerLives)
        assertFalse(state.players[0].isKiller)
        state = engine.applyThrow(state, DartSegment.double(p1Num))
        assertEquals(2, state.players[0].killerLives)
        assertTrue(state.players[0].isKiller)

        // Suicide sur propre numéro réduit de 1 vie
        state = engine.applyThrow(state, DartSegment.double(p1Num))
        assertEquals(1, state.players[0].killerLives)

        // P2 charge 2 vies, P1 l'attaque puis P2 est éliminé
        state = engine.advanceVisit(state)
        state = engine.applyThrow(state, DartSegment.double(p2Num!!))
        state = engine.applyThrow(state, DartSegment.double(p2Num))
        assertTrue(state.players[1].isKiller)

        state = engine.advanceVisit(state)
        state = engine.applyThrow(state, DartSegment.double(p2Num))
        assertEquals(1, state.players[1].killerLives)
        state = engine.applyThrow(state, DartSegment.double(p2Num))
        assertTrue(state.players[1].isEliminated)
        assertEquals(MatchStatus.MATCH_FINISHED, state.status)
        assertEquals("p1", state.winnerId)
    }

    @Test
    fun halveIt_hitsScoreAndEmptyVisitHalves() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(
            mode = GameModeId.HALVE_IT,
            halveItSequence = listOf(VariantTargetSpec.number(15), VariantTargetSpec.ANY_DOUBLE),
            halveItPenaltyPercent = 50,
        )
        var state = engine.createMatch("m5", PlaySessionType.VIRTUAL_DARTS, rules, listOf(PlayerState("p1", "Crock")))
        state = engine.applyThrow(state, DartSegment.triple(15))
        assertEquals(45, state.currentPlayer.score)
        state = engine.advanceVisit(state)

        // Aucun double touché sur la 2e volée -> 45 / 2 = 22
        state = engine.applyThrow(state, DartSegment.single(20))
        state = engine.applyThrow(state, DartSegment.single(20))
        state = engine.applyThrow(state, DartSegment.single(20))
        assertEquals(22, state.currentPlayer.score)
        assertTrue(state.lastFeedback is RuleFeedbackEvent.Halved)

        state = engine.advanceVisit(state)
        assertEquals(MatchStatus.MATCH_FINISHED, state.status)
        assertEquals("p1", state.winnerId)
    }

    @Test
    fun bobs27_scoresDoubleAndEliminatesAtZeroOrBelow() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(
            mode = GameModeId.BOBS_27,
            bobs27StartScore = 27,
            bobs27Elimination = true,
        )
        var state = engine.createMatch("m6", PlaySessionType.VIRTUAL_DARTS, rules, listOf(PlayerState("p1", "Crock")))
        // Rate D1 -> 27 - 2 = 25
        state = engine.applyThrow(state, DartSegment.MISS)
        state = engine.applyThrow(state, DartSegment.MISS)
        state = engine.applyThrow(state, DartSegment.MISS)
        assertEquals(25, state.currentPlayer.score)

        // Touche D2 -> 25 + 4 = 29
        state = engine.advanceVisit(state)
        state = engine.applyThrow(state, DartSegment.double(2))
        assertEquals(29, state.currentPlayer.score)
    }

    @Test
    fun bobs27_eliminatesSoloWhenScoreDropsToZero() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(
            mode = GameModeId.BOBS_27,
            bobs27StartScore = 2,
            bobs27Elimination = true,
        )
        var state = engine.createMatch("m6b", PlaySessionType.VIRTUAL_DARTS, rules, listOf(PlayerState("p1", "Crock")))
        state = engine.applyThrow(state, DartSegment.MISS)
        state = engine.applyThrow(state, DartSegment.MISS)
        state = engine.applyThrow(state, DartSegment.MISS)
        assertEquals(0, state.currentPlayer.score)
        assertTrue(state.currentPlayer.isEliminated)
        assertEquals(MatchStatus.MATCH_FINISHED, state.status)
    }

    @Test
    fun highScore_countsMultiplierBonusAndFinishesAfterConfiguredVisits() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(
            mode = GameModeId.HIGH_SCORE,
            highScoreVisits = 1,
            highScoreMultiplierBonus = true,
        )
        var state = engine.createMatch("m7", PlaySessionType.VIRTUAL_DARTS, rules, twoPlayers())
        state = engine.applyThrow(state, DartSegment.triple(20)) // 60 + 20 = 80
        state = engine.applyThrow(state, DartSegment.double(20)) // 40 + 10 = 50
        state = engine.applyThrow(state, DartSegment.single(20)) // 20
        assertEquals(150, state.currentPlayer.score)
        state = engine.advanceVisit(state)

        state = engine.applyThrow(state, DartSegment.single(1))
        state = engine.advanceVisit(state)
        assertEquals(MatchStatus.MATCH_FINISHED, state.status)
        assertEquals("p1", state.winnerId)
    }

    @Test
    fun custom_sequenceWithRingFilterAndPenalty() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(
            mode = GameModeId.CUSTOM,
            customBaseType = CustomBaseType.SEQUENCE,
            customAllowedRing = AllowedRingFilter.DOUBLES_ONLY,
            customMissPenaltyPercent = 50,
            customTargets = listOf(VariantTargetSpec.number(20), VariantTargetSpec.number(19)),
        )
        var state = engine.createMatch("m8", PlaySessionType.VIRTUAL_DARTS, rules, listOf(PlayerState("p1", "Crock")))
        state = engine.applyThrow(state, DartSegment.single(20)) // Ignoré car Doubles Only
        assertEquals(0, state.currentPlayer.score)
        state = engine.applyThrow(state, DartSegment.double(20))
        assertEquals(40, state.currentPlayer.score)
        state = engine.advanceVisit(state)

        // Aucun D19 -> 40 divisé par 2 = 20
        state = engine.applyThrow(state, DartSegment.MISS)
        state = engine.applyThrow(state, DartSegment.MISS)
        state = engine.applyThrow(state, DartSegment.MISS)
        assertEquals(20, state.currentPlayer.score)
        state = engine.advanceVisit(state)
        assertEquals(MatchStatus.MATCH_FINISHED, state.status)
    }

    @Test
    fun undoRestoresPreviousStateInNewVariants() {
        val engine = DartRuleEngine()
        val rules = DartRulesConfig(mode = GameModeId.AROUND_THE_CLOCK)
        var state = engine.createMatch("m9", PlaySessionType.REAL_BOARD_SCORER, rules, listOf(PlayerState("p1", "Crock")))
        state = engine.applyThrow(state, DartSegment.single(1))
        assertEquals(1, state.currentPlayer.targetIndex)
        state = engine.undo(state)
        assertEquals(0, state.currentPlayer.targetIndex)
    }
}
