package fr.antoinehory.greenbeedarts.data.multiplayer

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Hub de loopback JVM pur permettant de simuler une topologie Nearby `P2P_STAR` complète
 * (hôte ↔ plusieurs clients + déconnexions simulées) dans les tests unitaires sans appareil.
 */
class InMemoryMultiplayerHub {
    private val hosts = ConcurrentHashMap<String, InMemoryMultiplayerTransport>()
    private val discoverers = CopyOnWriteArrayList<InMemoryMultiplayerTransport>()

    internal fun registerHost(transport: InMemoryMultiplayerTransport, tableName: String) {
        hosts[transport.endpointId] = transport
        val table = DiscoveredTable(
            endpointId = transport.endpointId,
            displayName = tableName,
            tableName = tableName,
        )
        discoverers.forEach { it.onHubTableFound(table) }
    }

    internal fun unregisterHost(endpointId: String) {
        hosts.remove(endpointId)
        discoverers.forEach { it.onHubTableLost(endpointId) }
    }

    internal fun registerDiscoverer(transport: InMemoryMultiplayerTransport) {
        if (!discoverers.contains(transport)) {
            discoverers.add(transport)
        }
        hosts.values.forEach { host ->
            val name = host.hostedTableName ?: return@forEach
            transport.onHubTableFound(
                DiscoveredTable(
                    endpointId = host.endpointId,
                    displayName = name,
                    tableName = name,
                ),
            )
        }
    }

    internal fun unregisterDiscoverer(transport: InMemoryMultiplayerTransport) {
        discoverers.remove(transport)
    }

    internal fun connect(
        client: InMemoryMultiplayerTransport,
        hostEndpointId: String,
        clientDisplayName: String,
    ): Result<Unit> {
        val host = hosts[hostEndpointId]
            ?: return Result.failure(IllegalStateException("Host endpoint $hostEndpointId not found"))
        val hostPeer = ConnectedPeer(endpointId = host.endpointId, displayName = host.hostedTableName ?: host.endpointId)
        val clientPeer = ConnectedPeer(endpointId = client.endpointId, displayName = clientDisplayName)
        // Enregistre les deux extrémités avant d'émettre PeerConnected pour éviter toute course synchrone.
        client.registerRemote(hostPeer, host)
        host.registerRemote(clientPeer, client)
        client.emitPeerConnected(hostPeer)
        host.emitPeerConnected(clientPeer)
        return Result.success(Unit)
    }
}

/**
 * Implémentation en mémoire de [MultiplayerTransport] connectée à un [InMemoryMultiplayerHub].
 */
class InMemoryMultiplayerTransport(
    val endpointId: String,
    private val hub: InMemoryMultiplayerHub,
) : MultiplayerTransport {

    private val _events = MutableSharedFlow<TransportEvent>(extraBufferCapacity = 128)
    override val events: Flow<TransportEvent> = _events.asSharedFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.IDLE)
    override val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _discoveredTables = MutableStateFlow<List<DiscoveredTable>>(emptyList())
    override val discoveredTables: StateFlow<List<DiscoveredTable>> = _discoveredTables.asStateFlow()

    private val _connectedPeers = MutableStateFlow<List<ConnectedPeer>>(emptyList())
    override val connectedPeers: StateFlow<List<ConnectedPeer>> = _connectedPeers.asStateFlow()

    private val remotes = ConcurrentHashMap<String, InMemoryMultiplayerTransport>()

    @Volatile
    internal var hostedTableName: String? = null
        private set

    override suspend fun startHosting(tableName: String): Result<Unit> {
        hostedTableName = tableName
        _connectionStatus.value = ConnectionStatus.ADVERTISING
        hub.registerHost(this, tableName)
        return Result.success(Unit)
    }

    override suspend fun startDiscovery(): Result<Unit> {
        _discoveredTables.value = emptyList()
        _connectionStatus.value = ConnectionStatus.DISCOVERING
        hub.registerDiscoverer(this)
        return Result.success(Unit)
    }

    override suspend fun connectToEndpoint(endpointId: String, localDisplayName: String): Result<Unit> {
        _connectionStatus.value = ConnectionStatus.CONNECTING
        return hub.connect(this, endpointId, localDisplayName)
    }

    override suspend fun sendToEndpoint(endpointId: String, bytes: ByteArray): Result<Unit> {
        val target = remotes[endpointId]
            ?: return Result.failure(IllegalStateException("Endpoint $endpointId is not connected"))
        target.onHubPayloadReceived(this.endpointId, bytes.copyOf())
        return Result.success(Unit)
    }

    override suspend fun broadcast(bytes: ByteArray): Result<Unit> {
        val payload = bytes.copyOf()
        remotes.values.forEach { remote ->
            remote.onHubPayloadReceived(this.endpointId, payload)
        }
        return Result.success(Unit)
    }

    override fun disconnectEndpoint(endpointId: String) {
        val remote = remotes.remove(endpointId)
        _connectedPeers.value = _connectedPeers.value.filterNot { it.endpointId == endpointId }
        if (remote != null) {
            remote.onHubPeerDisconnected(this.endpointId)
            _events.tryEmit(TransportEvent.PeerDisconnected(endpointId))
        }
        if (remotes.isEmpty() && hostedTableName != null) {
            _connectionStatus.value = ConnectionStatus.ADVERTISING
        } else if (remotes.isEmpty()) {
            _connectionStatus.value = ConnectionStatus.IDLE
        }
    }

    /**
     * Simule une coupure réseau côté transport pour tester la résilience aux micro-déconnexions.
     */
    fun simulateDropFrom(endpointId: String) {
        disconnectEndpoint(endpointId)
    }

    override fun stopAll() {
        val peersToNotify = remotes.keys.toList()
        peersToNotify.forEach { id ->
            val remote = remotes.remove(id)
            remote?.onHubPeerDisconnected(this.endpointId)
        }
        _connectedPeers.value = emptyList()
        _discoveredTables.value = emptyList()
        hostedTableName?.let {
            hub.unregisterHost(endpointId)
            hostedTableName = null
        }
        hub.unregisterDiscoverer(this)
        _connectionStatus.value = ConnectionStatus.IDLE
    }

    internal fun onHubTableFound(table: DiscoveredTable) {
        val updated = _discoveredTables.value.filterNot { it.endpointId == table.endpointId } + table
        _discoveredTables.value = updated
        _events.tryEmit(TransportEvent.TableFound(table))
    }

    internal fun onHubTableLost(endpointId: String) {
        _discoveredTables.value = _discoveredTables.value.filterNot { it.endpointId == endpointId }
        _events.tryEmit(TransportEvent.TableLost(endpointId))
    }

    internal fun registerRemote(peer: ConnectedPeer, remote: InMemoryMultiplayerTransport) {
        remotes[peer.endpointId] = remote
        _connectedPeers.value = _connectedPeers.value.filterNot { it.endpointId == peer.endpointId } + peer
        _connectionStatus.value = ConnectionStatus.CONNECTED
    }

    internal fun emitPeerConnected(peer: ConnectedPeer) {
        _events.tryEmit(TransportEvent.PeerConnected(peer))
    }

    internal fun onHubPeerDisconnected(endpointId: String) {
        remotes.remove(endpointId)
        _connectedPeers.value = _connectedPeers.value.filterNot { it.endpointId == endpointId }
        _events.tryEmit(TransportEvent.PeerDisconnected(endpointId))
        if (remotes.isEmpty() && hostedTableName != null) {
            _connectionStatus.value = ConnectionStatus.ADVERTISING
        } else if (remotes.isEmpty()) {
            _connectionStatus.value = ConnectionStatus.IDLE
        }
    }

    internal fun onHubPayloadReceived(fromEndpointId: String, bytes: ByteArray) {
        _events.tryEmit(TransportEvent.PayloadReceived(fromEndpointId, bytes))
    }
}
