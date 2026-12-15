package fr.antoinehory.greenbeedarts.data.multiplayer

import fr.antoinehory.greenbeedarts.data.local.MatchSerialization
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.physics.DartBallisticsEngine
import fr.antoinehory.greenbeedarts.domain.physics.DartImpactResult
import fr.antoinehory.greenbeedarts.domain.physics.PlantedDart
import fr.antoinehory.greenbeedarts.domain.physics.ThrowInput
import fr.antoinehory.greenbeedarts.domain.rules.DartRuleEngine
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

/**
 * Générateur de noms de tables conviviales style pub irlandais et codes PIN à 4 chiffres.
 */
object PubTableGenerator {
    private val adjectives = listOf(
        "Clover",
        "Beenness",
        "Shamrock",
        "Emerald",
        "Harp",
        "Barrel",
        "Blarney",
        "Lantern",
        "Fiddle",
        "Oak",
    )

    fun generateTableName(random: Random = Random.Default): String =
        "Table ${adjectives[random.nextInt(adjectives.size)]}"

    fun generatePin(random: Random = Random.Default): String =
        random.nextInt(1000, 10000).toString()
}

/**
 * Phase courante d'une session multijoueur locale.
 */
enum class MultiplayerPhase {
    IDLE,
    HOSTING_LOBBY,
    DISCOVERING,
    JOINING,
    WAITING_IN_LOBBY,
    IN_MATCH,
    RECONNECTING,
}

/**
 * Notification canonique d'un lancer virtuel pour rejouer exactement la même courbe 2.5D
 * et les mêmes retours audio/haptiques sur tous les appareils.
 */
data class CanonicalThrowNotification(
    val actorPlayerId: String,
    val impact: DartImpactResult,
    val updatedMatch: MatchState,
)

/**
 * État observable immuable du contrôleur multijoueur local.
 */
data class MultiplayerSessionState(
    val phase: MultiplayerPhase = MultiplayerPhase.IDLE,
    val isHost: Boolean = false,
    val localPeerId: String = "",
    val localPlayerName: String = "",
    val localRole: PeerRole = PeerRole.PLAYER,
    val connectionStatus: ConnectionStatus = ConnectionStatus.IDLE,
    val session: TableSessionInfo? = null,
    val discoveredTables: List<DiscoveredTable> = emptyList(),
    val matchState: MatchState? = null,
    val lastError: String? = null,
    val joinRejectedReason: String? = null,
    val disconnectedPeersSinceMs: Map<String, Long> = emptyMap(),
    val hostDisconnectedSinceMs: Long? = null,
    val canUndo: Boolean = false,
) {
    val isActive: Boolean
        get() = phase != MultiplayerPhase.IDLE

    val isSpectator: Boolean
        get() = localRole == PeerRole.SPECTATOR_SCOREBOARD

    val currentSessionType: PlaySessionType
        get() = session?.sessionType?.let {
            runCatching { PlaySessionType.valueOf(it) }.getOrNull()
        } ?: matchState?.sessionType ?: PlaySessionType.VIRTUAL_DARTS

    val activeScorerPeerId: String?
        get() = session?.activeScorerPeerId

    val hasChalk: Boolean
        get() = !isSpectator && session?.activeScorerPeerId == localPeerId

    val canLocalControlInput: Boolean
        get() {
            val match = matchState ?: return false
            if (isSpectator) return false
            return when (match.sessionType) {
                PlaySessionType.REAL_BOARD_SCORER -> hasChalk
                PlaySessionType.VIRTUAL_DARTS -> {
                    val active = match.currentPlayer
                    active.id == localPeerId || (isHost && active.type == PlayerType.BOT)
                }
            }
        }

    fun isCurrentPlayerDisconnected(): Boolean {
        val currentId = matchState?.currentPlayer?.id ?: return false
        return disconnectedPeersSinceMs.containsKey(currentId)
    }

    fun disconnectedPeerNameForCurrentTurn(): String? {
        val current = matchState?.currentPlayer ?: return null
        return if (disconnectedPeersSinceMs.containsKey(current.id)) current.name else null
    }

    fun hasStaleDisconnectedPeer(nowMs: Long, thresholdMs: Long = SKIP_TURN_THRESHOLD_MS): Boolean =
        disconnectedPeersSinceMs.values.any { since -> (nowMs - since) >= thresholdMs }

    companion object {
        const val SKIP_TURN_THRESHOLD_MS: Long = 15_000L
        const val REACTION_COOLDOWN_MS: Long = 1_200L
    }
}

/**
 * Contrôleur autoritaire (hôte) et synchronisateur (clients) pour le multijoueur local
 * Google Nearby Connections (`P2P_STAR`). Totalement testable sur JVM via [InMemoryMultiplayerTransport].
 */
class MultiplayerSessionController(
    private val transport: MultiplayerTransport,
    private val scope: CoroutineScope,
    private val ruleEngine: DartRuleEngine = DartRuleEngine(),
    private val ballisticsEngine: DartBallisticsEngine = DartBallisticsEngine(),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val peerIdProvider: () -> String = { "peer-${UUID.randomUUID().toString().take(8)}" },
) {
    private val _state = MutableStateFlow(MultiplayerSessionState())
    val state: StateFlow<MultiplayerSessionState> = _state.asStateFlow()

    private val _canonicalThrows = MutableSharedFlow<CanonicalThrowNotification>(extraBufferCapacity = 32)
    val canonicalThrows: SharedFlow<CanonicalThrowNotification> = _canonicalThrows.asSharedFlow()

    private val _reactionEvents = MutableSharedFlow<MultiplayerCommand.PubReactionEvent>(extraBufferCapacity = 32)
    val reactionEvents: SharedFlow<MultiplayerCommand.PubReactionEvent> = _reactionEvents.asSharedFlow()

    private val _matchStarted = MutableSharedFlow<MatchState>(extraBufferCapacity = 8)
    val matchStarted: SharedFlow<MatchState> = _matchStarted.asSharedFlow()

    private val _localFallbackMatch = MutableSharedFlow<MatchState>(extraBufferCapacity = 4)
    val localFallbackMatch: SharedFlow<MatchState> = _localFallbackMatch.asSharedFlow()

    private var eventJob: Job? = null
    private var statusJob: Job? = null
    private var discoveryJob: Job? = null

    private var hostEndpointId: String? = null
    private val peerIdByEndpoint = mutableMapOf<String, String>()
    private val endpointByPeerId = mutableMapOf<String, String>()
    private var pendingJoin: PendingJoin? = null
    private val lastReactionByPeerMs = mutableMapOf<String, Long>()

    private data class PendingJoin(
        val playerName: String,
        val pin: String,
        val role: PeerRole,
    )

    init {
        startObservingTransport()
    }

    private fun startObservingTransport() {
        eventJob?.cancel()
        statusJob?.cancel()
        discoveryJob?.cancel()
        eventJob = scope.launch {
            transport.events.collect { handleTransportEvent(it) }
        }
        statusJob = scope.launch {
            transport.connectionStatus.collect { status ->
                _state.update { it.copy(connectionStatus = status) }
            }
        }
        discoveryJob = scope.launch {
            transport.discoveredTables.collect { tables ->
                _state.update { it.copy(discoveredTables = tables) }
            }
        }
    }

    /**
     * Ouvre une table locale en tant qu'hôte autoritaire avec un nom de pub et un PIN à 4 chiffres.
     */
    suspend fun startHosting(
        hostPlayerName: String,
        sessionType: PlaySessionType,
        rules: DartRulesConfig,
        tableName: String = PubTableGenerator.generateTableName(),
        pin: String = PubTableGenerator.generatePin(),
    ): Result<Unit> {
        closeSessionInternal()
        val peerId = peerIdProvider()
        val cleanName = hostPlayerName.trim().ifBlank { "Host" }
        val hostPeer = TablePeerInfo(
            peerId = peerId,
            name = cleanName,
            role = PeerRole.HOST,
            isConnected = true,
        )
        val session = TableSessionInfo(
            tableName = tableName,
            pin = pin,
            sessionType = sessionType.name,
            rulesJson = MatchSerialization.encodeRules(rules),
            hostPeerId = peerId,
            peers = listOf(hostPeer),
            activeScorerPeerId = peerId,
        )
        _state.value = MultiplayerSessionState(
            phase = MultiplayerPhase.HOSTING_LOBBY,
            isHost = true,
            localPeerId = peerId,
            localPlayerName = cleanName,
            localRole = PeerRole.HOST,
            connectionStatus = ConnectionStatus.ADVERTISING,
            session = session,
        )
        val result = transport.startHosting("$tableName • $pin".substringBefore(" •"))
        if (result.isFailure) {
            _state.update {
                it.copy(lastError = result.exceptionOrNull()?.localizedMessage ?: "Hosting failed")
            }
        }
        return result
    }

    /**
     * Met à jour les règles de la table avant le lancement de la partie (hôte uniquement).
     */
    fun updateLobbyRules(sessionType: PlaySessionType, rules: DartRulesConfig) {
        val current = _state.value
        val session = current.session ?: return
        if (!current.isHost || current.phase != MultiplayerPhase.HOSTING_LOBBY) return
        val updated = session.copy(
            sessionType = sessionType.name,
            rulesJson = MatchSerialization.encodeRules(rules),
        )
        _state.update { it.copy(session = updated) }
        broadcastCommand(MultiplayerCommand.RosterUpdate(updated))
    }

    /**
     * Démarre la recherche des tables Nearby autour de l'appareil.
     */
    suspend fun startDiscovery(): Result<Unit> {
        closeSessionInternal()
        val peerId = peerIdProvider()
        _state.value = MultiplayerSessionState(
            phase = MultiplayerPhase.DISCOVERING,
            isHost = false,
            localPeerId = peerId,
            connectionStatus = ConnectionStatus.DISCOVERING,
        )
        val result = transport.startDiscovery()
        if (result.isFailure) {
            _state.update {
                it.copy(lastError = result.exceptionOrNull()?.localizedMessage ?: "Discovery failed")
            }
        }
        return result
    }

    /**
     * Rejoint une table découverte avec le pseudo, le PIN à 4 chiffres et le rôle souhaité.
     */
    suspend fun joinTable(
        table: DiscoveredTable,
        playerName: String,
        pin: String,
        role: PeerRole,
    ): Result<Unit> {
        val cleanName = playerName.trim().ifBlank { "Player" }
        val normalizedRole = if (role == PeerRole.HOST) PeerRole.PLAYER else role
        val peerId = _state.value.localPeerId.ifBlank { peerIdProvider() }
        hostEndpointId = table.endpointId
        pendingJoin = PendingJoin(
            playerName = cleanName,
            pin = pin.trim(),
            role = normalizedRole,
        )
        _state.update {
            it.copy(
                phase = MultiplayerPhase.JOINING,
                localPeerId = peerId,
                localPlayerName = cleanName,
                localRole = normalizedRole,
                lastError = null,
                joinRejectedReason = null,
            )
        }
        val result = transport.connectToEndpoint(table.endpointId, cleanName)
        if (result.isFailure) {
            pendingJoin = null
            _state.update {
                it.copy(
                    phase = MultiplayerPhase.DISCOVERING,
                    lastError = result.exceptionOrNull()?.localizedMessage ?: "Connection failed",
                )
            }
        }
        return result
    }

    /**
     * Lance la partie sur tous les pairs connectés (hôte uniquement).
     */
    fun startMatch(matchId: String = "mp-${UUID.randomUUID().toString().take(8)}"): Result<MatchState> {
        val current = _state.value
        val session = current.session ?: return Result.failure(IllegalStateException("No active session"))
        if (!current.isHost) return Result.failure(IllegalStateException("Only the host can start the match"))

        val sessionType = runCatching { PlaySessionType.valueOf(session.sessionType) }
            .getOrDefault(PlaySessionType.VIRTUAL_DARTS)
        val rules = MatchSerialization.decodeRules(session.rulesJson)
        val participants = session.peers.filter { it.role != PeerRole.SPECTATOR_SCOREBOARD }
        if (participants.isEmpty()) {
            return Result.failure(IllegalStateException("At least one player is required"))
        }

        val players = participants.map { peer ->
            PlayerState(
                id = peer.peerId,
                name = peer.name,
                // L'hôte est HUMAN ; les pairs distants sont marqués REMOTE (anti-triche succès).
                type = if (peer.peerId == current.localPeerId) PlayerType.HUMAN else PlayerType.REMOTE,
            )
        }
        val match = ruleEngine.createMatch(
            matchId = matchId,
            sessionType = sessionType,
            rules = rules,
            players = players,
            randomSeed = clockMs(),
        )
        val updatedSession = session.copy(
            activeScorerPeerId = session.activeScorerPeerId
                .takeIf { id -> participants.any { it.peerId == id } }
                ?: session.hostPeerId,
        )
        _state.update {
            it.copy(
                phase = MultiplayerPhase.IN_MATCH,
                session = updatedSession,
                matchState = match,
                canUndo = ruleEngine.canUndo,
            )
        }
        val matchJson = MatchSerialization.encodeMatch(match)
        broadcastCommand(MultiplayerCommand.StartMatch(updatedSession, matchJson))
        _matchStarted.tryEmit(match)
        return Result.success(match)
    }

    /**
     * Soumet un lancer en Jeu Virtuel : l'hôte calcule la physique canonique et diffuse
     * l'impact exact à tous les pairs.
     */
    fun submitVirtualThrow(input: ThrowInput) {
        val current = _state.value
        val match = current.matchState ?: return
        if (current.isSpectator || match.sessionType != PlaySessionType.VIRTUAL_DARTS) return
        if (!current.canLocalControlInput) return

        val actorId = match.currentPlayer.id
        if (current.isHost) {
            processAuthoritativeVirtualThrow(actorId, input)
        } else {
            val hostId = hostEndpointId ?: return
            sendCommand(
                endpointId = hostId,
                command = MultiplayerCommand.ThrowVectorCommand(
                    playerId = actorId,
                    input = ThrowInputDto.fromDomain(input),
                ),
            )
        }
    }

    /**
     * Soumet un impact manuel en Mode Compteur (seul le porteur de la craie peut saisir).
     */
    fun submitScorerHit(segment: DartSegment, impactX: Float? = null, impactY: Float? = null) {
        val current = _state.value
        val match = current.matchState ?: return
        if (current.isSpectator || match.sessionType != PlaySessionType.REAL_BOARD_SCORER) return
        if (!current.hasChalk) return

        if (current.isHost) {
            processAuthoritativeScorerHit(current.localPeerId, segment, impactX, impactY)
        } else {
            val hostId = hostEndpointId ?: return
            sendCommand(
                endpointId = hostId,
                command = MultiplayerCommand.ScorerHitCommand(
                    actorPeerId = current.localPeerId,
                    number = segment.number,
                    ring = segment.ring.name,
                    impactX = impactX,
                    impactY = impactY,
                ),
            )
        }
    }

    /**
     * Valide la volée en cours et passe au joueur suivant.
     */
    fun advanceVisit() {
        val current = _state.value
        if (current.isSpectator || !current.canLocalControlInput) return
        if (current.isHost) {
            processAuthoritativeAdvanceVisit(current.localPeerId)
        } else {
            val hostId = hostEndpointId ?: return
            sendCommand(hostId, MultiplayerCommand.AdvanceVisitCommand(current.localPeerId))
        }
    }

    /**
     * Démarre la manche (leg) suivante après une victoire de manche.
     */
    fun startNextLeg() {
        val current = _state.value
        if (current.isSpectator) return
        if (current.isHost) {
            val match = current.matchState ?: return
            val next = ruleEngine.startNextLeg(match)
            publishMatchSnapshot(next)
        } else if (current.canLocalControlInput) {
            val hostId = hostEndpointId ?: return
            sendCommand(hostId, MultiplayerCommand.StartNextLegCommand(current.localPeerId))
        }
    }

    /**
     * Annule le dernier lancer (Undo autoritaire sur l'hôte).
     */
    fun undoLastThrow() {
        val current = _state.value
        if (current.isSpectator) return
        if (current.isHost) {
            val match = current.matchState ?: return
            val previous = ruleEngine.undo(match)
            publishMatchSnapshot(previous)
        } else if (current.hasChalk || current.canLocalControlInput) {
            val hostId = hostEndpointId ?: return
            sendCommand(hostId, MultiplayerCommand.UndoCommand(current.localPeerId))
        }
    }

    /**
     * Passe la craie (contrôle de saisie Mode Compteur) à un autre pair connecté en 1 tap.
     */
    fun passChalk(targetPeerId: String) {
        val current = _state.value
        val session = current.session ?: return
        if (current.isSpectator) return
        if (current.isHost) {
            applyPassChalk(current.localPeerId, targetPeerId)
        } else if (session.activeScorerPeerId == current.localPeerId) {
            val hostId = hostEndpointId ?: return
            sendCommand(
                hostId,
                MultiplayerCommand.PassChalkCommand(
                    fromPeerId = current.localPeerId,
                    targetPeerId = targetPeerId,
                ),
            )
        }
    }

    /**
     * Envoie une réaction conviviale façon sous-bock (avec anti-spam léger).
     */
    fun sendReaction(kind: PubReactionKind) {
        val current = _state.value
        if (!current.isActive) return
        val now = clockMs()
        val last = lastReactionByPeerMs[current.localPeerId] ?: 0L
        if (now - last < MultiplayerSessionState.REACTION_COOLDOWN_MS) return
        lastReactionByPeerMs[current.localPeerId] = now

        val event = MultiplayerCommand.PubReactionEvent(
            senderPeerId = current.localPeerId,
            senderName = current.localPlayerName.ifBlank { "Player" },
            kind = kind,
            timestampMs = now,
        )
        _reactionEvents.tryEmit(event)
        if (current.isHost) {
            broadcastCommand(event)
        } else {
            hostEndpointId?.let { sendCommand(it, event) }
        }
    }

    /**
     * Permet à l'hôte de passer le tour d'un joueur déconnecté afin de ne jamais bloquer la table.
     */
    fun skipDisconnectedTurn() {
        val current = _state.value
        val match = current.matchState ?: return
        if (!current.isHost) return
        val disconnectedId = match.currentPlayer.id
        if (!current.disconnectedPeersSinceMs.containsKey(disconnectedId)) return

        val next = ruleEngine.advanceVisit(match)
        broadcastCommand(MultiplayerCommand.SkipTurnCommand(disconnectedId))
        publishMatchSnapshot(next)
    }

    /**
     * Quitte le réseau local et convertit la partie en Pass & Play hors-ligne sans perte de score.
     */
    fun switchToLocalPassAndPlay(): MatchState? {
        val existingMatch = _state.value.matchState
        closeSessionInternal()
        _state.value = MultiplayerSessionState()
        val converted = existingMatch?.copy(
            players = existingMatch.players.map { player ->
                if (player.type == PlayerType.REMOTE) player.copy(type = PlayerType.HUMAN) else player
            },
        )
        if (converted != null) {
            _localFallbackMatch.tryEmit(converted)
        }
        return converted
    }

    /**
     * Ferme proprement la table ou la découverte et libère les radios Nearby.
     */
    fun closeSession() {
        closeSessionInternal()
        _state.value = MultiplayerSessionState()
    }

    private fun closeSessionInternal() {
        pendingJoin = null
        hostEndpointId = null
        peerIdByEndpoint.clear()
        endpointByPeerId.clear()
        lastReactionByPeerMs.clear()
        transport.stopAll()
    }

    private fun handleTransportEvent(event: TransportEvent) {
        when (event) {
            is TransportEvent.TableFound -> {
                // Déjà propagé par discoveredTables StateFlow.
            }

            is TransportEvent.TableLost -> {
                // Déjà propagé par discoveredTables StateFlow.
            }

            is TransportEvent.PeerConnected -> {
                val current = _state.value
                if (!current.isHost) {
                    val join = pendingJoin ?: return
                    if (event.peer.endpointId == hostEndpointId) {
                        sendCommand(
                            endpointId = event.peer.endpointId,
                            command = MultiplayerCommand.JoinRequest(
                                peerId = current.localPeerId,
                                playerName = join.playerName,
                                pin = join.pin,
                                role = join.role,
                            ),
                        )
                    }
                }
            }

            is TransportEvent.PeerDisconnected -> {
                handlePeerDisconnected(event.endpointId)
            }

            is TransportEvent.PayloadReceived -> {
                val command = MultiplayerCodec.decode(event.bytes).getOrElse {
                    _state.update { s -> s.copy(lastError = "Malformed packet received") }
                    return
                }
                handleCommand(event.endpointId, command)
            }

            is TransportEvent.TransportError -> {
                _state.update { it.copy(lastError = event.message) }
            }
        }
    }

    private fun handlePeerDisconnected(endpointId: String) {
        val current = _state.value
        if (current.isHost) {
            val peerId = peerIdByEndpoint.remove(endpointId) ?: return
            endpointByPeerId.remove(peerId)
            val session = current.session ?: return
            val peerName = session.peers.firstOrNull { it.peerId == peerId }?.name ?: peerId
            val updatedPeers = session.peers.map {
                if (it.peerId == peerId) it.copy(isConnected = false) else it
            }
            val nextScorer = if (session.activeScorerPeerId == peerId) {
                session.hostPeerId
            } else {
                session.activeScorerPeerId
            }
            val updatedSession = session.copy(peers = updatedPeers, activeScorerPeerId = nextScorer)
            val updatedDisconnected = current.disconnectedPeersSinceMs + (peerId to clockMs())
            _state.update {
                it.copy(
                    session = updatedSession,
                    disconnectedPeersSinceMs = updatedDisconnected,
                )
            }
            broadcastCommand(MultiplayerCommand.PeerDisconnectedNotice(peerId, peerName))
            broadcastCommand(MultiplayerCommand.RosterUpdate(updatedSession))
        } else if (endpointId == hostEndpointId && current.phase != MultiplayerPhase.IDLE) {
            if (current.phase == MultiplayerPhase.IN_MATCH || current.phase == MultiplayerPhase.RECONNECTING) {
                _state.update {
                    it.copy(
                        phase = MultiplayerPhase.RECONNECTING,
                        hostDisconnectedSinceMs = it.hostDisconnectedSinceMs ?: clockMs(),
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        phase = MultiplayerPhase.DISCOVERING,
                        lastError = "Disconnected from host table",
                    )
                }
            }
        }
    }

    private fun handleCommand(fromEndpointId: String, command: MultiplayerCommand) {
        if (_state.value.isHost) {
            handleHostCommand(fromEndpointId, command)
        } else {
            handleClientCommand(command)
        }
    }

    private fun handleHostCommand(fromEndpointId: String, command: MultiplayerCommand) {
        val current = _state.value
        val session = current.session ?: return
        when (command) {
            is MultiplayerCommand.JoinRequest -> {
                if (command.pin.trim() != session.pin) {
                    sendCommand(
                        fromEndpointId,
                        MultiplayerCommand.JoinRejected("INVALID_PIN"),
                    )
                    return
                }
                val safeRole = if (command.role == PeerRole.HOST) PeerRole.PLAYER else command.role
                val existing = session.peers.firstOrNull { it.peerId == command.peerId }
                val newPeer = TablePeerInfo(
                    peerId = command.peerId,
                    name = command.playerName.trim().ifBlank { "Player" },
                    role = existing?.role ?: safeRole,
                    isConnected = true,
                )
                val updatedPeers = session.peers.filterNot { it.peerId == command.peerId } + newPeer
                val updatedSession = session.copy(peers = updatedPeers)
                peerIdByEndpoint[fromEndpointId] = command.peerId
                endpointByPeerId[command.peerId] = fromEndpointId
                _state.update {
                    it.copy(
                        session = updatedSession,
                        disconnectedPeersSinceMs = it.disconnectedPeersSinceMs - command.peerId,
                    )
                }
                sendCommand(
                    fromEndpointId,
                    MultiplayerCommand.JoinAccepted(
                        assignedPeerId = command.peerId,
                        session = updatedSession,
                    ),
                )
                broadcastCommand(MultiplayerCommand.RosterUpdate(updatedSession))
                current.matchState?.let { match ->
                    sendCommand(
                        fromEndpointId,
                        MultiplayerCommand.MatchSnapshot(
                            session = updatedSession,
                            matchJson = MatchSerialization.encodeMatch(match),
                        ),
                    )
                }
            }

            is MultiplayerCommand.ThrowVectorCommand -> {
                val match = current.matchState ?: return
                if (match.sessionType != PlaySessionType.VIRTUAL_DARTS) return
                val senderPeerId = peerIdByEndpoint[fromEndpointId] ?: return
                if (match.currentPlayer.id != senderPeerId || match.currentPlayer.id != command.playerId) return
                processAuthoritativeVirtualThrow(senderPeerId, command.input.toDomain())
            }

            is MultiplayerCommand.ScorerHitCommand -> {
                val senderPeerId = peerIdByEndpoint[fromEndpointId] ?: return
                val ring = runCatching { RingType.valueOf(command.ring) }.getOrDefault(RingType.MISS)
                processAuthoritativeScorerHit(
                    actorPeerId = senderPeerId,
                    segment = DartSegment(command.number, ring),
                    impactX = command.impactX,
                    impactY = command.impactY,
                )
            }

            is MultiplayerCommand.AdvanceVisitCommand -> {
                val senderPeerId = peerIdByEndpoint[fromEndpointId] ?: return
                processAuthoritativeAdvanceVisit(senderPeerId)
            }

            is MultiplayerCommand.StartNextLegCommand -> {
                val senderPeerId = peerIdByEndpoint[fromEndpointId] ?: return
                val match = current.matchState ?: return
                if (senderPeerId == session.activeScorerPeerId || match.currentPlayer.id == senderPeerId) {
                    val next = ruleEngine.startNextLeg(match)
                    publishMatchSnapshot(next)
                }
            }

            is MultiplayerCommand.UndoCommand -> {
                val senderPeerId = peerIdByEndpoint[fromEndpointId] ?: return
                val match = current.matchState ?: return
                if (senderPeerId == session.activeScorerPeerId || match.currentPlayer.id == senderPeerId) {
                    val previous = ruleEngine.undo(match)
                    publishMatchSnapshot(previous)
                }
            }

            is MultiplayerCommand.PassChalkCommand -> {
                val senderPeerId = peerIdByEndpoint[fromEndpointId] ?: return
                applyPassChalk(senderPeerId, command.targetPeerId)
            }

            is MultiplayerCommand.PubReactionEvent -> {
                val senderPeerId = peerIdByEndpoint[fromEndpointId] ?: command.senderPeerId
                val now = clockMs()
                val last = lastReactionByPeerMs[senderPeerId] ?: 0L
                if (now - last < MultiplayerSessionState.REACTION_COOLDOWN_MS) return
                lastReactionByPeerMs[senderPeerId] = now
                val sanitized = command.copy(senderPeerId = senderPeerId, timestampMs = now)
                _reactionEvents.tryEmit(sanitized)
                broadcastCommand(sanitized)
            }

            else -> Unit
        }
    }

    private fun handleClientCommand(command: MultiplayerCommand) {
        when (command) {
            is MultiplayerCommand.JoinAccepted -> {
                pendingJoin = null
                _state.update {
                    it.copy(
                        phase = MultiplayerPhase.WAITING_IN_LOBBY,
                        localPeerId = command.assignedPeerId,
                        session = command.session,
                        joinRejectedReason = null,
                        hostDisconnectedSinceMs = null,
                    )
                }
            }

            is MultiplayerCommand.JoinRejected -> {
                pendingJoin = null
                val rejectedHostId = hostEndpointId
                hostEndpointId = null
                rejectedHostId?.let { transport.disconnectEndpoint(it) }
                _state.update {
                    it.copy(
                        phase = MultiplayerPhase.DISCOVERING,
                        joinRejectedReason = command.reason,
                    )
                }
            }

            is MultiplayerCommand.RosterUpdate -> {
                _state.update { it.copy(session = command.session) }
            }

            is MultiplayerCommand.StartMatch -> {
                val match = MatchSerialization.decodeMatch(command.matchJson) ?: return
                _state.update {
                    it.copy(
                        phase = MultiplayerPhase.IN_MATCH,
                        session = command.session,
                        matchState = match,
                        hostDisconnectedSinceMs = null,
                    )
                }
                _matchStarted.tryEmit(match)
            }

            is MultiplayerCommand.CanonicalThrowEvent -> {
                val match = MatchSerialization.decodeMatch(command.matchJson) ?: return
                val impact = command.impact.toImpactResult()
                _state.update {
                    it.copy(
                        phase = MultiplayerPhase.IN_MATCH,
                        matchState = match,
                        hostDisconnectedSinceMs = null,
                    )
                }
                _canonicalThrows.tryEmit(
                    CanonicalThrowNotification(
                        actorPlayerId = command.actorPlayerId,
                        impact = impact,
                        updatedMatch = match,
                    ),
                )
            }

            is MultiplayerCommand.MatchSnapshot -> {
                val match = MatchSerialization.decodeMatch(command.matchJson) ?: return
                _state.update {
                    it.copy(
                        phase = MultiplayerPhase.IN_MATCH,
                        session = command.session,
                        matchState = match,
                        hostDisconnectedSinceMs = null,
                    )
                }
            }

            is MultiplayerCommand.PubReactionEvent -> {
                if (command.senderPeerId != _state.value.localPeerId) {
                    _reactionEvents.tryEmit(command)
                }
            }

            is MultiplayerCommand.PeerDisconnectedNotice -> {
                _state.update {
                    it.copy(
                        disconnectedPeersSinceMs = it.disconnectedPeersSinceMs + (command.peerId to clockMs()),
                    )
                }
            }

            else -> Unit
        }
    }

    private fun processAuthoritativeVirtualThrow(actorId: String, input: ThrowInput) {
        val current = _state.value
        val match = current.matchState ?: return
        val existingDarts = match.currentVisitThrows.mapNotNull { record ->
            val x = record.impactX ?: return@mapNotNull null
            val y = record.impactY ?: return@mapNotNull null
            PlantedDart(
                x = x,
                y = y,
                segment = record.segment,
                isRobinHood = record.wasRobinHood,
                isBouncedOut = record.wasBounceOut,
                angleOffsetRad = record.angleOffsetRad,
            )
        }
        val impact = ballisticsEngine.simulateThrow(
            input = input,
            difficulty = match.rules.difficulty,
            physicsConfig = match.rules.physicsConfig,
            existingDarts = existingDarts,
        )
        val updatedMatch = ruleEngine.applyThrow(
            state = match,
            segment = impact.segment,
            wasBounceOut = impact.isBounceOut,
            wasRobinHood = impact.isRobinHood,
            impactX = impact.finalX,
            impactY = impact.finalY,
            angleOffsetRad = impact.dartAngleOffsetRad,
        )
        _state.update {
            it.copy(
                matchState = updatedMatch,
                canUndo = ruleEngine.canUndo,
            )
        }
        broadcastCommand(
            MultiplayerCommand.CanonicalThrowEvent(
                actorPlayerId = actorId,
                impact = CanonicalThrowDto.fromImpact(impact),
                matchJson = MatchSerialization.encodeMatch(updatedMatch),
            ),
        )
        _canonicalThrows.tryEmit(
            CanonicalThrowNotification(
                actorPlayerId = actorId,
                impact = impact,
                updatedMatch = updatedMatch,
            ),
        )
    }

    private fun processAuthoritativeScorerHit(
        actorPeerId: String,
        segment: DartSegment,
        impactX: Float?,
        impactY: Float?,
    ) {
        val current = _state.value
        val session = current.session ?: return
        val match = current.matchState ?: return
        if (match.sessionType != PlaySessionType.REAL_BOARD_SCORER) return
        if (session.activeScorerPeerId != actorPeerId) return

        val updated = ruleEngine.applyThrow(
            state = match,
            segment = segment,
            impactX = impactX,
            impactY = impactY,
        )
        publishMatchSnapshot(updated)
    }

    private fun processAuthoritativeAdvanceVisit(actorPeerId: String) {
        val current = _state.value
        val session = current.session ?: return
        val match = current.matchState ?: return
        val allowed = when (match.sessionType) {
            PlaySessionType.REAL_BOARD_SCORER -> actorPeerId == session.activeScorerPeerId
            PlaySessionType.VIRTUAL_DARTS ->
                actorPeerId == match.currentPlayer.id || actorPeerId == session.hostPeerId
        }
        if (!allowed) return
        val next = ruleEngine.advanceVisit(match)
        publishMatchSnapshot(next)
    }

    private fun applyPassChalk(fromPeerId: String, targetPeerId: String) {
        val current = _state.value
        val session = current.session ?: return
        if (fromPeerId != session.activeScorerPeerId && fromPeerId != session.hostPeerId) return
        val target = session.peers.firstOrNull {
            it.peerId == targetPeerId && it.isConnected && it.role != PeerRole.SPECTATOR_SCOREBOARD
        } ?: return

        val updatedSession = session.copy(activeScorerPeerId = target.peerId)
        _state.update { it.copy(session = updatedSession) }
        broadcastCommand(MultiplayerCommand.RosterUpdate(updatedSession))
    }

    private fun publishMatchSnapshot(match: MatchState) {
        val session = _state.value.session ?: return
        _state.update {
            it.copy(
                matchState = match,
                canUndo = ruleEngine.canUndo,
            )
        }
        broadcastCommand(
            MultiplayerCommand.MatchSnapshot(
                session = session,
                matchJson = MatchSerialization.encodeMatch(match),
            ),
        )
    }

    private fun sendCommand(endpointId: String, command: MultiplayerCommand) {
        scope.launch {
            transport.sendToEndpoint(endpointId, MultiplayerCodec.encode(command))
        }
    }

    private fun broadcastCommand(command: MultiplayerCommand) {
        scope.launch {
            transport.broadcast(MultiplayerCodec.encode(command))
        }
    }
}
