package fr.antoinehory.greenbeedarts.domain.ai

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.physics.ThrowInput

/**
 * Contrat pur Kotlin d'une IA de fléchettes.
 * Sélectionne une cible stratégique selon l'état de la partie et génère un lancer réaliste.
 */
interface DartBotPolicy {
    fun chooseTargetSegment(state: MatchState, difficulty: DifficultyLevel): DartSegment

    fun buildThrowInput(
        state: MatchState,
        difficulty: DifficultyLevel,
        seed: Long,
    ): ThrowInput
}
