package fr.antoinehory.greenbeedarts.ui.game

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.antoinehory.greenbeedarts.GreenBeeApplication
import fr.antoinehory.greenbeedarts.data.audio.PubSoundEvent
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementEvaluator
import fr.antoinehory.greenbeedarts.domain.ai.PubBotPolicy
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.model.BotPace
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.physics.DartBallisticsEngine
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.physics.PlantedDart
import fr.antoinehory.greenbeedarts.domain.physics.ThrowInput
import fr.antoinehory.greenbeedarts.domain.rules.CheckoutCalculator
import fr.antoinehory.greenbeedarts.domain.rules.CustomBaseType
import fr.antoinehory.greenbeedarts.domain.rules.DartRuleEngine
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec
import fr.antoinehory.greenbeedarts.ui.components.FlyingDartState
import fr.antoinehory.greenbeedarts.ui.components.PubMomentEvent
import fr.antoinehory.greenbeedarts.ui.components.PubMomentKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.UUID

/**
 * Définition d'un joueur (Humain ou Bot IA) au lancement d'une partie.
 */
data class PlayerSlotConfig(
    val name: String,
    val type: PlayerType = PlayerType.HUMAN,
    val botDifficulty: DifficultyLevel? = null,
)

/**
 * Paramètres de lancement d'une partie transmis de Home/Setup vers GameScreen.
 */
data class MatchLaunchConfig(
    val sessionType: PlaySessionType = PlaySessionType.VIRTUAL_DARTS,
    val rules: DartRulesConfig = DartRulesConfig.quick501(),
    val playerNames: List<String> = listOf("Crock"),
    val playerSlots: List<PlayerSlotConfig> = emptyList(),
    val leftHanded: Boolean = false,
    val touchOnlyAim: Boolean = false,
    val resumeMatchId: String? = null,
)

/**
 * État immuable complet consommé par [GameScreen].
 */
data class GameUiState(
    val match: MatchState? = null,
    val checkoutSuggestion: List<DartSegment> = emptyList(),
    val recommendedTargets: List<VariantTargetSpec> = emptyList(),
    val plantedDarts: List<PlantedDart> = emptyList(),
    val flyingDart: FlyingDartState? = null,
    val isAnimatingThrow: Boolean = false,
    val isBotThrowing: Boolean = false,
    val canUndo: Boolean = false,
    val leftHanded: Boolean = false,
    val touchOnlyAim: Boolean = false,
    val touchAimX: Float = 0f,
    val touchAimY: Float = -0.58f,
    val sensorAvailable: Boolean = true,
    val sensorSensitivity: Float = 1.15f,
    val showTargetHalo: Boolean = true,
    val keepScreenOnScorer: Boolean = true,
    val keepScreenOnVirtual: Boolean = false,
    val batteryEcoDimming: Boolean = true,
    val botPace: BotPace = BotPace.NORMAL,
    val reduceAnimations: Boolean = false,
    val preferredDouble: Int = 16,
    val pubMoment: PubMomentEvent? = null,
    val lastScoredBanner: String? = null,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GreenBeeApplication
    private val gameRepository = app.gameRepository
    private val preferencesRepository = app.preferencesRepository
    private val soundEngine = app.soundEngine
    private val haptics = app.haptics

    private val ruleEngine = DartRuleEngine()
    private val ballisticsEngine = DartBallisticsEngine()
    private val botPolicy = PubBotPolicy(ruleEngine)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var lastConfig: MatchLaunchConfig? = null
    private var activeThrowJob: Job? = null
    private var botTurnJob: Job? = null
    private var recordedStatsMatchId: String? = null
    private var momentCounter: Long = 0L
    private var usedSensorInMatch: Boolean = false
    private var hostActivityRef: WeakReference<Activity>? = null

    fun attachHostActivity(activity: Activity?) {
        hostActivityRef = activity?.let { WeakReference(it) }
    }

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                soundEngine.enabled = prefs.soundEnabled
                soundEngine.volume = prefs.soundVolume
                soundEngine.hapticOnlyPubMode = prefs.hapticOnlyPubMode
                haptics.enabled = prefs.hapticsEnabled
                _uiState.update { state ->
                    state.copy(
                        sensorSensitivity = prefs.sensorSensitivity,
                        showTargetHalo = prefs.showTargetHalo,
                        keepScreenOnScorer = prefs.keepScreenOnScorer,
                        keepScreenOnVirtual = prefs.keepScreenOnVirtual,
                        batteryEcoDimming = prefs.batteryEcoDimming,
                        botPace = prefs.botPace,
                        reduceAnimations = prefs.reduceAnimations,
                        preferredDouble = prefs.preferredDouble,
                    )
                }
            }
        }
    }

    fun startMatch(config: MatchLaunchConfig, sensorAvailable: Boolean) {
        cancelRunningJobs()
        lastConfig = config
        usedSensorInMatch = false

        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()

            val resumed = config.resumeMatchId?.let { id -> gameRepository.loadMatchState(id) }
            val match = if (resumed != null) {
                ruleEngine.clearHistory()
                resumed
            } else {
                val slots = if (config.playerSlots.isNotEmpty()) {
                    config.playerSlots
                } else {
                    config.playerNames
                        .map { it.trim().ifEmpty { "Player" } }
                        .ifEmpty { listOf("Crock") }
                        .map { PlayerSlotConfig(name = it, type = PlayerType.HUMAN) }
                }
                val players = slots.mapIndexed { idx, slot ->
                    PlayerState(
                        id = "p_${idx + 1}",
                        name = slot.name.trim().ifEmpty { "Player ${idx + 1}" },
                        type = slot.type,
                        botDifficulty = slot.botDifficulty ?: config.rules.difficulty.takeIf { slot.type == PlayerType.BOT },
                    )
                }
                ruleEngine.createMatch(
                    matchId = UUID.randomUUID().toString(),
                    sessionType = config.sessionType,
                    rules = config.rules,
                    players = players,
                    randomSeed = System.currentTimeMillis(),
                )
            }

            recordedStatsMatchId = if (match.status == MatchStatus.MATCH_FINISHED) match.matchId else null

            _uiState.update {
                it.copy(
                    match = match,
                    checkoutSuggestion = computeCheckout(match),
                    recommendedTargets = computeRecommendedTargets(match),
                    plantedDarts = derivePlantedDarts(match),
                    flyingDart = null,
                    isAnimatingThrow = false,
                    isBotThrowing = false,
                    canUndo = ruleEngine.canUndo,
                    leftHanded = config.leftHanded || prefs.leftHanded,
                    touchOnlyAim = config.touchOnlyAim || prefs.touchOnlyAim || !sensorAvailable,
                    touchAimX = 0f,
                    touchAimY = -0.60f,
                    sensorAvailable = sensorAvailable,
                    sensorSensitivity = prefs.sensorSensitivity,
                    showTargetHalo = prefs.showTargetHalo,
                    keepScreenOnScorer = prefs.keepScreenOnScorer,
                    keepScreenOnVirtual = prefs.keepScreenOnVirtual,
                    batteryEcoDimming = prefs.batteryEcoDimming,
                    botPace = prefs.botPace,
                    lastScoredBanner = null,
                )
            }

            persistState(match)
            maybeScheduleBotTurn(match)
        }
    }

    fun rematch() {
        val cfg = lastConfig?.copy(resumeMatchId = null) ?: return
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
        if (current.isAnimatingThrow ||
            current.isBotThrowing ||
            match.currentPlayer.type == PlayerType.BOT ||
            match.status != MatchStatus.IN_PROGRESS ||
            match.currentVisitThrows.size >= 3
        ) {
            return
        }

        if (!_uiState.value.touchOnlyAim && _uiState.value.sensorAvailable) {
            usedSensorInMatch = true
        }
        launchBallisticThrow(
            input = ThrowInput(
                aimX = aimX,
                aimY = aimY,
                power01 = power01,
                holdDurationMs = holdDurationMs,
                seed = System.nanoTime(),
            ),
            fromBot = false,
        )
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
        emitFeedbackAndMoment(segment, wasBounceOut = false, wasRobinHood = false, feedback = updated.lastFeedback)
        applyUpdatedMatchState(updated, banner = "${segment.label} • ${segment.points}")
    }

    fun advanceVisit() {
        val match = _uiState.value.match ?: return
        if (_uiState.value.isAnimatingThrow || _uiState.value.isBotThrowing) return
        val updated = ruleEngine.advanceVisit(match)
        applyUpdatedMatchState(updated, banner = null)
        maybeScheduleBotTurn(updated)
    }

    fun startNextLeg() {
        val match = _uiState.value.match ?: return
        cancelRunningJobs()
        val updated = ruleEngine.startNextLeg(match)
        applyUpdatedMatchState(updated, banner = null)
        maybeScheduleBotTurn(updated)
    }

    fun undo() {
        val match = _uiState.value.match ?: return
        cancelRunningJobs()
        if (!ruleEngine.canUndo) return
        val restored = ruleEngine.undo(match)
        _uiState.update {
            it.copy(
                match = restored,
                checkoutSuggestion = computeCheckout(restored),
                recommendedTargets = computeRecommendedTargets(restored),
                plantedDarts = derivePlantedDarts(restored),
                flyingDart = null,
                isAnimatingThrow = false,
                isBotThrowing = false,
                canUndo = ruleEngine.canUndo,
                lastScoredBanner = null,
            )
        }
        persistState(restored)
    }

    override fun onCleared() {
        cancelRunningJobs()
        super.onCleared()
    }

    private fun launchBallisticThrow(input: ThrowInput, fromBot: Boolean) {
        val current = _uiState.value
        val match = current.match ?: return

        val result = ballisticsEngine.simulateThrow(
            input = input,
            difficulty = match.rules.difficulty,
            physicsConfig = match.rules.physicsConfig,
            existingDarts = current.plantedDarts,
        )

        if (!fromBot) {
            soundEngine.play(PubSoundEvent.BEENNESS_POUR, volumeScale = 0.65f)
            haptics.trigger(PubSoundEvent.BEENNESS_POUR)
        }

        _uiState.update {
            it.copy(
                isAnimatingThrow = true,
                isBotThrowing = fromBot,
                lastScoredBanner = null,
            )
        }

        activeThrowJob = viewModelScope.launch {
            val animDelayMs = if (_uiState.value.reduceAnimations) 0L else 16L
            if (animDelayMs > 0L) {
                for (fp in result.flightCurve) {
                    _uiState.update {
                        it.copy(
                            flyingDart = FlyingDartState(
                                point = fp,
                                angleOffsetRad = result.dartAngleOffsetRad,
                            ),
                        )
                    }
                    delay(animDelayMs)
                }
            }

            if (result.isBounceOut && result.flightCurve.isNotEmpty() && !_uiState.value.reduceAnimations) {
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

            emitFeedbackAndMoment(
                segment = result.segment,
                wasBounceOut = result.isBounceOut,
                wasRobinHood = result.isRobinHood,
                feedback = updatedMatch.lastFeedback,
            )

            // Évaluation pure des succès/événements sur lancer humain virtuel (anti-triche strict)
            if (!fromBot) {
                val throwRecord = updatedMatch.currentVisitThrows.lastOrNull()
                    ?: updatedMatch.history.lastOrNull()?.throws?.lastOrNull()
                if (throwRecord != null) {
                    val eval = AchievementEvaluator.evaluateThrow(latestMatch, updatedMatch, throwRecord)
                    if (!eval.isEmpty) {
                        val unlocked = gameRepository.applyAchievementEvaluation(
                            result = eval,
                            sessionType = updatedMatch.sessionType,
                            activity = hostActivityRef?.get(),
                        )
                        app.emitAchievementToasts(unlocked)
                    }
                }
            }

            val banner = when {
                result.isRobinHood -> "ROBIN HOOD!"
                result.isBounceOut -> "WIRE BOUNCE!"
                else -> "${result.segment.label} • ${result.segment.points}"
            }

            _uiState.update {
                it.copy(
                    match = updatedMatch,
                    checkoutSuggestion = computeCheckout(updatedMatch),
                    recommendedTargets = computeRecommendedTargets(updatedMatch),
                    plantedDarts = derivePlantedDarts(updatedMatch),
                    flyingDart = null,
                    isAnimatingThrow = false,
                    canUndo = ruleEngine.canUndo,
                    lastScoredBanner = banner,
                )
            }
            persistState(updatedMatch)
        }
    }

    private fun maybeScheduleBotTurn(initialState: MatchState) {
        if (initialState.sessionType != PlaySessionType.VIRTUAL_DARTS) return
        if (initialState.status != MatchStatus.IN_PROGRESS) return
        if (initialState.currentPlayer.type != PlayerType.BOT) return

        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            _uiState.update { it.copy(isBotThrowing = true) }
            while (true) {
                val current = _uiState.value.match ?: break
                if (current.status != MatchStatus.IN_PROGRESS || current.currentPlayer.type != PlayerType.BOT) {
                    break
                }
                val pace = _uiState.value.botPace
                if (current.dartsLeftInVisit == 0 || current.lastFeedback is RuleFeedbackEvent.Bust) {
                    delay(pace.postVisitPauseMs)
                    val next = ruleEngine.advanceVisit(current)
                    applyUpdatedMatchState(next, banner = null)
                    continue
                }
                delay(pace.delayPerDartMs)
                val botDifficulty = current.currentPlayer.botDifficulty ?: current.rules.difficulty
                val input = botPolicy.buildThrowInput(
                    state = current,
                    difficulty = botDifficulty,
                    seed = System.nanoTime(),
                )
                launchBallisticThrow(input = input, fromBot = true)
                activeThrowJob?.join()
            }
            _uiState.update { it.copy(isBotThrowing = false) }
        }
    }

    private fun applyUpdatedMatchState(updated: MatchState, banner: String?) {
        _uiState.update {
            it.copy(
                match = updated,
                checkoutSuggestion = computeCheckout(updated),
                recommendedTargets = computeRecommendedTargets(updated),
                plantedDarts = derivePlantedDarts(updated),
                canUndo = ruleEngine.canUndo,
                lastScoredBanner = banner,
            )
        }
        persistState(updated)
    }

    private fun persistState(state: MatchState) {
        val isFirstFinish = state.status == MatchStatus.MATCH_FINISHED && recordedStatsMatchId != state.matchId
        if (isFirstFinish) {
            recordedStatsMatchId = state.matchId
        }
        viewModelScope.launch {
            gameRepository.saveMatchProgress(
                state = state,
                recordFinishedStats = isFirstFinish,
            )
            if (isFirstFinish) {
                val wonModes = gameRepository.getAllWonModes()
                val (total180s, pubLegendWins, _) = gameRepository.getVirtualStatsRecords()
                val eval = AchievementEvaluator.evaluateMatchFinished(
                    state = state,
                    usedSensorAim = usedSensorInMatch,
                    previouslyWonModes = wonModes,
                    total180sAfterMatch = total180s,
                    pubLegendWinsAfterMatch = pubLegendWins,
                )
                val unlocked = gameRepository.applyAchievementEvaluation(
                    result = eval,
                    sessionType = state.sessionType,
                    activity = hostActivityRef?.get(),
                )
                app.emitAchievementToasts(unlocked)
            }
        }
    }

    private fun cancelRunningJobs() {
        botTurnJob?.cancel()
        botTurnJob = null
        activeThrowJob?.cancel()
        activeThrowJob = null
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
        val isX01Like = match.rules.mode == GameModeId.X01 ||
            (match.rules.mode == GameModeId.CUSTOM && match.rules.customBaseType == CustomBaseType.COUNTDOWN)
        if (!isX01Like || match.status != MatchStatus.IN_PROGRESS) {
            return emptyList()
        }
        return CheckoutCalculator.suggest(
            remaining = match.currentPlayer.score,
            outMode = match.rules.x01OutMode,
            dartsLeft = match.dartsLeftInVisit,
        )
    }

    fun clearPubMoment() {
        _uiState.update { it.copy(pubMoment = null) }
    }

    private fun emitFeedbackAndMoment(
        segment: DartSegment,
        wasBounceOut: Boolean,
        wasRobinHood: Boolean,
        feedback: RuleFeedbackEvent?,
    ) {
        val sound = when {
            wasRobinHood -> PubSoundEvent.ROBIN_HOOD
            wasBounceOut -> PubSoundEvent.WIRE_BOUNCE
            feedback is RuleFeedbackEvent.MatchWon || feedback is RuleFeedbackEvent.LegWon -> PubSoundEvent.CHECKOUT_FANFARE
            feedback is RuleFeedbackEvent.OneEighty -> PubSoundEvent.SCORE_180
            feedback is RuleFeedbackEvent.Shanghai -> PubSoundEvent.SHANGHAI_FANFARE
            segment.ring == RingType.DOUBLE_BULL || segment.ring == RingType.BULL -> PubSoundEvent.BULL_HIT
            else -> PubSoundEvent.SISAL_HIT
        }
        soundEngine.play(sound)
        haptics.trigger(sound)

        val moment: Pair<String, PubMomentKind>? = when {
            wasRobinHood -> "ROBIN HOOD!" to PubMomentKind.ROBIN_HOOD
            wasBounceOut -> "BOUNCE-OUT" to PubMomentKind.BOUNCE_OUT
            feedback is RuleFeedbackEvent.MatchWon -> "CHECKOUT!" to PubMomentKind.CHECKOUT
            feedback is RuleFeedbackEvent.LegWon -> "SLÁINTE!" to PubMomentKind.CHECKOUT
            feedback is RuleFeedbackEvent.OneEighty -> "180!" to PubMomentKind.ONE_EIGHTY
            feedback is RuleFeedbackEvent.Shanghai -> "SHANGHAI!" to PubMomentKind.SHANGHAI
            segment.ring == RingType.DOUBLE_BULL -> "BULLSEYE!" to PubMomentKind.BULL
            else -> null
        }

        if (moment != null) {
            momentCounter += 1L
            val nextId = momentCounter
            _uiState.update {
                it.copy(pubMoment = PubMomentEvent(id = nextId, label = moment.first, kind = moment.second))
            }
        }
    }

    private fun computeRecommendedTargets(match: MatchState): List<VariantTargetSpec> {
        if (match.status != MatchStatus.IN_PROGRESS) return emptyList()
        return ruleEngine.recommendedTargets(match)
    }
}
