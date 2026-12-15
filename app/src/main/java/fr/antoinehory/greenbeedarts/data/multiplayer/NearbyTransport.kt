package fr.antoinehory.greenbeedarts.data.multiplayer

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

/**
 * Implémentation réelle de [MultiplayerTransport] reposant sur Google Nearby Connections
 * en topologie étoile ([Strategy.P2P_STAR]), 100 % locale sans Internet.
 */
class NearbyTransport(
    context: Context,
) : MultiplayerTransport {

    private val client: ConnectionsClient = Nearby.getConnectionsClient(context.applicationContext)

    private val _events = MutableSharedFlow<TransportEvent>(extraBufferCapacity = 128)
    override val events: Flow<TransportEvent> = _events.asSharedFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.IDLE)
    override val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _discoveredTables = MutableStateFlow<List<DiscoveredTable>>(emptyList())
    override val discoveredTables: StateFlow<List<DiscoveredTable>> = _discoveredTables.asStateFlow()

    private val _connectedPeers = MutableStateFlow<List<ConnectedPeer>>(emptyList())
    override val connectedPeers: StateFlow<List<ConnectedPeer>> = _connectedPeers.asStateFlow()

    private val pendingEndpointNames = ConcurrentHashMap<String, String>()
    private var isAdvertising = false

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.BYTES) {
                val bytes = payload.asBytes() ?: return
                _events.tryEmit(TransportEvent.PayloadReceived(endpointId, bytes))
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            // Les messages JSON sont compacts (< 32 Ko) et reçus en une seule trame BYTES.
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            pendingEndpointNames[endpointId] = info.endpointName
            // L'authentification applicative se fait par code PIN géant à 4 chiffres juste après.
            client.acceptConnection(endpointId, payloadCallback)
                .addOnFailureListener { error ->
                    pendingEndpointNames.remove(endpointId)
                    _events.tryEmit(
                        TransportEvent.TransportError(
                            error.localizedMessage ?: "Failed to accept Nearby connection",
                        ),
                    )
                }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            val displayName = pendingEndpointNames.remove(endpointId) ?: endpointId
            if (result.status.isSuccess) {
                val peer = ConnectedPeer(endpointId = endpointId, displayName = displayName)
                _connectedPeers.value = _connectedPeers.value.filterNot { it.endpointId == endpointId } + peer
                _connectionStatus.value = ConnectionStatus.CONNECTED
                _events.tryEmit(TransportEvent.PeerConnected(peer))
            } else {
                _events.tryEmit(
                    TransportEvent.TransportError(
                        result.status.statusMessage ?: "Nearby connection rejected (${result.status.statusCode})",
                    ),
                )
                if (_connectedPeers.value.isEmpty()) {
                    _connectionStatus.value = if (isAdvertising) {
                        ConnectionStatus.ADVERTISING
                    } else {
                        ConnectionStatus.IDLE
                    }
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            pendingEndpointNames.remove(endpointId)
            _connectedPeers.value = _connectedPeers.value.filterNot { it.endpointId == endpointId }
            _events.tryEmit(TransportEvent.PeerDisconnected(endpointId))
            if (_connectedPeers.value.isEmpty()) {
                _connectionStatus.value = if (isAdvertising) {
                    ConnectionStatus.ADVERTISING
                } else {
                    ConnectionStatus.IDLE
                }
            }
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            val table = DiscoveredTable(
                endpointId = endpointId,
                displayName = info.endpointName,
                tableName = info.endpointName,
            )
            _discoveredTables.value = _discoveredTables.value.filterNot { it.endpointId == endpointId } + table
            _events.tryEmit(TransportEvent.TableFound(table))
        }

        override fun onEndpointLost(endpointId: String) {
            _discoveredTables.value = _discoveredTables.value.filterNot { it.endpointId == endpointId }
            _events.tryEmit(TransportEvent.TableLost(endpointId))
        }
    }

    override suspend fun startHosting(tableName: String): Result<Unit> = runNearbyCall {
        client.stopDiscovery()
        client.stopAdvertising()
        val options = AdvertisingOptions.Builder()
            .setStrategy(STRATEGY)
            .build()
        client.startAdvertising(
            tableName,
            SERVICE_ID,
            connectionLifecycleCallback,
            options,
        ).await()
        isAdvertising = true
        _connectionStatus.value = ConnectionStatus.ADVERTISING
    }

    override suspend fun startDiscovery(): Result<Unit> = runNearbyCall {
        client.stopAdvertising()
        client.stopDiscovery()
        isAdvertising = false
        _discoveredTables.value = emptyList()
        val options = DiscoveryOptions.Builder()
            .setStrategy(STRATEGY)
            .build()
        client.startDiscovery(
            SERVICE_ID,
            endpointDiscoveryCallback,
            options,
        ).await()
        _connectionStatus.value = ConnectionStatus.DISCOVERING
    }

    override suspend fun connectToEndpoint(
        endpointId: String,
        localDisplayName: String,
    ): Result<Unit> = runNearbyCall {
        _connectionStatus.value = ConnectionStatus.CONNECTING
        client.requestConnection(
            localDisplayName,
            endpointId,
            connectionLifecycleCallback,
        ).await()
    }

    override suspend fun sendToEndpoint(endpointId: String, bytes: ByteArray): Result<Unit> =
        runNearbyCall {
            client.sendPayload(endpointId, Payload.fromBytes(bytes)).await()
        }

    override suspend fun broadcast(bytes: ByteArray): Result<Unit> = runNearbyCall {
        val targets = _connectedPeers.value.map { it.endpointId }
        if (targets.isNotEmpty()) {
            client.sendPayload(targets, Payload.fromBytes(bytes)).await()
        }
    }

    override fun disconnectEndpoint(endpointId: String) {
        pendingEndpointNames.remove(endpointId)
        client.disconnectFromEndpoint(endpointId)
        _connectedPeers.value = _connectedPeers.value.filterNot { it.endpointId == endpointId }
    }

    override fun stopAll() {
        isAdvertising = false
        pendingEndpointNames.clear()
        runCatching { client.stopAdvertising() }
        runCatching { client.stopDiscovery() }
        runCatching { client.stopAllEndpoints() }
        _discoveredTables.value = emptyList()
        _connectedPeers.value = emptyList()
        _connectionStatus.value = ConnectionStatus.IDLE
    }

    private inline fun runNearbyCall(block: () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (ce: CancellationException) {
        throw ce
    } catch (error: Exception) {
        _connectionStatus.value = ConnectionStatus.ERROR
        _events.tryEmit(
            TransportEvent.TransportError(error.localizedMessage ?: error::class.java.simpleName),
        )
        Result.failure(error)
    }

    companion object {
        const val SERVICE_ID: String = "fr.antoinehory.greenbeedarts.nearby.v1"
        val STRATEGY: Strategy = Strategy.P2P_STAR
    }
}
