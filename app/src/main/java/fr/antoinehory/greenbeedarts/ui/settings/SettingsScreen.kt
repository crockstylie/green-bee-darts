package fr.antoinehory.greenbeedarts.ui.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.data.playgames.PlayGamesConnectionState
import fr.antoinehory.greenbeedarts.data.preferences.LocaleHelper
import fr.antoinehory.greenbeedarts.data.preferences.UserPreferences
import fr.antoinehory.greenbeedarts.domain.model.BotPace
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.ui.common.localizedLabel
import fr.antoinehory.greenbeedarts.ui.components.BrassActionButton
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.PubSelectChip
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.components.SlateBackButton
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import java.util.Locale
import kotlin.math.roundToInt

private val PREFERRED_DOUBLES = listOf(20, 16, 12, 8)
private val LANGUAGE_OPTIONS = listOf(
    LocaleHelper.TAG_SYSTEM to null,
    "fr" to "FR",
    "en" to "EN",
    "de" to "DE",
    "es" to "ES",
    "pt" to "PT",
)

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenRules: () -> Unit = {},
    onOpenInfo: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val prefs by viewModel.uiState.collectAsStateWithLifecycle()
    val pgsState by viewModel.playGamesState.collectAsStateWithLifecycle()
    val syncFeedback by viewModel.cloudSyncFeedback.collectAsStateWithLifecycle()
    val currentLangTag = LocaleHelper.currentLanguageTag(context)

    SettingsScreen(
        prefs = prefs,
        playGamesState = pgsState,
        cloudSyncFeedback = syncFeedback,
        currentLanguageTag = currentLangTag,
        onBack = onBack,
        onSensitivityChange = viewModel::setSensorSensitivity,
        onTouchOnlyChange = viewModel::setTouchOnlyAim,
        onLeftHandedChange = viewModel::setLeftHanded,
        onTargetHaloChange = viewModel::setShowTargetHalo,
        onSoundEnabledChange = viewModel::setSoundEnabled,
        onSoundVolumeChange = viewModel::setSoundVolume,
        onHapticsEnabledChange = viewModel::setHapticsEnabled,
        onHapticOnlyPubChange = viewModel::setHapticOnlyPubMode,
        onTestAudioHaptics = viewModel::testAudioAndHaptics,
        onWireBounceChange = viewModel::setWireBounceEnabled,
        onDartCollisionChange = viewModel::setDartCollisionEnabled,
        onDefaultDifficultyChange = viewModel::setDefaultDifficulty,
        onReduceAnimationsChange = viewModel::setReduceAnimations,
        onPreferredDoubleChange = viewModel::setPreferredDouble,
        onBotPaceChange = viewModel::setBotPace,
        onKeepScreenOnScorerChange = viewModel::setKeepScreenOnScorer,
        onKeepScreenOnVirtualChange = viewModel::setKeepScreenOnVirtual,
        onEcoDimChange = viewModel::setBatteryEcoDimming,
        onLanguageChange = { tag ->
            viewModel.setAppLanguage(tag)
            LocaleHelper.applyLanguage(context, tag)
        },
        onSignInOrSyncCloud = {
            if (activity != null) viewModel.signInOrSyncCloud(activity)
        },
        onOpenPlayAchievements = {
            if (activity != null) {
                viewModel.openNativeAchievements(activity) { intent ->
                    runCatching { activity.startActivity(intent) }
                }
            }
        },
        onOpenPlayLeaderboards = {
            if (activity != null) {
                viewModel.openNativeLeaderboards(activity) { intent ->
                    runCatching { activity.startActivity(intent) }
                }
            }
        },
        onOpenRules = onOpenRules,
        onOpenInfo = onOpenInfo,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    playGamesState: PlayGamesConnectionState,
    cloudSyncFeedback: String?,
    currentLanguageTag: String,
    onBack: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onTouchOnlyChange: (Boolean) -> Unit,
    onLeftHandedChange: (Boolean) -> Unit,
    onTargetHaloChange: (Boolean) -> Unit,
    onSoundEnabledChange: (Boolean) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onHapticOnlyPubChange: (Boolean) -> Unit,
    onTestAudioHaptics: () -> Unit,
    onWireBounceChange: (Boolean) -> Unit,
    onDartCollisionChange: (Boolean) -> Unit,
    onDefaultDifficultyChange: (DifficultyLevel) -> Unit,
    onReduceAnimationsChange: (Boolean) -> Unit,
    onPreferredDoubleChange: (Int) -> Unit,
    onBotPaceChange: (BotPace) -> Unit,
    onKeepScreenOnScorerChange: (Boolean) -> Unit,
    onKeepScreenOnVirtualChange: (Boolean) -> Unit,
    onEcoDimChange: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onSignInOrSyncCloud: () -> Unit,
    onOpenPlayAchievements: () -> Unit,
    onOpenPlayLeaderboards: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenInfo: () -> Unit,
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
                SlateBackButton(onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = brassLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Capteurs & Contrôles
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.settings_controls).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            stringResource(R.string.settings_sensitivity),
                            style = MaterialTheme.typography.bodyMedium,
                            color = chalkText,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            String.format(Locale.US, "%.2f×", prefs.sensorSensitivity),
                            style = MaterialTheme.typography.bodyMedium,
                            color = brassLight,
                        )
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

            // Audio & Haptique
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.settings_audio_haptics).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    PrefSwitchRow(stringResource(R.string.settings_sound_enabled), prefs.soundEnabled, onSoundEnabledChange, emerald, brassLight, chalkText)
                    if (prefs.soundEnabled && !prefs.hapticOnlyPubMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                stringResource(R.string.settings_sound_volume),
                                style = MaterialTheme.typography.bodyMedium,
                                color = chalkText,
                            )
                            Text(
                                "${(prefs.soundVolume * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = brassLight,
                            )
                        }
                        Slider(
                            value = prefs.soundVolume,
                            onValueChange = onSoundVolumeChange,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = brassLight,
                                activeTrackColor = emerald,
                            ),
                        )
                    }
                    PrefSwitchRow(stringResource(R.string.settings_haptics_enabled), prefs.hapticsEnabled, onHapticsEnabledChange, emerald, brassLight, chalkText)
                    PrefSwitchRow(stringResource(R.string.settings_haptic_only_pub), prefs.hapticOnlyPubMode, onHapticOnlyPubChange, emerald, brassLight, chalkText)
                    BrassActionButton(
                        text = stringResource(R.string.settings_test_audio),
                        onClick = onTestAudioHaptics,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Physique & Difficulté
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.settings_physics).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    PrefSwitchRow(stringResource(R.string.setup_wire_bounce), prefs.wireBounceEnabled, onWireBounceChange, emerald, brassLight, chalkText)
                    PrefSwitchRow(stringResource(R.string.setup_dart_collision), prefs.dartCollisionEnabled, onDartCollisionChange, emerald, brassLight, chalkText)
                    Text(
                        stringResource(R.string.settings_default_diff).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DifficultyLevel.entries.forEach { diff ->
                            PubSelectChip(diff.localizedLabel(), prefs.defaultDifficulty == diff, { onDefaultDifficultyChange(diff) })
                        }
                    }
                }
            }

            // Accessibilité & Confort
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.settings_comfort).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    PrefSwitchRow(stringResource(R.string.settings_reduce_animations), prefs.reduceAnimations, onReduceAnimationsChange, emerald, brassLight, chalkText)
                    Text(
                        stringResource(R.string.settings_preferred_double).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PREFERRED_DOUBLES.forEach { doubleNum ->
                            PubSelectChip(
                                label = "D$doubleNum",
                                selected = prefs.preferredDouble == doubleNum,
                                onClick = { onPreferredDoubleChange(doubleNum) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Bots Pub
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.settings_bots).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    Text(
                        stringResource(R.string.settings_bot_pace),
                        style = MaterialTheme.typography.bodyMedium,
                        color = chalkText,
                    )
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
                    Text(
                        stringResource(R.string.settings_battery).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    PrefSwitchRow(stringResource(R.string.settings_keep_on_scorer), prefs.keepScreenOnScorer, onKeepScreenOnScorerChange, emerald, brassLight, chalkText)
                    PrefSwitchRow(stringResource(R.string.settings_keep_on_virtual), prefs.keepScreenOnVirtual, onKeepScreenOnVirtualChange, emerald, brassLight, chalkText)
                    PrefSwitchRow(stringResource(R.string.settings_eco_dim), prefs.batteryEcoDimming, onEcoDimChange, emerald, brassLight, chalkText)
                }
            }

            // Langue de l'application
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.settings_language).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LANGUAGE_OPTIONS.forEach { (tag, fixedLabel) ->
                            val label = fixedLabel ?: stringResource(R.string.settings_lang_system)
                            PubSelectChip(
                                label = label,
                                selected = currentLanguageTag == tag,
                                onClick = { onLanguageChange(tag) },
                            )
                        }
                    }
                }
            }

            // Google Play Jeux v2 & Sauvegarde Cloud
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.pgs_section_title).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    val statusLabel = when {
                        playGamesState.isAuthenticated && !playGamesState.playerDisplayName.isNullOrBlank() ->
                            stringResource(R.string.pgs_status_connected_as, playGamesState.playerDisplayName)
                        playGamesState.isAuthenticated -> stringResource(R.string.pgs_status_connected)
                        else -> stringResource(R.string.pgs_status_offline)
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = chalkText,
                    )
                    BrassActionButton(
                        text = if (playGamesState.isSyncingCloud) stringResource(R.string.pgs_syncing)
                        else if (playGamesState.isAuthenticated) stringResource(R.string.pgs_sync_cloud)
                        else stringResource(R.string.pgs_sign_in),
                        onClick = onSignInOrSyncCloud,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SlateActionButton(
                            text = stringResource(R.string.pgs_open_achievements),
                            onClick = onOpenPlayAchievements,
                            modifier = Modifier.weight(1f),
                        )
                        SlateActionButton(
                            text = stringResource(R.string.pgs_open_leaderboards),
                            onClick = onOpenPlayLeaderboards,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    cloudSyncFeedback?.let { fb ->
                        val msg = when {
                            fb == "ok" -> stringResource(R.string.pgs_sync_ok)
                            fb == "offline" -> stringResource(R.string.pgs_status_offline)
                            else -> stringResource(R.string.pgs_sync_failed)
                        }
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = brassLight)
                    }
                }
            }

            // Accès rapide Règles & Infos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SlateActionButton(
                    text = stringResource(R.string.settings_open_rules),
                    onClick = onOpenRules,
                    modifier = Modifier.weight(1f),
                )
                SlateActionButton(
                    text = stringResource(R.string.settings_open_info),
                    onClick = onOpenInfo,
                    modifier = Modifier.weight(1f),
                )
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
    // Fusion sémantique TalkBack : une seule rangée activable (zéro nœud Switch NAF)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedThumbColor = brassLight, checkedTrackColor = emerald),
        )
    }
}
