package fr.antoinehory.greenbeedarts.domain.ai

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.rules.DartRuleEngine
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PubBotPolicyTest {

    private val engine = DartRuleEngine()
    private val policy = PubBotPolicy(engine)

    @Test
    fun botChoosesCheckoutInX01WhenInRange() {
        val rules = DartRulesConfig.quick501()
        val state = engine.createMatch(
            "b1",
            PlaySessionType.VIRTUAL_DARTS,
            rules,
            listOf(PlayerState("bot", "Murphy", type = PlayerType.BOT, botDifficulty = DifficultyLevel.HARD)),
        ).let { s ->
            s.copy(players = listOf(s.players.first().copy(score = 40)))
        }

        val target = policy.chooseTargetSegment(state, DifficultyLevel.HARD)
        assertEquals(DartSegment.double(20), target)
    }

    @Test
    fun botChoosesHighestOpenCricketNumber() {
        val rules = DartRulesConfig.quickCricket()
        val state = engine.createMatch(
            "b2",
            PlaySessionType.VIRTUAL_DARTS,
            rules,
            listOf(
                PlayerState("bot", "Seamus", type = PlayerType.BOT),
                PlayerState("p2", "Crock"),
            ),
        ).let { s ->
            s.copy(players = listOf(s.players[0].copy(cricketMarks = mapOf(20 to 3)), s.players[1]))
        }

        val target = policy.chooseTargetSegment(state, DifficultyLevel.NORMAL)
        assertEquals(DartSegment.DOUBLE_BULL, target)
    }

    @Test
    fun botChoosesActiveTargetInAroundTheClockAndShanghai() {
        val atcState = engine.createMatch(
            "b3",
            PlaySessionType.VIRTUAL_DARTS,
            DartRulesConfig(mode = GameModeId.AROUND_THE_CLOCK),
            listOf(PlayerState("bot", "Paddy", type = PlayerType.BOT)),
        )
        assertEquals(1, policy.chooseTargetSegment(atcState, DifficultyLevel.EASY).number)

        val shanghaiState = engine.createMatch(
            "b4",
            PlaySessionType.VIRTUAL_DARTS,
            DartRulesConfig(mode = GameModeId.SHANGHAI, shanghaiStartRound = 5, shanghaiEndRound = 10),
            listOf(PlayerState("bot", "MacNamara", type = PlayerType.BOT)),
        )
        assertEquals(DartSegment.triple(5), policy.chooseTargetSegment(shanghaiState, DifficultyLevel.PUB_LEGEND))
    }

    @Test
    fun higherDifficultyHasTighterBotSpread() {
        val state = engine.createMatch(
            "b5",
            PlaySessionType.VIRTUAL_DARTS,
            DartRulesConfig.quick501(),
            listOf(PlayerState("bot", "Bot", type = PlayerType.BOT)),
        )

        var easyErr = 0.0
        var legendErr = 0.0
        val count = 120
        val (tx, ty) = fr.antoinehory.greenbeedarts.domain.board.DartboardGeometry.centerPointOf(DartSegment.triple(20))

        for (i in 1..count) {
            val easyInput = policy.buildThrowInput(state, DifficultyLevel.EASY, seed = i.toLong())
            val legendInput = policy.buildThrowInput(state, DifficultyLevel.PUB_LEGEND, seed = i.toLong())
            easyErr += kotlin.math.hypot((easyInput.aimX - tx).toDouble(), (easyInput.aimY - ty).toDouble())
            legendErr += kotlin.math.hypot((legendInput.aimX - tx).toDouble(), (legendInput.aimY - ty).toDouble())
        }
        assertTrue("Pub Legend should be significantly tighter than Easy", legendErr < easyErr * 0.5)
    }
}
