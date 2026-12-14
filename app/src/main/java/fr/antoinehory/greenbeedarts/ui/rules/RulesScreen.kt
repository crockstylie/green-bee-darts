package fr.antoinehory.greenbeedarts.ui.rules

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.rules.CheckoutCalculator
import fr.antoinehory.greenbeedarts.domain.rules.X01OutMode
import fr.antoinehory.greenbeedarts.ui.common.localizedLabel
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.PubSelectChip
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor

private data class RuleCodexEntry(
    val titleRes: Int,
    val summaryRes: Int,
    val tipRes: Int,
)

private val CODEX_ENTRIES = listOf(
    RuleCodexEntry(R.string.mode_x01, R.string.rules_x01_body, R.string.rules_x01_tip),
    RuleCodexEntry(R.string.mode_cricket, R.string.rules_cricket_body, R.string.rules_cricket_tip),
    RuleCodexEntry(R.string.mode_around_clock, R.string.rules_atc_body, R.string.rules_atc_tip),
    RuleCodexEntry(R.string.mode_shanghai, R.string.rules_shanghai_body, R.string.rules_shanghai_tip),
    RuleCodexEntry(R.string.mode_killer, R.string.rules_killer_body, R.string.rules_killer_tip),
    RuleCodexEntry(R.string.mode_halve_it, R.string.rules_halve_it_body, R.string.rules_halve_it_tip),
    RuleCodexEntry(R.string.mode_bobs_27, R.string.rules_bobs_27_body, R.string.rules_bobs_27_tip),
    RuleCodexEntry(R.string.mode_high_score, R.string.rules_highscore_body, R.string.rules_highscore_tip),
    RuleCodexEntry(R.string.mode_custom, R.string.rules_custom_body, R.string.rules_custom_tip),
)

/**
 * Codex interactif des 8 variantes (+ Custom) et calculateur multi-routes de Checkout X01.
 * Si ouvert depuis `[?]` en pleine partie, [initialScore] pré-remplit automatiquement le score restant.
 */
@Composable
fun RulesScreen(
    initialScore: Int? = null,
    defaultPreferredDouble: Int = 16,
    onPreferredDoubleChange: (Int) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()

    var scoreText by remember(initialScore) {
        val seed = initialScore?.takeIf { it in 2..180 } ?: 121
        mutableStateOf(seed.toString())
    }
    var outMode by remember { mutableStateOf(X01OutMode.DOUBLE_OUT) }
    var preferredDouble by remember(defaultPreferredDouble) { mutableIntStateOf(defaultPreferredDouble) }
    var expandedIndex by remember { mutableIntStateOf(0) }

    val parsedScore = scoreText.toIntOrNull() ?: 0
    val routes = remember(parsedScore, outMode, preferredDouble) {
        CheckoutCalculator.suggestRoutes(
            remaining = parsedScore,
            outMode = outMode,
            preferredDouble = preferredDouble,
            dartsLeft = 3,
            maxRoutes = 3,
        )
    }

    PubWoodBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SlateActionButton(text = "←", onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.rules_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = brassLight,
                )
            }

            // Calculateur multi-routes X01
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.rules_checkout_title).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = scoreText,
                            onValueChange = { raw -> scoreText = raw.filter { it.isDigit() }.take(3) },
                            label = { Text(stringResource(R.string.rules_checkout_score_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = brassLight,
                                unfocusedBorderColor = chalkMuted.copy(alpha = 0.5f),
                                focusedTextColor = chalkText,
                                unfocusedTextColor = chalkText,
                                focusedLabelColor = brassLight,
                                unfocusedLabelColor = chalkMuted,
                            ),
                            modifier = Modifier.width(136.dp),
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            listOf(170, 121, 92, 64, 40).forEach { preset ->
                                PubSelectChip(
                                    label = preset.toString(),
                                    selected = parsedScore == preset,
                                    onClick = { scoreText = preset.toString() },
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        X01OutMode.entries.forEach { mode ->
                            PubSelectChip(
                                label = mode.localizedLabel(),
                                selected = outMode == mode,
                                onClick = { outMode = mode },
                            )
                        }
                    }

                    if (outMode != X01OutMode.STRAIGHT_OUT) {
                        Text(
                            text = stringResource(R.string.rules_preferred_double),
                            style = MaterialTheme.typography.labelSmall,
                            color = chalkMuted,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(20, 16, 12, 8).forEach { dbl ->
                                PubSelectChip(
                                    label = "D$dbl",
                                    selected = preferredDouble == dbl,
                                    onClick = {
                                        preferredDouble = dbl
                                        onPreferredDoubleChange(dbl)
                                    },
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = brassLight.copy(alpha = 0.25f))

                    if (routes.isEmpty()) {
                        Text(
                            text = stringResource(R.string.rules_no_checkout),
                            style = MaterialTheme.typography.bodyMedium,
                            color = chalkMuted,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            routes.forEachIndexed { idx, route ->
                                val tag = when {
                                    route.isPreferredDouble -> "★ D$preferredDouble"
                                    route.isStandardPro -> "PRO"
                                    else -> "ALT ${idx + 1}"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (route.isPreferredDouble) emerald else brassLight,
                                    )
                                    Text(
                                        text = CheckoutCalculator.format(route.segments),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = chalkText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Codex interactif des 8 variantes + Custom
            Text(
                text = stringResource(R.string.rules_codex_title).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = brassLight,
            )

            CODEX_ENTRIES.forEachIndexed { idx, entry ->
                val isExpanded = expandedIndex == idx
                ChalkboardFrame(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedIndex = if (isExpanded) -1 else idx },
                    contentPadding = 12.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(entry.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isExpanded) brassLight else chalkText,
                            )
                            Text(
                                text = if (isExpanded) "−" else "+",
                                style = MaterialTheme.typography.titleMedium,
                                color = brassLight,
                            )
                        }
                        AnimatedVisibility(visible = isExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(entry.summaryRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = chalkText.copy(alpha = 0.92f),
                                )
                                Text(
                                    text = "💡 ${stringResource(entry.tipRes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brassLight.copy(alpha = 0.92f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
