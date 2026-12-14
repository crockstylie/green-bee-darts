package fr.antoinehory.greenbeedarts.domain

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.rules.CricketMode
import fr.antoinehory.greenbeedarts.domain.rules.DartRuleEngine
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CricketRuleHandlerTest {

    private fun twoPlayers() = listOf(
        PlayerState("p1", "Crock"),
        PlayerState("p2", "Sean"),
    )

    @Test
    fun standardCricketClosesAndScoresOverflowWhenOpponentOpen() {
        val engine = DartRuleEngine()
        var state = engine.createMatch(
            matchId = "c1",
            sessionType = PlaySessionType.REAL_BOARD_SCORER,
            rules = DartRulesConfig.quickCricket(),
            players = twoPlayers(),
        )

        // Crock ferme le 20 avec T20, puis marque 20 pts avec S20
        state = engine.applyThrow(state, DartSegment.triple(20))
        assertEquals(3, state.players[0].cricketMarks[20])
        assertEquals(0, state.players[0].score)

        state = engine.applyThrow(state, DartSegment.single(20))
        assertEquals(20, state.players[0].score)

        // Sean ferme le 20 à son tour -> plus de points possibles sur le 20
        state = engine.advanceVisit(state)
        state = engine.applyThrow(state, DartSegment.triple(20))
        state = engine.advanceVisit(state)
        state = engine.applyThrow(state, DartSegment.triple(20))
        assertEquals(20, state.players[0].score)
    }

    @Test
    fun cutThroatCricketAddsPenaltyPointsToOpenOpponents() {
        val engine = DartRuleEngine()
        var state = engine.createMatch(
            matchId = "c2",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quickCricket().copy(cricketMode = CricketMode.CUT_THROAT),
            players = twoPlayers(),
        )

        state = engine.applyThrow(state, DartSegment.triple(19))
        state = engine.applyThrow(state, DartSegment.double(19))
        // Crock reste à 0, Sean prend 38 pts de pénalité
        assertEquals(0, state.players[0].score)
        assertEquals(38, state.players[1].score)
    }

    @Test
    fun randomCricketSelectsSixUniqueNumbersPlusBull() {
        val engine = DartRuleEngine()
        val state = engine.createMatch(
            matchId = "c3",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quickCricket().copy(cricketRandomNumbers = true),
            players = twoPlayers(),
            randomSeed = 1234L,
        )
        assertEquals(7, state.activeCricketNumbers.size)
        assertEquals(7, state.activeCricketNumbers.toSet().size)
        assertTrue(25 in state.activeCricketNumbers)
    }

    @Test
    fun noScoreCricketFinishesWhenAllTargetsClosed() {
        val engine = DartRuleEngine()
        var state = engine.createMatch(
            matchId = "c4",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quickCricket().copy(cricketMode = CricketMode.NO_SCORE),
            players = twoPlayers(),
        )

        val targets = listOf(20, 19, 18, 17, 16, 15)
        for (n in targets) {
            state = engine.applyThrow(state, DartSegment.triple(n))
            if (state.currentVisitThrows.size == 3) {
                state = engine.advanceVisit(state)
                state = engine.advanceVisit(state) // passe le tour de Sean
            }
        }
        state = engine.applyThrow(state, DartSegment.DOUBLE_BULL)
        state = engine.applyThrow(state, DartSegment.BULL)
        assertEquals(MatchStatus.MATCH_FINISHED, state.status)
        assertEquals("p1", state.winnerId)
    }
}
