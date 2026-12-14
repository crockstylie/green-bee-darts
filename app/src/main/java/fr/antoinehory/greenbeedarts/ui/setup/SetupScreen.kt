package fr.antoinehory.greenbeedarts.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.board.DartPhysicsConfig
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.rules.CricketMode
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.domain.rules.X01InMode
import fr.antoinehory.greenbeedarts.domain.rules.X01OutMode
import fr.antoinehory.greenbeedarts.ui.components.BrassActionButton
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.PubSelectChip
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.game.MatchLaunchConfig
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor

/**
 * Configuration de partie Lot 1 (Virtuel / Compteur, X01 / Cricket, Pass & Play 1–8 joueurs,
 * difficulté, réalisme physique, main de jeu et mode de visée).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    initialSessionType: PlaySessionType,
    onBack: () -> Unit,
    onStartMatch: (MatchLaunchConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()

    var sessionType by remember { mutableStateOf(initialSessionType) }
    var mode by remember { mutableStateOf(GameModeId.X01) }
    var x01Start by remember { mutableStateOf(501) }
    var x01In by remember { mutableStateOf(X01InMode.STRAIGHT_IN) }
    var x01Out by remember { mutableStateOf(X01OutMode.DOUBLE_OUT) }
    var showCheckoutHint by remember { mutableStateOf(true) }
    var cricketMode by remember { mutableStateOf(CricketMode.STANDARD) }
    var cricketRandom by remember { mutableStateOf(false) }
    var difficulty by remember { mutableStateOf(DifficultyLevel.NORMAL) }
    var wireBounce by remember { mutableStateOf(true) }
    var dartCollision by remember { mutableStateOf(true) }
    var leftHanded by remember { mutableStateOf(false) }
    var touchOnly by remember { mutableStateOf(false) }

    val players = remember { mutableStateListOf("Crock", "Sean") }

    PubWoodBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // En-tête
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SlateActionButton(text = "←", onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.setup_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = brassLight,
                )
            }

            // Session & Variante
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.setup_session_type))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PubSelectChip(
                            label = stringResource(R.string.setup_virtual),
                            selected = sessionType == PlaySessionType.VIRTUAL_DARTS,
                            onClick = { sessionType = PlaySessionType.VIRTUAL_DARTS },
                            modifier = Modifier.weight(1f),
                        )
                        PubSelectChip(
                            label = stringResource(R.string.setup_scorer),
                            selected = sessionType == PlaySessionType.REAL_BOARD_SCORER,
                            onClick = { sessionType = PlaySessionType.REAL_BOARD_SCORER },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    SectionLabel(stringResource(R.string.setup_variant))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PubSelectChip(
                            label = stringResource(R.string.setup_variant_x01),
                            selected = mode == GameModeId.X01,
                            onClick = { mode = GameModeId.X01 },
                            modifier = Modifier.weight(1f),
                        )
                        PubSelectChip(
                            label = stringResource(R.string.setup_variant_cricket),
                            selected = mode == GameModeId.CRICKET,
                            onClick = { mode = GameModeId.CRICKET },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Règles spécifiques X01 / Cricket
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (mode == GameModeId.X01) {
                        SectionLabel(stringResource(R.string.setup_x01_start))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DartRulesConfig.X01_PRESETS.forEach { score ->
                                PubSelectChip(
                                    label = score.toString(),
                                    selected = x01Start == score,
                                    onClick = { x01Start = score },
                                )
                            }
                        }

                        SectionLabel(stringResource(R.string.setup_x01_in))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            X01InMode.entries.forEach { option ->
                                PubSelectChip(
                                    label = option.name.replace('_', ' '),
                                    selected = x01In == option,
                                    onClick = { x01In = option },
                                )
                            }
                        }

                        SectionLabel(stringResource(R.string.setup_x01_out))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            X01OutMode.entries.forEach { option ->
                                PubSelectChip(
                                    label = option.name.replace('_', ' '),
                                    selected = x01Out == option,
                                    onClick = { x01Out = option },
                                )
                            }
                        }

                        SettingSwitchRow(
                            label = stringResource(R.string.setup_checkout_hint),
                            checked = showCheckoutHint,
                            onCheckedChange = { showCheckoutHint = it },
                            emerald = emerald,
                            brassLight = brassLight,
                            textColor = chalkText,
                        )
                    } else {
                        SectionLabel(stringResource(R.string.setup_cricket_mode))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CricketMode.entries.forEach { option ->
                                PubSelectChip(
                                    label = option.name.replace('_', ' '),
                                    selected = cricketMode == option,
                                    onClick = { cricketMode = option },
                                )
                            }
                        }
                        SettingSwitchRow(
                            label = stringResource(R.string.setup_cricket_random),
                            checked = cricketRandom,
                            onCheckedChange = { cricketRandom = it },
                            emerald = emerald,
                            brassLight = brassLight,
                            textColor = chalkText,
                        )
                    }
                }
            }

            // Options de jeu virtuel (difficulté, réalisme, ergonomie 1 main)
            if (sessionType == PlaySessionType.VIRTUAL_DARTS) {
                ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel(stringResource(R.string.setup_difficulty))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DifficultyLevel.entries.forEach { level ->
                                PubSelectChip(
                                    label = level.name.replace('_', ' '),
                                    selected = difficulty == level,
                                    onClick = { difficulty = level },
                                )
                            }
                        }

                        SectionLabel(stringResource(R.string.setup_realism))
                        SettingSwitchRow(
                            label = stringResource(R.string.setup_wire_bounce),
                            checked = wireBounce,
                            onCheckedChange = { wireBounce = it },
                            emerald = emerald,
                            brassLight = brassLight,
                            textColor = chalkText,
                        )
                        SettingSwitchRow(
                            label = stringResource(R.string.setup_dart_collision),
                            checked = dartCollision,
                            onCheckedChange = { dartCollision = it },
                            emerald = emerald,
                            brassLight = brassLight,
                            textColor = chalkText,
                        )

                        SectionLabel(stringResource(R.string.setup_hand_mode))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PubSelectChip(
                                label = stringResource(R.string.setup_right_handed),
                                selected = !leftHanded,
                                onClick = { leftHanded = false },
                                modifier = Modifier.weight(1f),
                            )
                            PubSelectChip(
                                label = stringResource(R.string.setup_left_handed),
                                selected = leftHanded,
                                onClick = { leftHanded = true },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        SectionLabel(stringResource(R.string.setup_aim_mode))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PubSelectChip(
                                label = stringResource(R.string.setup_aim_sensor),
                                selected = !touchOnly,
                                onClick = { touchOnly = false },
                                modifier = Modifier.weight(1f),
                            )
                            PubSelectChip(
                                label = stringResource(R.string.setup_aim_touch),
                                selected = touchOnly,
                                onClick = { touchOnly = true },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Joueurs Pass & Play (1 à 8)
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionLabel(stringResource(R.string.setup_players))
                        if (players.size < 8) {
                            TextButton(onClick = { players.add("Player ${players.size + 1}") }) {
                                Text(stringResource(R.string.setup_add_player), color = brassLight)
                            }
                        }
                    }
                    players.forEachIndexed { idx, name ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { players[idx] = it.take(18) },
                                singleLine = true,
                                label = { Text(stringResource(R.string.setup_player_hint, idx + 1)) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = brassLight,
                                    unfocusedBorderColor = chalkMuted.copy(alpha = 0.45f),
                                    focusedTextColor = chalkText,
                                    unfocusedTextColor = chalkText,
                                    focusedLabelColor = brassLight,
                                    unfocusedLabelColor = chalkMuted,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            if (players.size > 1) {
                                SlateActionButton(
                                    text = "✕",
                                    onClick = { players.removeAt(idx) },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            BrassActionButton(
                text = stringResource(R.string.setup_start_match),
                onClick = {
                    val rules = DartRulesConfig(
                        mode = mode,
                        x01StartScore = x01Start,
                        x01InMode = x01In,
                        x01OutMode = x01Out,
                        showCheckoutHint = showCheckoutHint && difficulty.showCheckoutBoardHint,
                        cricketMode = cricketMode,
                        cricketRandomNumbers = cricketRandom,
                        difficulty = difficulty,
                        physicsConfig = DartPhysicsConfig(
                            wireBounceEnabled = wireBounce,
                            dartCollisionEnabled = dartCollision,
                        ),
                    )
                    onStartMatch(
                        MatchLaunchConfig(
                            sessionType = sessionType,
                            rules = rules,
                            playerNames = players.toList(),
                            leftHanded = leftHanded,
                            touchOnlyAim = touchOnly,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val brassLight = LocalCosmeticLoadout.current.pubAmbience.brassLightHex.toComposeColor()
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = brassLight,
    )
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    emerald: androidx.compose.ui.graphics.Color,
    brassLight: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = textColor)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = brassLight,
                checkedTrackColor = emerald,
            ),
        )
    }
}
