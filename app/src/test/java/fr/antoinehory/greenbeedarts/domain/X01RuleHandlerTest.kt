package fr.antoinehory.greenbeedarts.domain

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.rules.DartRuleEngine
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.X01InMode
import fr.antoinehory.greenbeedarts.domain.rules.X01OutMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class X01RuleHandlerTest {

    private fun twoPlayers() = listOf(
        PlayerState("p1", "Crock"),
        PlayerState("p2", "Sean"),
    )

    @Test
    fun standard501DoubleOutOneEightyAndCheckout() {
        val engine = DartRuleEngine()
        var state = engine.createMatch(
            matchId = "m1",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quick501(),
            players = twoPlayers(),
        )

        // Crock marque 180
        repeat(3) { state = engine.applyThrow(state, DartSegment.triple(20)) }
        assertEquals(321, state.players[0].score)
        assertEquals(180f, state.players[0].threeDartAverage, 0.01f)
        assertTrue(state.lastFeedback is RuleFeedbackEvent.OneEighty)

        // Passage au joueur suivant (Sean) puis retour Crock
        state = engine.advanceVisit(state)
        assertEquals("p2", state.currentPlayer.id)
        repeat(3) { state = engine.applyThrow(state, DartSegment.single(20)) }
        state = engine.advanceVisit(state)

        // Crock score 170 -> reste 151
        state = engine.applyThrow(state, DartSegment.triple(20))
        state = engine.applyThrow(state, DartSegment.triple(20))
        state = engine.applyThrow(state, DartSegment.DOUBLE_BULL)
        assertEquals(151, state.players[0].score)
        state = engine.advanceVisit(state)
        state = engine.advanceVisit(state)

        // Crock checkout 151 : T20, T17, D20
        state = engine.applyThrow(state, DartSegment.triple(20))
        state = engine.applyThrow(state, DartSegment.triple(17))
        state = engine.applyThrow(state, DartSegment.double(20))
        assertEquals(0, state.players[0].score)
        assertEquals(MatchStatus.MATCH_FINISHED, state.status)
        assertEquals("p1", state.winnerId)
    }

    @Test
    fun doubleOutBustRestoresVisitStartScore() {
        val engine = DartRuleEngine()
        var state = engine.createMatch(
            matchId = "m2",
            sessionType = PlaySessionType.REAL_BOARD_SCORER,
            rules = DartRulesConfig.quick501().copy(x01StartScore = 40),
            players = listOf(PlayerState("p1", "Crock")),
        )

        // S20 laisse 20, puis S20 donne 0 sur un Simple => Bust ! Doit revenir à 40
        state = engine.applyThrow(state, DartSegment.single(20))
        assertEquals(20, state.currentPlayer.score)
        state = engine.applyThrow(state, DartSegment.single(20))
        assertEquals(40, state.currentPlayer.score)
        assertTrue(state.lastFeedback is RuleFeedbackEvent.Bust)
    }

    @Test
    fun doubleInBlocksScoringUntilDoubleHit() {
        val engine = DartRuleEngine()
        var state = engine.createMatch(
            matchId = "m3",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quick501().copy(x01InMode = X01InMode.DOUBLE_IN),
            players = listOf(PlayerState("p1", "Crock")),
        )

        state = engine.applyThrow(state, DartSegment.triple(20))
        assertEquals(501, state.currentPlayer.score)
        assertFalse(state.currentPlayer.hasStartedScoring)

        state = engine.applyThrow(state, DartSegment.double(16))
        assertEquals(469, state.currentPlayer.score)
        assertTrue(state.currentPlayer.hasStartedScoring)
    }

    @Test
    fun unlimitedUndoRestoresExactPreviousState() {
        val engine = DartRuleEngine()
        var state = engine.createMatch(
            matchId = "m4",
            sessionType = PlaySessionType.REAL_BOARD_SCORER,
            rules = DartRulesConfig.quick501().copy(x01OutMode = X01OutMode.DOUBLE_OUT),
            players = twoPlayers(),
        )

        state = engine.applyThrow(state, DartSegment.triple(20))
        state = engine.applyThrow(state, DartSegment.single(20))
        assertEquals(421, state.currentPlayer.score)

        state = engine.undo(state)
        assertEquals(441, state.currentPlayer.score)
        assertEquals(1, state.currentVisitThrows.size)

        state = engine.undo(state)
        assertEquals(501, state.currentPlayer.score)
        assertEquals(0, state.currentVisitThrows.size)
        assertFalse(engine.canUndo)
    }
}
