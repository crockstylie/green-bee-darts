package fr.antoinehory.greenbeedarts.domain.model

import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig

/**
 * Préréglage nommé de règles sauvegardé par l'utilisateur (Kotlin pur).
 */
data class SavedRulesFavorite(
    val id: String,
    val name: String,
    val rules: DartRulesConfig,
    val sessionType: PlaySessionType,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)
