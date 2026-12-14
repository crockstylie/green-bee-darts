package fr.antoinehory.greenbeedarts.ui.settings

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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.data.preferences.UserPreferences
import fr.antoinehory.greenbeedarts.domain.model.BotPace
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.PubSelectChip
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import java.util.Locale

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        prefs = prefs,
        onBack = onBack,
        onSensitivityChange = viewModel::setSensorSensitivity,
        onTouchOnlyChange = viewModel::setTouchOnlyAim,
        onLeftHandedChange = viewModel::setLeftHanded,
        onTargetHaloChange = viewModel::setShowTargetHalo,
        onWireBounceChange = viewModel::setWireBounceEnabled,
        onDartCollisionChange = viewModel::setDartCollisionEnabled,
        onDefaultDifficultyChange = viewModel::setDefaultDifficulty,
        onBotPaceChange = viewModel::setBotPace,
        onKeepScreenOnScorerChange = viewModel::setKeepScreenOnScorer,
        onKeepScreenOnVirtualChange = viewModel::setKeepScreenOnVirtual,
        onEcoDimChange = viewModel::setBatteryEcoDimming,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onTouchOnlyChange: (Boolean) -> Unit,
    onLeftHandedChange: (Boolean) -> Unit,
    onTargetHaloChange: (Boolean) -> Unit,
    onWireBounceChange: (Boolean) -> Unit,
    onDartCollisionChange: (Boolean) -> Unit,
    onDefaultDifficultyChange: (DifficultyLevel) -> Unit,
    onBotPaceChange: (BotPace) -> Unit,
    onKeepScreenOnScorerChange: (Boolean) -> Unit,
    onKeepScreenOnVirtualChange: (Boolean) -> Unit,
    onEcoDimChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()

    PubWoodBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SlateActionButton(text = "←", onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = brassLight,
                )
            }

            // Capteurs & Contrôles
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.settings_controls).uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.settings_sensitivity), style = MaterialTheme.typography.bodyMedium, color = chalkText)
                        Text(String.format(Locale.US, "%.2f×", prefs.sensorSensitivity), style = MaterialTheme.typography.bodyMedium, color = brassLight)
                    }
                    Slider(
                        value = prefs.sensorSensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = brassLight,
                            activeTrackColor = emerald,
                        ),
                    )
                    PrefSwitchRow(stringResource(R.string.settings_touch_only), prefs.touchOnlyAim, onTouchOnlyChange, emerald, brassLight, chalkText)
                    PrefSwitchRow(stringResource(R.string.settings_left_handed), prefs.leftHanded, onLeftHandedChange, emerald, brassLight, chalkText)
                    PrefSwitchRow(stringResource(R.string.settings_target_halo), prefs.showTargetHalo, onTargetHaloChange, emerald, brassLight, chalkText)
                }
            }

            // Physique & Difficulté
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.settings_physics).uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight)
                    PrefSwitchRow(stringResource(R.string.setup_wire_bounce), prefs.wireBounceEnabled, onWireBounceChange, emerald, brassLight, chalkText)
                    PrefSwitchRow(stringResource(R.string.setup_dart_collision), prefs.dartCollisionEnabled, onDartCollisionChange, emerald, brassLight, chalkText)
                    Text(stringResource(R.string.settings_default_diff).uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DifficultyLevel.entries.forEach { diff ->
                            PubSelectChip(diff.name.replace('_', ' '), prefs.defaultDifficulty == diff, { onDefaultDifficultyChange(diff) })
                        }
                    }
                }
            }

            // Bots Pub
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.settings_bots).uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight)
                    Text(stringResource(R.string.settings_bot_pace), style = MaterialTheme.typography.bodyMedium, color = chalkText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PubSelectChip(stringResource(R.string.settings_pace_fast), prefs.botPace == BotPace.FAST, { onBotPaceChange(BotPace.FAST) }, Modifier.weight(1f))
                        PubSelectChip(stringResource(R.string.settings_pace_normal), prefs.botPace == BotPace.NORMAL, { onBotPaceChange(BotPace.NORMAL) }, Modifier.weight(1f))
                        PubSelectChip(stringResource(R.string.settings_pace_relaxed), prefs.botPace == BotPace.RELAXED, { onBotPaceChange(BotPace.RELAXED) }, Modifier.weight(1f))
                    }
                }
            }

            // Batterie & Affichage
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.settings_battery).uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight)
                    PrefSwitchRow(stringResource(R.string.settings_keep_on_scorer), prefs.keepScreenOnScorer, onKeepScreenOnScorerChange, emerald, brassLight, chalkText)
                    PrefSwitchRow(stringResource(R.string.settings_keep_on_virtual), prefs.keepScreenOnVirtual, onKeepScreenOnVirtualChange, emerald, brassLight, chalkText)
                    PrefSwitchRow(stringResource(R.string.settings_eco_dim), prefs.batteryEcoDimming, onEcoDimChange, emerald, brassLight, chalkText)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PrefSwitchRow(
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
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = textColor, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = brassLight, checkedTrackColor = emerald),
        )
    }
}
