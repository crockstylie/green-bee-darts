package fr.antoinehory.greenbeedarts.data.multiplayer

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.physics.DartImpactResult
import fr.antoinehory.greenbeedarts.domain.physics.FlightPoint
import fr.antoinehory.greenbeedarts.domain.physics.ThrowInput
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests unitaires de sérialisation/désérialisation JSON compacte pour tous les paquets
 * du protocole multijoueur local [MultiplayerCommand].
 */
class MultiplayerProtocolTest {

    private val sampleSession = TableSessionInfo(
        tableName = "Table Clover",
        pin = "4821",
        sessionType = PlaySessionType.VIRTUAL_DARTS.name,
        rulesJson = MultiplayerCodec.rulesToJson(DartRulesConfig.quick501()),
        hostPeerId = "host-1",
        peers = listOf(
            TablePeerInfo("host-1", "Crock", PeerRole.HOST, isConnected = true),
            TablePeerInfo("p-2", "Sean", PeerRole.PLAYER, isConnected = true),
            TablePeerInfo("spec-1", "Pub TV", PeerRole.SPECTATOR_SCOREBOARD, isConnected = true),
        ),
        activeScorerPeerId = "host-1",
    )

    private val sampleImpact = DartImpactResult(
        finalX = 0.02f,
        finalY = -0.58f,
        segment = DartSegment(20, RingType.TRIPLE),
        isWireDeflection = false,
        isBounceOut = false,
        collidedDartIndex = null,
        isRobinHood = false,
        flightCurve = listOf(
            FlightPoint(0.0f, 0.9f, 0f, 1.8f),
            FlightPoint(0.01f, 0.1f, 0.5f, 1.3f),
            FlightPoint(0.02f, -0.58f, 1f, 1.0f),
        ),
        dartAngleOffsetRad = 0.12f,
    )

    @Test
    fun roundTripAllCommands() {
        val commands: List<MultiplayerCommand> = listOf(
            MultiplayerCommand.JoinRequest("p-2", "Sean", "4821", PeerRole.PLAYER),
            MultiplayerCommand.JoinAccepted("p-2", sampleSession),
            MultiplayerCommand.JoinRejected("INVALID_PIN"),
            MultiplayerCommand.RosterUpdate(sampleSession),
            MultiplayerCommand.StartMatch(sampleSession, "{\"matchId\":\"m1\"}"),
            MultiplayerCommand.ThrowVectorCommand(
                "p-2",
                ThrowInputDto.fromDomain(ThrowInput(0.05f, -0.55f, 0.62f, 450L, 123L)),
            ),
            MultiplayerCommand.CanonicalThrowEvent(
                actorPlayerId = "p-2",
                impact = CanonicalThrowDto.fromImpact(sampleImpact),
                matchJson = "{\"matchId\":\"m1\"}",
            ),
            MultiplayerCommand.ScorerHitCommand("host-1", 20, RingType.DOUBLE.name, 0.01f, -0.95f),
            MultiplayerCommand.AdvanceVisitCommand("host-1"),
            MultiplayerCommand.StartNextLegCommand("host-1"),
            MultiplayerCommand.UndoCommand("host-1"),
            MultiplayerCommand.PassChalkCommand("host-1", "p-2"),
            MultiplayerCommand.PubReactionEvent("p-2", "Sean", PubReactionKind.SLAINTE, 9999L),
            MultiplayerCommand.MatchSnapshot(sampleSession, "{\"matchId\":\"m1\"}"),
            MultiplayerCommand.SkipTurnCommand("p-2"),
            MultiplayerCommand.PeerDisconnectedNotice("p-2", "Sean"),
        )

        commands.forEach { original ->
            val encoded = MultiplayerCodec.encode(original)
            val decoded = MultiplayerCodec.decode(encoded)
            assertTrue("Decode failed for $original: ${decoded.exceptionOrNull()}", decoded.isSuccess)
            assertEquals(original, decoded.getOrThrow())
        }
    }

    @Test
    fun canonicalThrowDtoPreservesImpactAndFlightCurve() {
        val dto = CanonicalThrowDto.fromImpact(sampleImpact)
        val restored = dto.toImpactResult()
        assertEquals(sampleImpact.segment, restored.segment)
        assertEquals(sampleImpact.finalX, restored.finalX, 0.0001f)
        assertEquals(sampleImpact.finalY, restored.finalY, 0.0001f)
        assertEquals(sampleImpact.flightCurve.size, restored.flightCurve.size)
        assertEquals(sampleImpact.dartAngleOffsetRad, restored.dartAngleOffsetRad, 0.0001f)
    }

    @Test
    fun decodeInvalidBytesReturnsFailure() {
        val result = MultiplayerCodec.decode("{not-valid-json".encodeToByteArray())
        assertTrue(result.isFailure)
    }
}
