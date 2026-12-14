package fr.antoinehory.greenbeedarts.domain.model

/**
 * Type de session : jeu virtuel (capteurs/tactile) ou mode compteur sur cible réelle.
 * Pure Kotlin : aucun import Android.
 */
enum class PlaySessionType {
    VIRTUAL_DARTS,
    REAL_BOARD_SCORER,
}
