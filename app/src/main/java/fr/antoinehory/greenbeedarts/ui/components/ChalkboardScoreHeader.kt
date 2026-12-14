package fr.antoinehory.greenbeedarts.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.rules.CheckoutCalculator
import fr.antoinehory.greenbeedarts.domain.rules.CustomBaseType
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec
import fr.antoinehory.greenbeedarts.domain.rules.handlers.AroundTheClockRuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.Bobs27RuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.HalveItRuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.ShanghaiRuleHandler
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import java.util.Locale

/**
 * Ardoise craie à **hauteurs strictement figées** pour que la cible ne bouge jamais d'un pixel
 * pendant le remplissage de la volée (toutes les 8 variantes + Custom).
 */
@Composable
fun ChalkboardScoreHeader(
    match: MatchState,
    checkoutSuggestion: List<DartSegment>,
    recommendedTargets: List<VariantTargetSpec> = emptyList(),
    modifier: Modifier = Modifier,
) {
    ChalkboardFrame(modifier = modifier.fillMaxWidth(), contentPadding = 10.dp) {
        when (match.rules.mode) {
            GameModeId.X01 -> X01Chalkboard(match = match, checkoutSuggestion = checkoutSuggestion)
            GameModeId.CRICKET -> CricketChalkboard(match = match)
            GameModeId.CUSTOM -> when (match.rules.customBaseType) {
                CustomBaseType.COUNTDOWN -> X01Chalkboard(match = match, checkoutSuggestion = checkoutSuggestion)
                CustomBaseType.CLOSURE -> CricketChalkboard(match = match)
                else -> VariantChalkboard(match = match, recommendedTargets = recommendedTargets)
            }
            else -> VariantChalkboard(match = match, recommendedTargets = recommendedTargets)
        }
    }
}

@Composable
private fun VisitDartPips(
    throws: List<DartThrowRecord>,
    brassLight: Color,
    emerald: Color,
    chalkText: Color,
    chalkMuted: Color,
) {
    val summaryDescription = buildString {
        append("Volée: ")
        for (i in 0 until 3) {
            if (i > 0) append(", ")
            append(throws.getOrNull(i)?.segment?.shortLabel ?: "vide")
        }
    }
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = summaryDescription },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until 3) {
            val thrown = throws.getOrNull(i)
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (thrown != null) emerald else chalkMuted.copy(alpha = 0.14f))
                    .border(
                        width = 1.dp,
                        color = if (thrown != null) brassLight else chalkMuted.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(5.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = thrown?.segment?.shortLabel ?: "·",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (thrown != null) FontWeight.Bold else FontWeight.Normal,
                    color = if (thrown != null) chalkText else chalkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun X01Chalkboard(
    match: MatchState,
    checkoutSuggestion: List<DartSegment>,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val player = match.currentPlayer
    val outLabel = when (match.rules.x01OutMode) {
        fr.antoinehory.greenbeedarts.domain.rules.X01OutMode.STRAIGHT_OUT -> stringResource(R.string.rule_straight_out)
        fr.antoinehory.greenbeedarts.domain.rules.X01OutMode.DOUBLE_OUT -> stringResource(R.string.rule_double_out)
        fr.antoinehory.greenbeedarts.domain.rules.X01OutMode.MASTER_OUT -> stringResource(R.string.rule_master_out)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Ligne 1 figée (24.dp) : mode + 3 témoins de volée
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${match.rules.x01StartScore} $outLabel • ${stringResource(R.string.game_visit, match.currentVisitNumber)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = brassLight,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            VisitDartPips(
                throws = match.currentVisitThrows,
                brassLight = brassLight,
                emerald = emerald,
                chalkText = chalkText,
                chalkMuted = chalkMuted,
            )
        }

        Spacer(Modifier.height(4.dp))

        // Ligne 2 figée (46.dp) : score principal + 3DA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${player.name}:",
                    style = MaterialTheme.typography.titleMedium,
                    color = chalkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = "${player.score}",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 38.sp,
                        lineHeight = 40.sp,
                    ),
                    color = chalkText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${stringResource(R.string.game_3da)}: ${String.format(Locale.US, "%.1f", player.threeDartAverage)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = brassLight,
                    maxLines = 1,
                    softWrap = false,
                )
                if (match.rules.legsToWinSet > 1 || match.rules.setsToWinMatch > 1) {
                    Text(
                        text = "S${player.setsWon}/${match.rules.setsToWinMatch} • L${player.legsWon}/${match.rules.legsToWinSet}",
                        style = MaterialTheme.typography.labelSmall,
                        color = chalkMuted,
                        maxLines = 1,
                    )
                }
            }
        }

        HorizontalDivider(
            color = chalkMuted.copy(alpha = 0.22f),
            modifier = Modifier.padding(vertical = 3.dp),
        )

        // Ligne 3 figée (22.dp) : checkout suggéré OU scores adverses (jamais d'apparition/disparition)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (match.rules.showCheckoutHint && checkoutSuggestion.isNotEmpty()) {
                Text(
                    text = "${stringResource(R.string.game_suggestion)}: ${CheckoutCalculator.format(checkoutSuggestion)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = brassLight,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (match.players.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    match.players.forEachIndexed { idx, p ->
                        if (idx != match.currentPlayerIndex) {
                            Text(
                                text = "${p.name}: ${p.score}",
                                style = MaterialTheme.typography.labelSmall,
                                color = chalkMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "${stringResource(R.string.game_left)}: ${player.score}",
                    style = MaterialTheme.typography.labelSmall,
                    color = chalkMuted.copy(alpha = 0.7f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CricketChalkboard(match: MatchState) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val numbers = match.activeCricketNumbers.ifEmpty { match.rules.cricketNumbers }
    val visiblePlayers = match.players.take(4)
    val marksToClose = match.rules.cricketMarksToClose.coerceIn(1, 5)

    Column(modifier = Modifier.fillMaxWidth()) {
        // Ligne d'en-tête figée (24.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CRICKET • ${match.rules.cricketMode.name.replace('_', ' ')}",
                style = MaterialTheme.typography.labelSmall,
                color = brassLight,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            VisitDartPips(
                throws = match.currentVisitThrows,
                brassLight = brassLight,
                emerald = emerald,
                chalkText = chalkText,
                chalkMuted = chalkMuted,
            )
        }

        Spacer(Modifier.height(5.dp))

        // En-têtes colonnes joueurs (hauteur figée 24.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "#",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = chalkMuted,
                modifier = Modifier.width(38.dp),
                textAlign = TextAlign.Center,
            )
            visiblePlayers.forEach { p ->
                val isCurrent = p.id == match.currentPlayer.id
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(brassLight),
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = "${p.name.take(8)}  ${p.score}",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isCurrent) brassLight else chalkText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        HorizontalDivider(
            color = brassLight.copy(alpha = 0.28f),
            modifier = Modifier.padding(vertical = 3.dp),
        )

        // Lignes cibles (hauteur figée 27.dp chacune + 3 symboles craie/laiton lisibles)
        numbers.forEach { target ->
            val allPlayersClosed = visiblePlayers.all { (it.cricketMarks[target] ?: 0) >= marksToClose }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(27.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (target == 25) "B" else target.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (allPlayersClosed) chalkMuted.copy(alpha = 0.45f) else brassLight,
                    modifier = Modifier.width(38.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                )
                visiblePlayers.forEach { p ->
                    val marks = (p.cricketMarks[target] ?: 0).coerceIn(0, marksToClose)
                    CricketThreeMarksCell(
                        marks = marks,
                        marksToClose = marksToClose,
                        chalkColor = chalkText,
                        brassColor = brassLight,
                        mutedColor = chalkMuted,
                        dimmed = allPlayersClosed,
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp),
                    )
                }
            }
        }
    }
}

/**
 * Cellule Cricket iconique craie/laiton : progression `/` → `X` → `⊗` cerclé or laiton
 * (et fallback multi-barres si [marksToClose] != 3 en règle custom).
 * Hauteur constante garantie (`24.dp`, zéro décalage de cible).
 */
@Composable
private fun CricketThreeMarksCell(
    marks: Int,
    marksToClose: Int,
    chalkColor: Color,
    brassColor: Color,
    mutedColor: Color,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
) {
    val isClosed = marks >= marksToClose
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val alphaMult = if (dimmed) 0.45f else 1f
        val strokePx = 2.8.dp.toPx()

        if (marksToClose == 3) {
            val r = 7.8.dp.toPx()
            val markColor = (if (isClosed) brassColor else chalkColor).copy(alpha = alphaMult)
            if (marks == 0) {
                drawCircle(
                    color = mutedColor.copy(alpha = 0.25f * alphaMult),
                    radius = 2.6.dp.toPx(),
                    center = Offset(cx, cy),
                )
            } else {
                // Première barre `/`
                drawLine(
                    color = markColor,
                    start = Offset(cx - r * 0.65f, cy + r * 0.65f),
                    end = Offset(cx + r * 0.65f, cy - r * 0.65f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                // Deuxième barre `\` → `X`
                if (marks >= 2) {
                    drawLine(
                        color = markColor,
                        start = Offset(cx - r * 0.65f, cy - r * 0.65f),
                        end = Offset(cx + r * 0.65f, cy + r * 0.65f),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                }
                // Troisième marque : cercle laiton autour du X → `⊗`
                if (isClosed) {
                    drawCircle(
                        color = brassColor.copy(alpha = 0.14f * alphaMult),
                        radius = r + 1.8.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = brassColor.copy(alpha = 0.94f * alphaMult),
                        radius = r + 1.8.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.0.dp.toPx()),
                    )
                }
            }
            return@Canvas
        }

        // Mode custom (1, 2, 4 ou 5 marques) : capsule + barres
        val count = marksToClose.coerceIn(1, 5)
        val slotSpacing = 10.dp.toPx()
        val totalSpan = (count - 1) * slotSpacing
        if (isClosed) {
            val padX = 10.dp.toPx()
            val halfH = 9.dp.toPx()
            drawRoundRect(
                color = brassColor.copy(alpha = 0.16f * alphaMult),
                topLeft = Offset(cx - totalSpan / 2f - padX, cy - halfH),
                size = Size(totalSpan + padX * 2f, halfH * 2f),
                cornerRadius = CornerRadius(halfH, halfH),
            )
            drawRoundRect(
                color = brassColor.copy(alpha = 0.90f * alphaMult),
                topLeft = Offset(cx - totalSpan / 2f - padX, cy - halfH),
                size = Size(totalSpan + padX * 2f, halfH * 2f),
                cornerRadius = CornerRadius(halfH, halfH),
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }
        val slashHalfH = 6.0.dp.toPx()
        val slashLeanX = 2.4.dp.toPx()
        val activeColor = (if (isClosed) brassColor else chalkColor).copy(alpha = alphaMult)
        val inactiveColor = mutedColor.copy(alpha = 0.28f * alphaMult)
        for (i in 0 until count) {
            val x = cx - totalSpan / 2f + i * slotSpacing
            if (i < marks) {
                drawLine(
                    color = activeColor,
                    start = Offset(x - slashLeanX, cy + slashHalfH),
                    end = Offset(x + slashLeanX, cy - slashHalfH),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            } else {
                drawCircle(color = inactiveColor, radius = 2.4.dp.toPx(), center = Offset(x, cy))
            }
        }
    }
}

@Composable
private fun VariantChalkboard(
    match: MatchState,
    recommendedTargets: List<VariantTargetSpec>,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()
    val active = match.currentPlayer
    val rules = match.rules

    val targetLabel = recommendedTargets.firstOrNull()?.shortLabel ?: when (rules.mode) {
        GameModeId.KILLER -> active.killerNumber?.let { "#$it" } ?: "—"
        GameModeId.HIGH_SCORE -> "${active.completedVisits + 1}/${rules.highScoreVisits}"
        else -> "FREE"
    }

    val progressText = when (rules.mode) {
        GameModeId.AROUND_THE_CLOCK -> "${active.targetIndex}/${AroundTheClockRuleHandler.buildSequence(rules).size}"
        GameModeId.SHANGHAI -> "R${(active.targetIndex + 1).coerceAtMost(ShanghaiRuleHandler.totalRoundsCount(rules))}/${ShanghaiRuleHandler.totalRoundsCount(rules)}"
        GameModeId.HALVE_IT -> "R${(active.targetIndex + 1).coerceAtMost(HalveItRuleHandler.activeSequence(rules).size)}/${HalveItRuleHandler.activeSequence(rules).size}"
        GameModeId.BOBS_27 -> "R${(active.targetIndex + 1).coerceAtMost(Bobs27RuleHandler.buildSequence(rules).size)}/${Bobs27RuleHandler.buildSequence(rules).size}"
        GameModeId.KILLER -> {
            val lives = "${active.killerLives}/${rules.killerStartingLives}"
            if (active.isKiller) "KILLER • $lives" else "#${active.killerNumber ?: "?"} • $lives"
        }
        GameModeId.HIGH_SCORE -> "V${(active.completedVisits + 1).coerceAtMost(rules.highScoreVisits)}/${rules.highScoreVisits}"
        else -> "V${match.currentVisitNumber}"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(94.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = active.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brassLight,
                    maxLines = 1,
                )
                Text(
                    text = progressText,
                    style = MaterialTheme.typography.labelSmall,
                    color = chalkMuted,
                    maxLines = 1,
                )
            }
            // Badge Cible active
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(emerald.copy(alpha = 0.85f))
                    .border(1.dp, brassLight, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "${stringResource(R.string.game_target_label)} $targetLabel",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = brassLight,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = active.score.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = chalkText,
                fontWeight = FontWeight.Bold,
            )
        }

        // Ligne des 3 fléchettes + scores compacts des autres joueurs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VisitDartPips(
                throws = match.currentVisitThrows,
                brassLight = brassLight,
                emerald = emerald,
                chalkText = chalkText,
                chalkMuted = chalkMuted,
            )
            if (match.players.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    match.players.take(4).forEachIndexed { idx, p ->
                        val isCurrent = idx == match.currentPlayerIndex
                        val marker = when {
                            p.isEliminated -> "✕"
                            p.isKiller -> "☠"
                            else -> ""
                        }
                        Text(
                            text = "${p.name.take(4)}$marker:${p.score}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) brassLight else if (p.isEliminated) chalkMuted.copy(alpha = 0.4f) else chalkMuted,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                Text(
                    text = String.format(Locale.US, "3DA %.1f", active.threeDartAverage),
                    style = MaterialTheme.typography.labelSmall,
                    color = chalkMuted,
                )
            }
        }
    }
}
