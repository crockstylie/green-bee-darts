package fr.antoinehory.greenbeedarts.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.rules.AllowedRingFilter
import fr.antoinehory.greenbeedarts.domain.rules.AroundTheClockOrder
import fr.antoinehory.greenbeedarts.domain.rules.CricketMode
import fr.antoinehory.greenbeedarts.domain.rules.CustomBaseType
import fr.antoinehory.greenbeedarts.domain.rules.X01InMode
import fr.antoinehory.greenbeedarts.domain.rules.X01OutMode

@Composable
fun DifficultyLevel.localizedLabel(): String = when (this) {
    DifficultyLevel.EASY -> stringResource(R.string.diff_easy)
    DifficultyLevel.NORMAL -> stringResource(R.string.diff_normal)
    DifficultyLevel.HARD -> stringResource(R.string.diff_hard)
    DifficultyLevel.PUB_LEGEND -> stringResource(R.string.diff_pub_legend)
}

@Composable
fun X01InMode.localizedLabel(): String = when (this) {
    X01InMode.STRAIGHT_IN -> stringResource(R.string.rule_straight_in)
    X01InMode.DOUBLE_IN -> stringResource(R.string.rule_double_in)
    X01InMode.MASTER_IN -> stringResource(R.string.rule_master_in)
}

@Composable
fun X01OutMode.localizedLabel(): String = when (this) {
    X01OutMode.STRAIGHT_OUT -> stringResource(R.string.rule_straight_out)
    X01OutMode.DOUBLE_OUT -> stringResource(R.string.rule_double_out)
    X01OutMode.MASTER_OUT -> stringResource(R.string.rule_master_out)
}

@Composable
fun CricketMode.localizedLabel(): String = when (this) {
    CricketMode.STANDARD -> stringResource(R.string.cricket_standard)
    CricketMode.CUT_THROAT -> stringResource(R.string.cricket_cut_throat)
    CricketMode.NO_SCORE -> stringResource(R.string.cricket_no_score)
}

@Composable
fun AroundTheClockOrder.localizedLabel(): String = when (this) {
    AroundTheClockOrder.ASC_1_20 -> stringResource(R.string.atc_1_20)
    AroundTheClockOrder.DESC_20_1 -> stringResource(R.string.atc_20_1)
    AroundTheClockOrder.ASC_1_20_BULL -> stringResource(R.string.atc_1_20_bull)
    AroundTheClockOrder.ASC_1_20_BULL_DBULL -> stringResource(R.string.atc_1_20_dbull)
}

@Composable
fun AllowedRingFilter.localizedLabel(): String = when (this) {
    AllowedRingFilter.ALL -> stringResource(R.string.ring_all)
    AllowedRingFilter.SINGLES_ONLY -> stringResource(R.string.ring_singles)
    AllowedRingFilter.DOUBLES_ONLY -> stringResource(R.string.ring_doubles)
    AllowedRingFilter.TRIPLES_ONLY -> stringResource(R.string.ring_triples)
}

@Composable
fun CustomBaseType.localizedLabel(): String = when (this) {
    CustomBaseType.COUNTDOWN -> stringResource(R.string.custom_base_countdown)
    CustomBaseType.ACCUMULATION -> stringResource(R.string.custom_base_accumulation)
    CustomBaseType.CLOSURE -> stringResource(R.string.custom_base_closure)
    CustomBaseType.SEQUENCE -> stringResource(R.string.custom_base_sequence)
}
