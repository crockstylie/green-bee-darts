package fr.antoinehory.greenbeedarts.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.physics.DartBallisticsEngine
import fr.antoinehory.greenbeedarts.domain.physics.PlantedDart
import fr.antoinehory.greenbeedarts.domain.physics.ThrowInput
import fr.antoinehory.greenbeedarts.domain.rules.CheckoutCalculator
import fr.antoinehory.greenbeedarts.domain.rules.DartRuleEngine
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.ui.components.FlyingDartState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Paramètres de lancement d'une partie transmis de Home/Setup vers GameScreen.
 */
data class MatchLaunchConfig(
    val sessionType: PlaySessionType = PlaySessionType.VIRTUAL_DARTS,
    val rules: DartRulesConfig = DartRulesConfig.quick501(),
    val playerNames: List<String> = listOf("Player 1"),
    val leftHanded: Boolean = false,
    val touchOnlyAim: Boolean = false,
)

/**
 * État immuable complet consommé par [GameScreen].
 */
data class GameUiState(
    val match: MatchState? = null,
    val checkoutSuggestion: List<DartSegment> = emptyList(),
    val plantedDarts: List<PlantedDart> = emptyList(),
    val flyingDart: FlyingDartState? = null,
    val isAnimatingThrow: Boolean = false,
    val canUndo: Boolean = false,
    val leftHanded: Boolean = false,
    val touchOnlyAim: Boolean = false,
    val touchAimX: Float = 0f,
    val touchAimY: Float = -0.58f,
    val sensorAvailable: Boolean = true,
    val lastScoredBanner: String? = null,
)

class GameViewModel : ViewModel() {

    private val ruleEngine = DartRuleEngine()
    private val ballisticsEngine = DartBallisticsEngine()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var lastConfig: MatchLaunchConfig? = null

    fun startMatch(config: MatchLaunchConfig, sensorAvailable: Boolean) {
        lastConfig = config
        val players = config.playerNames
            .map { it.trim().ifEmpty { "Player" } }
            .ifEmpty { listOf("Player 1") }
            .mapIndexed { idx, name -> PlayerState(id = "p_${idx + 1}", name = name) }

        val match = ruleEngine.createMatch(
            matchId = UUID.randomUUID().toString(),
            sessionType = config.sessionType,
            rules = config.rules,
            players = players,
            randomSeed = System.currentTimeMillis(),
        )
        _uiState.value = GameUiState(
            match = match,
            checkoutSuggestion = computeCheckout(match),
            plantedDarts = emptyList(),
            flyingDart = null,
            isAnimatingThrow = false,
            canUndo = false,
            leftHanded = config.leftHanded,
            touchOnlyAim = config.touchOnlyAim || !sensorAvailable,
            touchAimX = 0f,
            touchAimY = -0.60f,
            sensorAvailable = sensorAvailable,
            lastScoredBanner = null,
        )
    }

    fun rematch() {
        val cfg = lastConfig ?: return
        startMatch(cfg, _uiState.value.sensorAvailable)
    }

    fun setTouchAim(x: Float, y: Float) {
        _uiState.update { it.copy(touchAimX = x, touchAimY = y) }
    }

    fun toggleTouchAimMode() {
        _uiState.update { state ->
            if (!state.sensorAvailable) state
            else state.copy(touchOnlyAim = !state.touchOnlyAim)
        }
    }

    /**
     * Déclenche un lancer virtuel balistique 2.5D à partir de la visée stabilisée (capteur ou tactile).
     */
    fun performVirtualThrow(
        aimX: Float,
        aimY: Float,
        power01: Float,
        holdDurationMs: Long,
    ) {
        val current = _uiState.value
        val match = current.match ?: return
        if (current.isAnimatingThrow || match.status != MatchStatus.IN_PROGRESS || match.currentVisitThrows.size >= 3) {
            return
        }

        val result = ballisticsEngine.simulateThrow(
            input = ThrowInput(
                aimX = aimX,
                aimY = aimY,
                power01 = power01,
                holdDurationMs = holdDurationMs,
                seed = System.nanoTime(),
            ),
            difficulty = match.rules.difficulty,
            physicsConfig = match.rules.physicsConfig,
            existingDarts = current.plantedDarts,
        )

        _uiState.update { it.copy(isAnimatingThrow = true, lastScoredBanner = null) }

        viewModelScope.launch {
            // Animation de vol 2.5D événementielle (≈ 190 ms, 0 boucle au repos)
            for (fp in result.flightCurve) {
                _uiState.update {
                    it.copy(
                        flyingDart = FlyingDartState(
                            point = fp,
                            angleOffsetRad = result.dartAngleOffsetRad,
                        ),
                    )
                }
                delay(16L)
            }

            // Si bounce-out, brève chute hors cible
            if (result.isBounceOut && result.flightCurve.isNotEmpty()) {
                val impactPoint = result.flightCurve.last()
                for (step in 1..10) {
                    _uiState.update {
                        it.copy(
                            flyingDart = FlyingDartState(
                                point = impactPoint,
                                angleOffsetRad = result.dartAngleOffsetRad,
                                isBouncingOut = true,
                                bounceDropProgress = step / 10f,
                            ),
                        )
                    }
                    delay(18L)
                }
            }

            val latestMatch = _uiState.value.match ?: return@launch
            val updatedMatch = ruleEngine.applyThrow(
                state = latestMatch,
                segment = result.segment,
                wasBounceOut = result.isBounceOut,
                wasRobinHood = result.isRobinHood,
                impactX = result.finalX,
                impactY = result.finalY,
                angleOffsetRad = result.dartAngleOffsetRad,
            )

            val banner = when {
                result.isRobinHood -> "ROBIN HOOD!"
                result.isBounceOut -> "WIRE BOUNCE!"
                else -> "${result.segment.label} • ${result.segment.points}"
            }

            _uiState.update {
                it.copy(
                    match = updatedMatch,
                    checkoutSuggestion = computeCheckout(updatedMatch),
                    plantedDarts = derivePlantedDarts(updatedMatch),
                    flyingDart = null,
                    isAnimatingThrow = false,
                    canUndo = ruleEngine.canUndo,
                    lastScoredBanner = banner,
                )
            }
        }
    }

    /**
     * Enregistre une fléchette saisie sur la cible réelle (Mode Compteur, tap ou loupe ×2.5).
     */
    fun recordScorerHit(segment: DartSegment, impactX: Float?, impactY: Float?) {
        val current = _uiState.value
        val match = current.match ?: return
        if (match.status != MatchStatus.IN_PROGRESS || match.currentVisitThrows.size >= 3) return

        val updated = ruleEngine.applyThrow(
            state = match,
            segment = segment,
            wasBounceOut = false,
            wasRobinHood = false,
            impactX = impactX,
            impactY = impactY,
        )
        _uiState.update {
            it.copy(
                match = updated,
                checkoutSuggestion = computeCheckout(updated),
                plantedDarts = derivePlantedDarts(updated),
                canUndo = ruleEngine.canUndo,
                lastScoredBanner = "${segment.label} • ${segment.points}",
            )
        }
    }

    fun advanceVisit() {
        val match = _uiState.value.match ?: return
        val updated = ruleEngine.advanceVisit(match)
        _uiState.update {
            it.copy(
                match = updated,
                checkoutSuggestion = computeCheckout(updated),
                plantedDarts = derivePlantedDarts(updated),
                canUndo = ruleEngine.canUndo,
                lastScoredBanner = null,
            )
        }
    }

    fun startNextLeg() {
        val match = _uiState.value.match ?: return
        val updated = ruleEngine.startNextLeg(match)
        _uiState.update {
            it.copy(
                match = updated,
                checkoutSuggestion = computeCheckout(updated),
                plantedDarts = emptyList(),
                canUndo = ruleEngine.canUndo,
                lastScoredBanner = null,
            )
        }
    }

    fun undo() {
        val match = _uiState.value.match ?: return
        if (!ruleEngine.canUndo) return
        val restored = ruleEngine.undo(match)
        _uiState.update {
            it.copy(
                match = restored,
                checkoutSuggestion = computeCheckout(restored),
                plantedDarts = derivePlantedDarts(restored),
                flyingDart = null,
                isAnimatingThrow = false,
                canUndo = ruleEngine.canUndo,
                lastScoredBanner = null,
            )
        }
    }

    private fun derivePlantedDarts(match: MatchState): List<PlantedDart> =
        match.currentVisitThrows.mapNotNull { record ->
            val x = record.impactX ?: return@mapNotNull null
            val y = record.impactY ?: return@mapNotNull null
            PlantedDart(
                x = x,
                y = y,
                segment = record.segment,
                isRobinHood = record.wasRobinHood,
                isBouncedOut = record.wasBounceOut,
                angleOffsetRad = record.angleOffsetRad,
            )
        }

    private fun computeCheckout(match: MatchState): List<DartSegment> {
        if (match.rules.mode != GameModeId.X01 || match.status != MatchStatus.IN_PROGRESS) {
            return emptyList()
        }
        return CheckoutCalculator.suggest(
            remaining = match.currentPlayer.score,
            outMode = match.rules.x01OutMode,
            dartsLeft = match.dartsLeftInVisit,
        )
    }
}
