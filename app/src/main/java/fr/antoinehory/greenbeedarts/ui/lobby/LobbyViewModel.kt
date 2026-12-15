package fr.antoinehory.greenbeedarts.ui.lobby

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.antoinehory.greenbeedarts.GreenBeeApplication
import fr.antoinehory.greenbeedarts.data.multiplayer.DiscoveredTable
import fr.antoinehory.greenbeedarts.data.multiplayer.MultiplayerPhase
import fr.antoinehory.greenbeedarts.data.multiplayer.MultiplayerSessionState
import fr.antoinehory.greenbeedarts.data.multiplayer.NearbyPermissions
import fr.antoinehory.greenbeedarts.data.multiplayer.PeerRole
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Onglet actif du hall multijoueur local.
 */
enum class LobbyTab {
    HOST,
    JOIN,
}

/**
 * État UI immuable du hall multijoueur local (Nearby Connections).
 */
data class LobbyUiState(
    val activeTab: LobbyTab = LobbyTab.HOST,
    val hasPermissions: Boolean = false,
    val playerName: String = "Crock",
    val selectedSessionType: PlaySessionType = PlaySessionType.VIRTUAL_DARTS,
    val selectedMode: GameModeId = GameModeId.X01,
    val x01StartScore: Int = 501,
    val selectedJoinRole: PeerRole = PeerRole.PLAYER,
    val selectedTable: DiscoveredTable? = null,
    val pinInput: String = "",
    val statusMessage: String? = null,
    val multiplayer: MultiplayerSessionState = MultiplayerSessionState(),
) {
    val canStartMatch: Boolean
        get() {
            val session = multiplayer.session ?: return false
            return multiplayer.isHost &&
                multiplayer.phase == MultiplayerPhase.HOSTING_LOBBY &&
                session.peers.any { it.role != PeerRole.SPECTATOR_SCOREBOARD }
        }
}

/**
 * ViewModel du hall multijoueur local pilotant [fr.antoinehory.greenbeedarts.data.multiplayer.MultiplayerSessionController].
 */
class LobbyViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GreenBeeApplication
    private val controller = app.multiplayerController

    private val _uiState = MutableStateFlow(
        LobbyUiState(
            hasPermissions = NearbyPermissions.hasAllPermissions(application),
            multiplayer = controller.state.value,
        ),
    )
    val uiState: StateFlow<LobbyUiState> = _uiState.asStateFlow()

    val matchStarted: SharedFlow<MatchState> = controller.matchStarted

    init {
        viewModelScope.launch {
            controller.state.collect { mpState ->
                _uiState.update { current ->
                    val resolvedTab = when {
                        mpState.isHost && mpState.isActive -> LobbyTab.HOST
                        !mpState.isHost && mpState.isActive -> LobbyTab.JOIN
                        else -> current.activeTab
                    }
                    current.copy(
                        activeTab = resolvedTab,
                        multiplayer = mpState,
                        selectedTable = current.selectedTable?.takeIf { sel ->
                            mpState.discoveredTables.any { it.endpointId == sel.endpointId }
                        },
                    )
                }
            }
        }
    }

    fun refreshPermissions() {
        _uiState.update {
            it.copy(hasPermissions = NearbyPermissions.hasAllPermissions(getApplication()))
        }
    }

    fun selectTab(tab: LobbyTab) {
        if (_uiState.value.multiplayer.phase == MultiplayerPhase.WAITING_IN_LOBBY) return
        _uiState.update { it.copy(activeTab = tab, statusMessage = null) }
    }

    fun updatePlayerName(name: String) {
        _uiState.update { it.copy(playerName = name.take(18)) }
    }

    fun selectSessionType(type: PlaySessionType) {
        _uiState.update { it.copy(selectedSessionType = type) }
        syncHostRulesIfOpen()
    }

    fun selectQuickMode(mode: GameModeId, x01Start: Int = 501) {
        _uiState.update {
            it.copy(
                selectedMode = mode,
                x01StartScore = x01Start,
            )
        }
        syncHostRulesIfOpen()
    }

    fun selectJoinRole(role: PeerRole) {
        val safeRole = if (role == PeerRole.HOST) PeerRole.PLAYER else role
        _uiState.update { it.copy(selectedJoinRole = safeRole) }
    }

    fun selectTable(table: DiscoveredTable) {
        _uiState.update { it.copy(selectedTable = table, statusMessage = null) }
    }

    fun updatePinInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(4)
        _uiState.update { it.copy(pinInput = digitsOnly, statusMessage = null) }
    }

    fun openHostTable() {
        val snapshot = _uiState.value
        if (!snapshot.hasPermissions) return
        val rules = buildSelectedRules(snapshot)
        viewModelScope.launch {
            controller.startHosting(
                hostPlayerName = snapshot.playerName,
                sessionType = snapshot.selectedSessionType,
                rules = rules,
            )
        }
    }

    fun startDiscovery() {
        if (!_uiState.value.hasPermissions) return
        viewModelScope.launch {
            controller.startDiscovery()
        }
    }

    fun joinSelectedTable() {
        val snapshot = _uiState.value
        val table = snapshot.selectedTable ?: return
        if (snapshot.pinInput.length != 4) return
        viewModelScope.launch {
            controller.joinTable(
                table = table,
                playerName = snapshot.playerName,
                pin = snapshot.pinInput,
                role = snapshot.selectedJoinRole,
            )
        }
    }

    fun startMatch() {
        controller.startMatch()
    }

    fun leaveLobby() {
        controller.closeSession()
        _uiState.update {
            it.copy(
                selectedTable = null,
                pinInput = "",
                statusMessage = null,
            )
        }
    }

    private fun syncHostRulesIfOpen() {
        val snapshot = _uiState.value
        if (snapshot.multiplayer.isHost && snapshot.multiplayer.phase == MultiplayerPhase.HOSTING_LOBBY) {
            controller.updateLobbyRules(snapshot.selectedSessionType, buildSelectedRules(snapshot))
        }
    }

    private fun buildSelectedRules(state: LobbyUiState): DartRulesConfig = when (state.selectedMode) {
        GameModeId.X01 -> DartRulesConfig.quick501().copy(x01StartScore = state.x01StartScore)
        GameModeId.CRICKET -> DartRulesConfig.quickCricket()
        else -> DartRulesConfig(mode = state.selectedMode)
    }
}
