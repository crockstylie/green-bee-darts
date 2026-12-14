package fr.antoinehory.greenbeedarts.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.board.DartboardGeometry
import fr.antoinehory.greenbeedarts.domain.model.HeatmapPoint
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.SavedMatchSummary
import fr.antoinehory.greenbeedarts.domain.model.ScopeStatsSummary
import fr.antoinehory.greenbeedarts.domain.model.StatsScopeFilter
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.PubSelectChip
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.components.SlateBackButton
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun StatsRoute(
    viewModel: StatsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatsScreen(
        state = state,
        onBack = onBack,
        onSelectFilter = viewModel::selectFilter,
        onResetStats = viewModel::resetSelectedStats,
        onClearHistory = viewModel::clearHistory,
        modifier = modifier,
    )
}

@Composable
fun StatsScreen(
    state: StatsUiState,
    onBack: () -> Unit,
    onSelectFilter: (StatsScopeFilter) -> Unit,
    onResetStats: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()
    val chalkBg = ambience.chalkboardBgHex.toComposeColor()
    val crimson = ambience.crimsonAlertHex.toComposeColor()

    var showResetDialog by remember { mutableStateOf(false) }
    var expandedMatchId by remember { mutableStateOf<String?>(null) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = chalkBg,
            title = { Text(stringResource(R.string.stats_reset_confirm_title), color = brassLight) },
            text = { Text(stringResource(R.string.stats_reset_confirm_body), color = chalkText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetStats()
                        showResetDialog = false
                    },
                ) { Text(stringResource(R.string.stats_confirm), color = crimson) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.stats_cancel), color = chalkMuted)
                }
            },
        )
    }

    val activeSummary = when (state.filter) {
        StatsScopeFilter.VIRTUAL -> state.virtualStats
        StatsScopeFilter.SCORER -> state.scorerStats
        StatsScopeFilter.COMPARISON -> state.virtualStats
    }
    val filteredHistory = when (state.filter) {
        StatsScopeFilter.VIRTUAL -> state.finishedMatches.filter { it.sessionType == PlaySessionType.VIRTUAL_DARTS }
        StatsScopeFilter.SCORER -> state.finishedMatches.filter { it.sessionType == PlaySessionType.REAL_BOARD_SCORER }
        StatsScopeFilter.COMPARISON -> state.finishedMatches
    }

    PubWoodBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SlateBackButton(onClick = onBack)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.stats_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = brassLight,
                    )
                }
                TextButton(onClick = { showResetDialog = true }) {
                    Text(stringResource(R.string.stats_reset), color = crimson, style = MaterialTheme.typography.labelSmall)
                }
            }

            // Sélecteur Virtuel / Compteur / Comparaison côte à côte
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PubSelectChip(stringResource(R.string.stats_scope_virtual), state.filter == StatsScopeFilter.VIRTUAL, { onSelectFilter(StatsScopeFilter.VIRTUAL) }, Modifier.weight(1f))
                PubSelectChip(stringResource(R.string.stats_scope_scorer), state.filter == StatsScopeFilter.SCORER, { onSelectFilter(StatsScopeFilter.SCORER) }, Modifier.weight(1f))
                PubSelectChip(stringResource(R.string.stats_scope_compare), state.filter == StatsScopeFilter.COMPARISON, { onSelectFilter(StatsScopeFilter.COMPARISON) }, Modifier.weight(1f))
            }

            if (state.filter == StatsScopeFilter.COMPARISON) {
                ComparisonCard(virtual = state.virtualStats, scorer = state.scorerStats, brassLight = brassLight, chalkText = chalkText, chalkMuted = chalkMuted)
            } else {
                KpiCard(summary = activeSummary, brassLight = brassLight, chalkText = chalkText, chalkMuted = chalkMuted)

                if (activeSummary.matchesPlayed == 0) {
                    ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.stats_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = chalkMuted,
                        )
                    }
                } else {
                    // Évolution 3DA
                    if (activeSummary.averageHistory3da.isNotEmpty()) {
                        ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.stats_evolution).uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight)
                                ThreeDaLineChart(
                                    values = activeSummary.averageHistory3da,
                                    lineColor = brassLight,
                                    gridColor = chalkMuted.copy(alpha = 0.25f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp),
                                )
                            }
                        }
                    }

                    // Heatmap d'impacts sur la cible
                    if (activeSummary.heatmapPoints.isNotEmpty()) {
                        ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = stringResource(R.string.stats_heatmap).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brassLight,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                DartboardHeatmapCanvas(
                                    points = activeSummary.heatmapPoints,
                                    wireColor = chalkMuted.copy(alpha = 0.32f),
                                    hotColor = crimson,
                                    warmColor = brassLight,
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .aspectRatio(1f),
                                )
                            }
                        }
                    }

                    // Répartition des segments
                    val topSegments = activeSummary.segmentCounts.entries
                        .sortedByDescending { it.value }
                        .take(6)
                    if (topSegments.isNotEmpty()) {
                        ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.stats_segments).uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight)
                                SegmentBarChart(
                                    entries = topSegments,
                                    barColor = emerald,
                                    accentColor = brassLight,
                                    textColor = chalkText,
                                )
                            }
                        }
                    }
                }
            }

            // Historique dépliable des parties
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.stats_history).uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight)
                if (filteredHistory.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Text(stringResource(R.string.stats_clear_history), color = chalkMuted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (filteredHistory.isEmpty()) {
                ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.stats_empty), style = MaterialTheme.typography.bodyMedium, color = chalkMuted)
                }
            } else {
                filteredHistory.forEach { match ->
                    MatchHistoryRow(
                        match = match,
                        expanded = expandedMatchId == match.matchId,
                        onToggle = { expandedMatchId = if (expandedMatchId == match.matchId) null else match.matchId },
                        brassLight = brassLight,
                        chalkText = chalkText,
                        chalkMuted = chalkMuted,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun KpiCard(
    summary: ScopeStatsSummary,
    brassLight: Color,
    chalkText: Color,
    chalkMuted: Color,
) {
    ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                KpiItem(stringResource(R.string.stats_matches), "${summary.matchesPlayed}", brassLight, chalkMuted)
                KpiItem(stringResource(R.string.stats_win_rate), "${summary.winRatePercent}%", chalkText, chalkMuted)
                KpiItem("3DA", String.format(Locale.US, "%.1f", summary.average3da), brassLight, chalkMuted)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                KpiItem(stringResource(R.string.stats_first9), String.format(Locale.US, "%.1f", summary.averageFirst9), chalkText, chalkMuted)
                KpiItem(stringResource(R.string.stats_best_checkout), "${summary.bestCheckout}", brassLight, chalkMuted)
                KpiItem("180 / 140+ / 100+", "${summary.count180s}/${summary.count140Plus}/${summary.count100Plus}", chalkText, chalkMuted)
            }
        }
    }
}

@Composable
private fun ComparisonCard(
    virtual: ScopeStatsSummary,
    scorer: ScopeStatsSummary,
    brassLight: Color,
    chalkText: Color,
    chalkMuted: Color,
) {
    ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("METRIC", style = MaterialTheme.typography.labelSmall, color = chalkMuted, modifier = Modifier.weight(1.2f))
                Text(stringResource(R.string.stats_scope_virtual).uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.stats_scope_scorer).uppercase(), style = MaterialTheme.typography.labelSmall, color = chalkText, modifier = Modifier.weight(1f))
            }
            CompareRow(stringResource(R.string.stats_matches), "${virtual.matchesPlayed}", "${scorer.matchesPlayed}", chalkText, chalkMuted)
            CompareRow(stringResource(R.string.stats_win_rate), "${virtual.winRatePercent}%", "${scorer.winRatePercent}%", chalkText, chalkMuted)
            CompareRow("3DA", String.format(Locale.US, "%.1f", virtual.average3da), String.format(Locale.US, "%.1f", scorer.average3da), chalkText, chalkMuted)
            CompareRow(stringResource(R.string.stats_first9), String.format(Locale.US, "%.1f", virtual.averageFirst9), String.format(Locale.US, "%.1f", scorer.averageFirst9), chalkText, chalkMuted)
            CompareRow(stringResource(R.string.stats_best_checkout), "${virtual.bestCheckout}", "${scorer.bestCheckout}", chalkText, chalkMuted)
            CompareRow("180s", "${virtual.count180s}", "${scorer.count180s}", chalkText, chalkMuted)
        }
    }
}

@Composable
private fun CompareRow(label: String, left: String, right: String, textColor: Color, mutedColor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = mutedColor, modifier = Modifier.weight(1.2f))
        Text(left, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = textColor, modifier = Modifier.weight(1f))
        Text(right, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = textColor, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun KpiItem(label: String, value: String, valueColor: Color, labelColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = valueColor, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = labelColor)
    }
}

@Composable
private fun ThreeDaLineChart(
    values: List<Float>,
    lineColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val maxVal = (values.maxOrNull() ?: 60f).coerceAtLeast(30f)
        val pad = 12f
        val chartW = size.width - pad * 2
        val chartH = size.height - pad * 2

        for (step in 0..2) {
            val y = pad + (chartH / 2f) * step
            drawLine(gridColor, Offset(pad, y), Offset(size.width - pad, y), strokeWidth = 1.5f)
        }

        if (values.size == 1) {
            val y = pad + chartH * (1f - values.first() / maxVal)
            drawCircle(lineColor, radius = 6f, center = Offset(size.width / 2f, y))
            return@Canvas
        }

        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = pad + (idx.toFloat() / (values.size - 1)) * chartW
            val y = pad + chartH * (1f - (v / maxVal).coerceIn(0f, 1f))
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(lineColor, radius = 4f, center = Offset(x, y))
        }
        drawPath(path, color = lineColor, style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun DartboardHeatmapCanvas(
    points: List<HeatmapPoint>,
    wireColor: Color,
    hotColor: Color,
    warmColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val boardR = (min(size.width, size.height) / 2f) * 0.94f

        // Silhouette sobre de la cible officielle
        drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = boardR, center = center)
        DartboardGeometry.CIRCULAR_WIRE_RADII.forEach { r ->
            drawCircle(color = wireColor, radius = boardR * r, center = center, style = Stroke(width = 1.5f))
        }
        for (i in DartboardGeometry.SECTOR_ORDER.indices) {
            val rad = -PI / 2.0 - DartboardGeometry.SECTOR_ANGLE_RAD / 2.0 + i * DartboardGeometry.SECTOR_ANGLE_RAD
            val end = Offset(center.x + (cos(rad) * boardR).toFloat(), center.y + (sin(rad) * boardR).toFloat())
            drawLine(color = wireColor, start = center, end = end, strokeWidth = 1.1f)
        }

        // Points thermiques
        val spotRadius = boardR * 0.14f
        for (pt in points) {
            val px = center.x + pt.x * boardR
            val py = center.y + pt.y * boardR
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(hotColor.copy(alpha = 0.28f), warmColor.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(px, py),
                    radius = spotRadius,
                ),
                radius = spotRadius,
                center = Offset(px, py),
            )
        }
    }
}

@Composable
private fun SegmentBarChart(
    entries: List<Map.Entry<String, Int>>,
    barColor: Color,
    accentColor: Color,
    textColor: Color,
) {
    val maxCount = entries.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        entries.forEach { (label, count) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = accentColor, modifier = Modifier.width(42.dp))
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp),
                ) {
                    val ratio = count.toFloat() / maxCount.toFloat()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.08f),
                        size = size,
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    drawRoundRect(
                        color = barColor,
                        size = Size(size.width * ratio, size.height),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
                Text(count.toString(), style = MaterialTheme.typography.labelSmall, color = textColor, modifier = Modifier.width(32.dp))
            }
        }
    }
}

@Composable
private fun MatchHistoryRow(
    match: SavedMatchSummary,
    expanded: Boolean,
    onToggle: () -> Unit,
    brassLight: Color,
    chalkText: Color,
    chalkMuted: Color,
) {
    ChalkboardFrame(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        contentPadding = 12.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(match.title, style = MaterialTheme.typography.titleSmall, color = brassLight, fontWeight = FontWeight.Bold)
                Text(
                    text = if (match.sessionType == PlaySessionType.VIRTUAL_DARTS) "VIRTUAL" else "SCORER",
                    style = MaterialTheme.typography.labelSmall,
                    color = chalkMuted,
                )
            }
            Text(match.scoresPreview, style = MaterialTheme.typography.bodySmall, color = chalkText)
            match.winnerName?.let {
                Text("🏆 $it", style = MaterialTheme.typography.labelSmall, color = brassLight)
            }
            if (expanded && match.visits.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                match.visits.takeLast(12).forEach { v ->
                    val darts = v.throws.joinToString(" • ") { it.segment.shortLabel }
                    Text(
                        text = "V${v.visitNumber} ${v.playerName}: $darts (${if (v.wasBust) "BUST" else v.netScore})",
                        style = MaterialTheme.typography.labelSmall,
                        color = chalkMuted,
                    )
                }
            }
        }
    }
}
