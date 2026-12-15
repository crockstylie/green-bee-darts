package fr.antoinehory.greenbeedarts.ui.lobby

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.data.local.MatchSerialization
import fr.antoinehory.greenbeedarts.data.multiplayer.DiscoveredTable
import fr.antoinehory.greenbeedarts.data.multiplayer.MultiplayerPhase
import fr.antoinehory.greenbeedarts.data.multiplayer.NearbyPermissions
import fr.antoinehory.greenbeedarts.data.multiplayer.PeerRole
import fr.antoinehory.greenbeedarts.data.multiplayer.TablePeerInfo
import fr.antoinehory.greenbeedarts.data.multiplayer.TableSessionInfo
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.ui.components.BrassActionButton
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.PubSelectChip
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.components.SlateBackButton
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor

/**
 * Route Stateful du hall multijoueur local (Google Nearby Connections `P2P_STAR`).
 */
@Composable
fun LobbyRoute(
    viewModel: LobbyViewModel,
    onBack: () -> Unit,
    onMatchStarted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshPermissions()
    }

    LaunchedEffect(viewModel) {
        viewModel.matchStarted.collect {
            onMatchStarted()
        }
    }

    LobbyScreen(
        state = state,
        onBack = {
            viewModel.leaveLobby()
            onBack()
        },
        onRequestPermissions = {
            permissionLauncher.launch(NearbyPermissions.requiredPermissions().toTypedArray())
        },
        onSelectTab = viewModel::selectTab,
        onPlayerNameChange = viewModel::updatePlayerName,
        onSelectSessionType = viewModel::selectSessionType,
        onSelectQuickMode = viewModel::selectQuickMode,
        onOpenHostTable = viewModel::openHostTable,
        onStartMatch = viewModel::startMatch,
        onStartDiscovery = viewModel::startDiscovery,
        onSelectJoinRole = viewModel::selectJoinRole,
        onSelectTable = viewModel::selectTable,
        onPinChange = viewModel::updatePinInput,
        onJoinTable = viewModel::joinSelectedTable,
        onLeaveTable = viewModel::leaveLobby,
        modifier = modifier,
    )
}

/**
 * Écran UI du hall multijoueur local style Pub Irlandais × *Beenness*.
 */
@Composable
fun LobbyScreen(
    state: LobbyUiState,
    onBack: () -> Unit,
    onRequestPermissions: () -> Unit,
    onSelectTab: (LobbyTab) -> Unit,
    onPlayerNameChange: (String) -> Unit,
    onSelectSessionType: (PlaySessionType) -> Unit,
    onSelectQuickMode: (GameModeId, Int) -> Unit,
    onOpenHostTable: () -> Unit,
    onStartMatch: () -> Unit,
    onStartDiscovery: () -> Unit,
    onSelectJoinRole: (PeerRole) -> Unit,
    onSelectTable: (DiscoveredTable) -> Unit,
    onPinChange: (String) -> Unit,
    onJoinTable: () -> Unit,
    onLeaveTable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()

    PubWoodBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // En-tête compact avec bouton retour ardoise
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SlateBackButton(onClick = onBack)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.lobby_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = brassLight,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.lobby_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = chalkMuted,
                    )
                }
            }

            // Carte pédagogique de permissions (zéro GPS sur Android 12+)
            if (!state.hasPermissions) {
                ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.lobby_permissions_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = brassLight,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.lobby_permissions_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = chalkText.copy(alpha = 0.9f),
                        )
                        BrassActionButton(
                            text = stringResource(R.string.lobby_permissions_cta),
                            onClick = onRequestPermissions,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Sélecteur Hôte / Rejoindre
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PubSelectChip(
                    label = stringResource(R.string.lobby_tab_host),
                    selected = state.activeTab == LobbyTab.HOST,
                    onClick = { onSelectTab(LobbyTab.HOST) },
                    modifier = Modifier.weight(1f),
                )
                PubSelectChip(
                    label = stringResource(R.string.lobby_tab_join),
                    selected = state.activeTab == LobbyTab.JOIN,
                    onClick = { onSelectTab(LobbyTab.JOIN) },
                    modifier = Modifier.weight(1f),
                )
            }

            // Pseudo joueur local (hors salle d'attente)
            if (state.multiplayer.phase == MultiplayerPhase.IDLE ||
                state.multiplayer.phase == MultiplayerPhase.DISCOVERING
            ) {
                OutlinedTextField(
                    value = state.playerName,
                    onValueChange = onPlayerNameChange,
                    label = { Text(stringResource(R.string.lobby_player_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = brassLight,
                        unfocusedBorderColor = brassLight.copy(alpha = 0.45f),
                        focusedTextColor = chalkText,
                        unfocusedTextColor = chalkText,
                        focusedLabelColor = brassLight,
                        unfocusedLabelColor = chalkMuted,
                        cursorColor = brassLight,
                    ),
                )
            }

            if (state.activeTab == LobbyTab.HOST) {
                HostLobbySection(
                    state = state,
                    onSelectSessionType = onSelectSessionType,
                    onSelectQuickMode = onSelectQuickMode,
                    onOpenHostTable = onOpenHostTable,
                    onStartMatch = onStartMatch,
                    onLeaveTable = onLeaveTable,
                )
            } else {
                JoinLobbySection(
                    state = state,
                    onStartDiscovery = onStartDiscovery,
                    onSelectJoinRole = onSelectJoinRole,
                    onSelectTable = onSelectTable,
                    onPinChange = onPinChange,
                    onJoinTable = onJoinTable,
                    onLeaveTable = onLeaveTable,
                )
            }

            // Messages d'erreur / refus de PIN
            val errorText = when {
                state.multiplayer.joinRejectedReason == "INVALID_PIN" ->
                    stringResource(R.string.lobby_error_invalid_pin)
                state.multiplayer.lastError != null -> state.multiplayer.lastError
                else -> state.statusMessage
            }
            if (!errorText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = emerald.copy(alpha = 0.25f),
                    border = BorderStroke(1.2.dp, brassLight),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = brassLight,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HostLobbySection(
    state: LobbyUiState,
    onSelectSessionType: (PlaySessionType) -> Unit,
    onSelectQuickMode: (GameModeId, Int) -> Unit,
    onOpenHostTable: () -> Unit,
    onStartMatch: () -> Unit,
    onLeaveTable: () -> Unit,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()
    val session = state.multiplayer.session

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Configuration rapide de la table
        ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.lobby_session_mode_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = brassLight,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PubSelectChip(
                        label = stringResource(R.string.lobby_mode_virtual),
                        selected = state.selectedSessionType == PlaySessionType.VIRTUAL_DARTS,
                        onClick = { onSelectSessionType(PlaySessionType.VIRTUAL_DARTS) },
                        modifier = Modifier.weight(1f),
                    )
                    PubSelectChip(
                        label = stringResource(R.string.lobby_mode_scorer),
                        selected = state.selectedSessionType == PlaySessionType.REAL_BOARD_SCORER,
                        onClick = { onSelectSessionType(PlaySessionType.REAL_BOARD_SCORER) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = stringResource(R.string.lobby_variant_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = brassLight,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PubSelectChip(
                        label = "501",
                        selected = state.selectedMode == GameModeId.X01 && state.x01StartScore == 501,
                        onClick = { onSelectQuickMode(GameModeId.X01, 501) },
                    )
                    PubSelectChip(
                        label = "301",
                        selected = state.selectedMode == GameModeId.X01 && state.x01StartScore == 301,
                        onClick = { onSelectQuickMode(GameModeId.X01, 301) },
                    )
                    PubSelectChip(
                        label = "Cricket",
                        selected = state.selectedMode == GameModeId.CRICKET,
                        onClick = { onSelectQuickMode(GameModeId.CRICKET, 501) },
                    )
                    PubSelectChip(
                        label = "Shanghai",
                        selected = state.selectedMode == GameModeId.SHANGHAI,
                        onClick = { onSelectQuickMode(GameModeId.SHANGHAI, 501) },
                    )
                    PubSelectChip(
                        label = "Clock",
                        selected = state.selectedMode == GameModeId.AROUND_THE_CLOCK,
                        onClick = { onSelectQuickMode(GameModeId.AROUND_THE_CLOCK, 501) },
                    )
                    PubSelectChip(
                        label = "High Score",
                        selected = state.selectedMode == GameModeId.HIGH_SCORE,
                        onClick = { onSelectQuickMode(GameModeId.HIGH_SCORE, 501) },
                    )
                }
            }
        }

        if (session == null || !state.multiplayer.isHost) {
            BrassActionButton(
                text = stringResource(R.string.lobby_open_table),
                onClick = onOpenHostTable,
                enabled = state.hasPermissions && state.playerName.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            // Carte géante PIN laiton + nom de table conviviale
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = emerald.copy(alpha = 0.24f),
                border = BorderStroke(2.dp, brassLight),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = session.tableName.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = brassLight,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.lobby_pin_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = chalkMuted,
                    )
                    Text(
                        text = session.pin.chunked(1).joinToString(" "),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum",
                            letterSpacing = 6.sp,
                        ),
                        color = brassLight,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Roster en direct
            RosterCard(session = session)

            BrassActionButton(
                text = stringResource(R.string.lobby_start_match),
                onClick = onStartMatch,
                enabled = state.canStartMatch,
                modifier = Modifier.fillMaxWidth(),
            )
            SlateActionButton(
                text = stringResource(R.string.lobby_close_table),
                onClick = onLeaveTable,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun JoinLobbySection(
    state: LobbyUiState,
    onStartDiscovery: () -> Unit,
    onSelectJoinRole: (PeerRole) -> Unit,
    onSelectTable: (DiscoveredTable) -> Unit,
    onPinChange: (String) -> Unit,
    onJoinTable: () -> Unit,
    onLeaveTable: () -> Unit,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()
    val mp = state.multiplayer

    if (mp.phase == MultiplayerPhase.WAITING_IN_LOBBY && mp.session != null) {
        val rules = MatchSerialization.decodeRules(mp.session.rulesJson)
        val modeLabel = if (rules.mode == GameModeId.X01) {
            "X01 ${rules.x01StartScore}"
        } else {
            rules.mode.name.replace('_', ' ')
        }
        val sessionLabel = if (mp.session.sessionType == PlaySessionType.REAL_BOARD_SCORER.name) {
            stringResource(R.string.lobby_mode_scorer)
        } else {
            stringResource(R.string.lobby_mode_virtual)
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = mp.session.tableName,
                        style = MaterialTheme.typography.titleLarge,
                        color = brassLight,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "$sessionLabel • $modeLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = chalkText,
                    )
                    Text(
                        text = stringResource(R.string.lobby_waiting_host),
                        style = MaterialTheme.typography.bodySmall,
                        color = chalkMuted,
                    )
                }
            }

            RosterCard(session = mp.session)

            SlateActionButton(
                text = stringResource(R.string.lobby_leave_table),
                onClick = onLeaveTable,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Choix du rôle : Joueur ou Tableau d'affichage (Spectateur)
        ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.lobby_role_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = brassLight,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PubSelectChip(
                        label = stringResource(R.string.lobby_role_player),
                        selected = state.selectedJoinRole == PeerRole.PLAYER,
                        onClick = { onSelectJoinRole(PeerRole.PLAYER) },
                        modifier = Modifier.weight(1f),
                    )
                    PubSelectChip(
                        label = stringResource(R.string.lobby_role_scoreboard),
                        selected = state.selectedJoinRole == PeerRole.SPECTATOR_SCOREBOARD,
                        onClick = { onSelectJoinRole(PeerRole.SPECTATOR_SCOREBOARD) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        BrassActionButton(
            text = if (mp.phase == MultiplayerPhase.DISCOVERING) {
                stringResource(R.string.lobby_scanning_refresh)
            } else {
                stringResource(R.string.lobby_scan_tables)
            },
            onClick = onStartDiscovery,
            enabled = state.hasPermissions,
            modifier = Modifier.fillMaxWidth(),
        )

        // Tables détectées à proximité
        ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.lobby_nearby_tables_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = brassLight,
                )
                if (mp.discoveredTables.isEmpty()) {
                    Text(
                        text = if (mp.phase == MultiplayerPhase.DISCOVERING) {
                            stringResource(R.string.lobby_searching_hint)
                        } else {
                            stringResource(R.string.lobby_no_tables_yet)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = chalkMuted,
                    )
                } else {
                    mp.discoveredTables.forEach { table ->
                        val isSelected = state.selectedTable?.endpointId == table.endpointId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectTable(table) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) emerald.copy(alpha = 0.35f) else ambience.chalkboardBgHex.toComposeColor(),
                            border = BorderStroke(
                                if (isSelected) 1.8.dp else 1.dp,
                                if (isSelected) brassLight else brassLight.copy(alpha = 0.35f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = table.tableName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = chalkText,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (isSelected) {
                                    Text(
                                        text = "✓",
                                        color = brassLight,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.selectedTable != null) {
            OutlinedTextField(
                value = state.pinInput,
                onValueChange = onPinChange,
                label = { Text(stringResource(R.string.lobby_pin_input_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = brassLight,
                    unfocusedBorderColor = brassLight.copy(alpha = 0.5f),
                    focusedTextColor = brassLight,
                    unfocusedTextColor = chalkText,
                    focusedLabelColor = brassLight,
                    unfocusedLabelColor = chalkMuted,
                    cursorColor = brassLight,
                ),
            )

            BrassActionButton(
                text = if (mp.phase == MultiplayerPhase.JOINING) {
                    stringResource(R.string.lobby_joining)
                } else {
                    stringResource(R.string.lobby_join_table_cta)
                },
                onClick = onJoinTable,
                enabled = state.pinInput.length == 4 && mp.phase != MultiplayerPhase.JOINING,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RosterCard(session: TableSessionInfo) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()

    ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.lobby_roster_label, session.peers.size),
                style = MaterialTheme.typography.labelSmall,
                color = brassLight,
            )
            session.peers.forEach { peer ->
                RosterPeerRow(peer = peer, emerald = emerald, brassLight = brassLight, chalkText = chalkText, chalkMuted = chalkMuted)
            }
        }
    }
}

@Composable
private fun RosterPeerRow(
    peer: TablePeerInfo,
    emerald: androidx.compose.ui.graphics.Color,
    brassLight: androidx.compose.ui.graphics.Color,
    chalkText: androidx.compose.ui.graphics.Color,
    chalkMuted: androidx.compose.ui.graphics.Color,
) {
    val roleLabel = when (peer.role) {
        PeerRole.HOST -> stringResource(R.string.lobby_badge_host)
        PeerRole.PLAYER -> stringResource(R.string.lobby_badge_player)
        PeerRole.SPECTATOR_SCOREBOARD -> stringResource(R.string.lobby_badge_scoreboard)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = if (peer.isConnected) emerald else chalkMuted.copy(alpha = 0.4f),
                modifier = Modifier.size(9.dp),
            ) {}
            Spacer(Modifier.width(8.dp))
            Text(
                text = peer.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (peer.isConnected) chalkText else chalkMuted,
                fontWeight = FontWeight.Medium,
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = brassLight.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, brassLight.copy(alpha = 0.6f)),
        ) {
            Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelSmall,
                color = brassLight,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}
