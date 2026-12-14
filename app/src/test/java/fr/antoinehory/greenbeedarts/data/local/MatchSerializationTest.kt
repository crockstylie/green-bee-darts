package fr.antoinehory.greenbeedarts.data.local

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.HeatmapPoint
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.rules.AllowedRingFilter
import fr.antoinehory.greenbeedarts.domain.rules.CustomBaseType
import fr.antoinehory.greenbeedarts.domain.rules.DartRuleEngine
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class MatchSerializationTest {

    @Test
    fun rulesRoundTripPreservesCustomFields() {
        val rules = DartRulesConfig(
            mode = GameModeId.CUSTOM,
            customBaseType = CustomBaseType.SEQUENCE,
            customAllowedRing = AllowedRingFilter.TRIPLES_ONLY,
            customMissPenaltyPercent = 50,
            customName = "Pub Special",
            customTargets = listOf(VariantTargetSpec.number(20), VariantTargetSpec.ANY_DOUBLE, VariantTargetSpec.BULL_ANY),
        )
        val encoded = MatchSerialization.encodeRules(rules)
        val decoded = MatchSerialization.decodeRules(encoded)
        assertEquals(rules, decoded)
    }

    @Test
    fun matchStateRoundTripPreservesHistoryAndPlayerStats() {
        val engine = DartRuleEngine()
        var state = engine.createMatch(
            matchId = "ser-1",
            sessionType = PlaySessionType.VIRTUAL_DARTS,
            rules = DartRulesConfig.quick501(),
            players = listOf(PlayerState("p1", "Crock"), PlayerState("p2", "Sean")),
        )
        state = engine.applyThrow(state, DartSegment.triple(20), impactX = 0f, impactY = -0.60f)
        state = engine.applyThrow(state, DartSegment.triple(20), impactX = 0.01f, impactY = -0.60f)
        state = engine.applyThrow(state, DartSegment.triple(20), impactX = -0.01f, impactY = -0.61f)

        val encoded = MatchSerialization.encodeMatch(state)
        val decoded = MatchSerialization.decodeMatch(encoded)
        assertNotNull(decoded)
        assertEquals("ser-1", decoded!!.matchId)
        assertEquals(321, decoded.players.first().score)
        assertEquals(3, decoded.currentVisitThrows.size)
    }

    @Test
    fun heatmapAndSegmentMapsRoundTrip() {
        val pts = listOf(HeatmapPoint(0.1f, -0.5f, 2), HeatmapPoint(0f, 0f, 5))
        assertEquals(pts, MatchSerialization.decodeHeatmapPoints(MatchSerialization.encodeHeatmapPoints(pts)))

        val map = mapOf("T20" to 12, "DBULL" to 3)
        assertEquals(map, MatchSerialization.decodeStringIntMap(MatchSerialization.encodeStringIntMap(map)))
    }
}
