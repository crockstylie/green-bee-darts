package fr.antoinehory.greenbeedarts.data.multiplayer

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * État de la couche de transport local (Nearby Connections ou loopback de test JVM).
 */
enum class ConnectionStatus {
    IDLE,
    ADVERTISING,
    DISCOVERING,
    CONNECTING,
    CONNECTED,
    ERROR,
}

/**
 * Table locale détectée à proximité.
 */
data class DiscoveredTable(
    val endpointId: String,
    val displayName: String,
    val tableName: String,
)

/**
 * Pair actuellement connecté sur la topologie `P2P_STAR`.
 */
data class ConnectedPeer(
    val endpointId: String,
    val displayName: String,
)

/**
 * Événement émis par le transport vers [MultiplayerSessionController].
 */
sealed interface TransportEvent {
    data class TableFound(val table: DiscoveredTable) : TransportEvent
    data class TableLost(val endpointId: String) : TransportEvent
    data class PeerConnected(val peer: ConnectedPeer) : TransportEvent
    data class PeerDisconnected(val endpointId: String) : TransportEvent
    data class PayloadReceived(val endpointId: String, val bytes: ByteArray) : TransportEvent {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is PayloadReceived) return false
            return endpointId == other.endpointId && bytes.contentEquals(other.bytes)
        }

        override fun hashCode(): Int = 31 * endpointId.hashCode() + bytes.contentHashCode()
    }
    data class TransportError(val message: String) : TransportEvent
}

/**
 * Abstraction du transport P2P local permettant de tester l'intégralité du protocole
 * et de la synchronisation hôte/clients sur JVM sans matériel physique.
 */
interface MultiplayerTransport {
    val events: Flow<TransportEvent>
    val connectionStatus: StateFlow<ConnectionStatus>
    val discoveredTables: StateFlow<List<DiscoveredTable>>
    val connectedPeers: StateFlow<List<ConnectedPeer>>

    suspend fun startHosting(tableName: String): Result<Unit>
    suspend fun startDiscovery(): Result<Unit>
    suspend fun connectToEndpoint(endpointId: String, localDisplayName: String): Result<Unit>
    suspend fun sendToEndpoint(endpointId: String, bytes: ByteArray): Result<Unit>
    suspend fun broadcast(bytes: ByteArray): Result<Unit>
    fun disconnectEndpoint(endpointId: String)
    fun stopAll()
}
