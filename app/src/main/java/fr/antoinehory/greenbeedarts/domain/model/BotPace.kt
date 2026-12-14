package fr.antoinehory.greenbeedarts.domain.model

import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel

/**
 * Rythme de jeu des bots IA entre deux fléchettes.
 */
enum class BotPace(val delayPerDartMs: Long, val postVisitPauseMs: Long) {
    FAST(delayPerDartMs = 260L, postVisitPauseMs = 450L),
    NORMAL(delayPerDartMs = 620L, postVisitPauseMs = 900L),
    RELAXED(delayPerDartMs = 1_050L, postVisitPauseMs = 1_350L),
}

/**
 * Personnalité pub associée à chaque niveau de bot IA.
 */
data class PubBotPersona(
    val displayName: String,
    val difficulty: DifficultyLevel,
    val nicknameTag: String,
)

object PubBotCatalog {
    val personas: List<PubBotPersona> = listOf(
        PubBotPersona(displayName = "Paddy", difficulty = DifficultyLevel.EASY, nicknameTag = "Pint Rookie"),
        PubBotPersona(displayName = "Murphy", difficulty = DifficultyLevel.NORMAL, nicknameTag = "Bar Regular"),
        PubBotPersona(displayName = "Seamus", difficulty = DifficultyLevel.HARD, nicknameTag = "League Ace"),
        PubBotPersona(displayName = "MacNamara", difficulty = DifficultyLevel.PUB_LEGEND, nicknameTag = "Pub Legend"),
    )

    fun personaFor(difficulty: DifficultyLevel): PubBotPersona =
        personas.firstOrNull { it.difficulty == difficulty } ?: personas.first()
}
