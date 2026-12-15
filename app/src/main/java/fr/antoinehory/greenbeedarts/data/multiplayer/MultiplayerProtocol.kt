package fr.antoinehory.greenbeedarts.data.multiplayer

import fr.antoinehory.greenbeedarts.data.local.MatchSerialization
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.physics.DartImpactResult
import fr.antoinehory.greenbeedarts.domain.physics.FlightPoint
import fr.antoinehory.greenbeedarts.domain.physics.ThrowInput
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Rôle d'un pair connecté à une table locale Green Bee Darts.
 */
@Serializable
enum class PeerRole {
    HOST,
    PLAYER,
    SPECTATOR_SCOREBOARD,
}

/**
 * Réactions conviviales façon sous-bocks de pub (zéro chat texte libre).
 */
@Serializable
enum class PubReactionKind {
    SLAINTE,
    NICE,
    ONE_EIGHTY,
}

/**
 * Informations publiques d'un pair connecté autour de la table.
 */
@Serializable
data class TablePeerInfo(
    val peerId: String,
    val name: String,
    val role: PeerRole,
    val isConnected: Boolean = true,
)

/**
 * Manifeste partagé d'une table locale (hôte autoritaire + règles + code PIN).
 */
@Serializable
data class TableSessionInfo(
    val tableName: String,
    val pin: String,
    val sessionType: String,
    val rulesJson: String,
    val hostPeerId: String,
    val peers: List<TablePeerInfo>,
    val activeScorerPeerId: String,
)

/**
 * Vecteur de lancer transmis d'un client vers l'hôte en Jeu Virtuel.
 */
@Serializable
data class ThrowInputDto(
    val aimX: Float,
    val aimY: Float,
    val power01: Float,
    val holdDurationMs: Long = 0L,
    val seed: Long = 0L,
) {
    fun toDomain(): ThrowInput = ThrowInput(
        aimX = aimX,
        aimY = aimY,
        power01 = power01,
        holdDurationMs = holdDurationMs,
        seed = seed,
    )

    companion object {
        fun fromDomain(input: ThrowInput): ThrowInputDto = ThrowInputDto(
            aimX = input.aimX,
            aimY = input.aimY,
            power01 = input.power01,
            holdDurationMs = input.holdDurationMs,
            seed = input.seed,
        )
    }
}

/**
 * Point échantillonné de la trajectoire 2.5D partagée à l'identique par tous les pairs.
 */
@Serializable
data class FlightPointDto(
    val x: Float,
    val y: Float,
    val progress: Float,
    val depthScale: Float,
) {
    fun toDomain(): FlightPoint = FlightPoint(
        x = x,
        y = y,
        progress = progress,
        depthScale = depthScale,
    )

    companion object {
        fun fromDomain(point: FlightPoint): FlightPointDto = FlightPointDto(
            x = point.x,
            y = point.y,
            progress = point.progress,
            depthScale = point.depthScale,
        )
    }
}

/**
 * Résultat canonique d'un lancer virtuel calculé par l'hôte autoritaire.
 */
@Serializable
data class CanonicalThrowDto(
    val finalX: Float,
    val finalY: Float,
    val number: Int,
    val ring: String,
    val isWireDeflection: Boolean = false,
    val isBounceOut: Boolean = false,
    val collidedDartIndex: Int? = null,
    val isRobinHood: Boolean = false,
    val dartAngleOffsetRad: Float = 0f,
    val flightCurve: List<FlightPointDto> = emptyList(),
) {
    fun toSegment(): DartSegment = DartSegment(
        number = number,
        ring = runCatching { RingType.valueOf(ring) }.getOrDefault(RingType.MISS),
    )

    fun toImpactResult(): DartImpactResult = DartImpactResult(
        finalX = finalX,
        finalY = finalY,
        segment = toSegment(),
        isWireDeflection = isWireDeflection,
        isBounceOut = isBounceOut,
        collidedDartIndex = collidedDartIndex,
        isRobinHood = isRobinHood,
        flightCurve = flightCurve.map { it.toDomain() },
        dartAngleOffsetRad = dartAngleOffsetRad,
    )

    companion object {
        fun fromImpact(impact: DartImpactResult): CanonicalThrowDto = CanonicalThrowDto(
            finalX = impact.finalX,
            finalY = impact.finalY,
            number = impact.segment.number,
            ring = impact.segment.ring.name,
            isWireDeflection = impact.isWireDeflection,
            isBounceOut = impact.isBounceOut,
            collidedDartIndex = impact.collidedDartIndex,
            isRobinHood = impact.isRobinHood,
            dartAngleOffsetRad = impact.dartAngleOffsetRad,
            flightCurve = impact.flightCurve.map { FlightPointDto.fromDomain(it) },
        )
    }
}

/**
 * Protocole JSON compact échangé entre l'hôte autoritaire et les pairs Nearby (`P2P_STAR`).
 */
@Serializable
sealed interface MultiplayerCommand {

    @Serializable
    @SerialName("join_request")
    data class JoinRequest(
        val peerId: String,
        val playerName: String,
        val pin: String,
        val role: PeerRole,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("join_accepted")
    data class JoinAccepted(
        val assignedPeerId: String,
        val session: TableSessionInfo,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("join_rejected")
    data class JoinRejected(
        val reason: String,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("roster_update")
    data class RosterUpdate(
        val session: TableSessionInfo,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("start_match")
    data class StartMatch(
        val session: TableSessionInfo,
        val matchJson: String,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("throw_vector")
    data class ThrowVectorCommand(
        val playerId: String,
        val input: ThrowInputDto,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("canonical_throw")
    data class CanonicalThrowEvent(
        val actorPlayerId: String,
        val impact: CanonicalThrowDto,
        val matchJson: String,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("scorer_hit")
    data class ScorerHitCommand(
        val actorPeerId: String,
        val number: Int,
        val ring: String,
        val impactX: Float? = null,
        val impactY: Float? = null,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("advance_visit")
    data class AdvanceVisitCommand(
        val actorPeerId: String,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("start_next_leg")
    data class StartNextLegCommand(
        val actorPeerId: String,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("undo")
    data class UndoCommand(
        val actorPeerId: String,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("pass_chalk")
    data class PassChalkCommand(
        val fromPeerId: String,
        val targetPeerId: String,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("pub_reaction")
    data class PubReactionEvent(
        val senderPeerId: String,
        val senderName: String,
        val kind: PubReactionKind,
        val timestampMs: Long,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("match_snapshot")
    data class MatchSnapshot(
        val session: TableSessionInfo,
        val matchJson: String,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("skip_turn")
    data class SkipTurnCommand(
        val disconnectedPeerId: String,
    ) : MultiplayerCommand

    @Serializable
    @SerialName("peer_disconnected")
    data class PeerDisconnectedNotice(
        val peerId: String,
        val peerName: String,
    ) : MultiplayerCommand
}

/**
 * Codec JSON compact pour les payloads Nearby Connections (sans dépendance Android).
 */
object MultiplayerCodec {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    fun encode(command: MultiplayerCommand): ByteArray =
        json.encodeToString<MultiplayerCommand>(command).encodeToByteArray()

    fun decode(bytes: ByteArray): Result<MultiplayerCommand> =
        runCatching {
            json.decodeFromString<MultiplayerCommand>(bytes.decodeToString())
        }

    fun rulesToJson(rules: fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig): String =
        MatchSerialization.encodeRules(rules)
}
