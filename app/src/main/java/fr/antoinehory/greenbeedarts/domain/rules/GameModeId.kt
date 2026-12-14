package fr.antoinehory.greenbeedarts.domain.rules

/**
 * Variantes officielles prévues dans Green Bee Darts.
 * Lot 1 implémente X01 et CRICKET ; les 6 autres + CUSTOM arrivent au Lot 2.
 */
enum class GameModeId {
    X01,
    CRICKET,
    AROUND_THE_CLOCK,
    SHANGHAI,
    KILLER,
    HALVE_IT,
    BOBS_27,
    HIGH_SCORE,
    CUSTOM,
}
