package fr.antoinehory.greenbeedarts.ui.game

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.antoinehory.greenbeedarts.GreenBeeApplication
import fr.antoinehory.greenbeedarts.data.audio.PubSoundEvent
import fr.antoinehory.greenbeedarts.data.multiplayer.CanonicalThrowNotification
import fr.antoinehory.greenbeedarts.data.multiplayer.MultiplayerPhase
import fr.antoinehory.greenbeedarts.data.multiplayer.MultiplayerSessionState
import fr.antoinehory.greenbeedarts.data.multiplayer.PeerRole
import fr.antoinehory.greenbeedarts.data.multiplayer.PubReactionKind
import fr.antoinehory.greenbeedarts.data.multiplayer.TablePeerInfo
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
 * Bannière de réaction rapide façon sous-bock de pub en multijoueur local.
 */
data class PubReactionBanner(
    val id: Long,
    val senderName: String,
    val kind: PubReactionKind,
)

/**
 * Paramètres de lancement d'une partie transmis de Home/Setup/Lobby vers GameScreen.
 */
data class MatchLaunchConfig(
    val sessionType: PlaySessionType = PlaySessionType.VIRTUAL_DARTS,
    val rules: DartRulesConfig = DartRulesConfig.quick501(),
    val playerNames: List<String> = listOf("Crock"),
    val playerSlots: List<PlayerSlotConfig> = emptyList(),
    val leftHanded: Boolean = false,
    val touchOnlyAim: Boolean = false,
    val resumeMatchId: String? = null,
    val isMultiplayer: Boolean = false,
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
    val isMultiplayer: Boolean = false,
    val isMultiplayerHost: Boolean = false,
    val isSpectatorScoreboard: Boolean = false,
    val multiplayerTableLabel: String? = null,
    val canControlMultiplayerInput: Boolean = true,
    val hasChalk: Boolean = true,
    val isHostDisconnected: Boolean = false,
    val isCurrentPlayerDisconnected: Boolean = false,
    val disconnectedPlayerName: String? = null,
    val canSkipDisconnectedTurn: Boolean = false,
    val availableChalkTargets: List<TablePeerInfo> = emptyList(),
    val activeReactionBanner: PubReactionBanner? = null,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GreenBeeApplication
    private val gameRepository = app.gameRepository
    private val preferencesRepository = app.preferencesRepository
    private val soundEngine = app.soundEngine
    private val haptics = app.haptics
    private val mpController = app.multiplayerController

    private val ruleEngine = DartRuleEngine()
    private val ballisticsEngine = DartBallisticsEngine()
    private val botPolicy = PubBotPolicy(ruleEngine)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var lastConfig: MatchLaunchConfig? = null
    private var activeThrowJob: Job? = null
    private var botTurnJob: Job? = null
    private var mpObserveJobs: List<Job> = emptyList()
    private var reactionCounter: Long = 0L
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
        cancelMultiplayerObservers()
        lastConfig = config
        usedSensorInMatch = false

        if (config.isMultiplayer) {
            startMultiplayerMatch(config, sensorAvailable)
            return
        }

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
        if (cfg.isMultiplayer && _uiState.value.isMultiplayerHost) {
            mpController.startMatch()
            return
        }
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

    fun onPullEngage() {
        haptics.triggerPullEngage()
    }

    fun onPullIncrement(
        power01: Float,
        enteredSweetSpot: Boolean,
        isOverflowing: Boolean,
    ) {
        haptics.triggerPullIncrement(
            power01 = power01,
            enteredSweetSpot = enteredSweetSpot,
            isOverflowing = isOverflowing,
        )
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
            current.isSpectatorScoreboard ||
            (current.isMultiplayer && !current.canControlMultiplayerInput) ||
            match.currentPlayer.type == PlayerType.BOT ||
            match.status != MatchStatus.IN_PROGRESS ||
            match.currentVisitThrows.size >= 3
        ) {
            return
        }

        if (!_uiState.value.touchOnlyAim && _uiState.value.sensorAvailable) {
            usedSensorInMatch = true
        }
        val input = ThrowInput(
            aimX = aimX,
            aimY = aimY,
            power01 = power01,
            holdDurationMs = holdDurationMs,
            seed = System.nanoTime(),
        )
        if (current.isMultiplayer) {
            mpController.submitVirtualThrow(input)
            return
        }
        launchBallisticThrow(input = input, fromBot = false)
    }

    /**
     * Enregistre une fléchette saisie sur la cible réelle (Mode Compteur, tap ou loupe ×2.5).
     */
    fun recordScorerHit(segment: DartSegment, impactX: Float?, impactY: Float?) {
        val current = _uiState.value
        val match = current.match ?: return
        if (current.isSpectatorScoreboard || match.status != MatchStatus.IN_PROGRESS || match.currentVisitThrows.size >= 3) return
        if (current.isMultiplayer) {
            if (!current.hasChalk) return
            mpController.submitScorerHit(segment, impactX, impactY)
            return
        }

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
        val current = _uiState.value
        val match = current.match ?: return
        if (current.isAnimatingThrow || current.isBotThrowing || current.isSpectatorScoreboard) return
        if (current.isMultiplayer) {
            if (!current.canControlMultiplayerInput) return
            mpController.advanceVisit()
            return
        }
        val updated = ruleEngine.advanceVisit(match)
        applyUpdatedMatchState(updated, banner = null)
        maybeScheduleBotTurn(updated)
    }

    fun startNextLeg() {
        val current = _uiState.value
        val match = current.match ?: return
        if (current.isSpectatorScoreboard) return
        if (current.isMultiplayer) {
            mpController.startNextLeg()
            return
        }
        cancelRunningJobs()
        val updated = ruleEngine.startNextLeg(match)
        applyUpdatedMatchState(updated, banner = null)
        maybeScheduleBotTurn(updated)
    }

    fun undo() {
        val current = _uiState.value
        val match = current.match ?: return
        if (current.isSpectatorScoreboard) return
        if (current.isMultiplayer) {
            mpController.undoLastThrow()
            return
        }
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

    fun passChalk(targetPeerId: String) {
        if (!_uiState.value.isMultiplayer) return
        mpController.passChalk(targetPeerId)
    }

    fun sendReaction(kind: PubReactionKind) {
        if (!_uiState.value.isMultiplayer) return
        mpController.sendReaction(kind)
    }

    fun skipDisconnectedTurn() {
        if (!_uiState.value.isMultiplayer) return
        mpController.skipDisconnectedTurn()
    }

    fun continueLocallyFromMultiplayer() {
        if (!_uiState.value.isMultiplayer) return
        val converted = mpController.switchToLocalPassAndPlay() ?: return
        cancelMultiplayerObservers()
        ruleEngine.clearHistory()
        lastConfig = MatchLaunchConfig(
            sessionType = converted.sessionType,
            rules = converted.rules,
            playerSlots = converted.players.map {
                PlayerSlotConfig(name = it.name, type = it.type, botDifficulty = it.botDifficulty)
            },
            leftHanded = _uiState.value.leftHanded,
            touchOnlyAim = _uiState.value.touchOnlyAim,
            isMultiplayer = false,
        )
        _uiState.update {
            it.copy(
                match = converted,
                isMultiplayer = false,
                isMultiplayerHost = false,
                isSpectatorScoreboard = false,
                multiplayerTableLabel = null,
                canControlMultiplayerInput = true,
                hasChalk = true,
                isHostDisconnected = false,
                isCurrentPlayerDisconnected = false,
                disconnectedPlayerName = null,
                canSkipDisconnectedTurn = false,
                availableChalkTargets = emptyList(),
                checkoutSuggestion = computeCheckout(converted),
                recommendedTargets = computeRecommendedTargets(converted),
                plantedDarts = derivePlantedDarts(converted),
                canUndo = false,
            )
        }
        persistState(converted)
    }

    fun leaveMultiplayerIfActive() {
        if (_uiState.value.isMultiplayer) {
            cancelMultiplayerObservers()
            mpController.closeSession()
        }
    }

    override fun onCleared() {
        cancelRunningJobs()
        cancelMultiplayerObservers()
        super.onCleared()
    }

    private fun startMultiplayerMatch(config: MatchLaunchConfig, sensorAvailable: Boolean) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val mpState = mpController.state.value
            val initialMatch = mpState.matchState
            if (initialMatch != null) {
                applyMultiplayerSnapshot(
                    mpState = mpState,
                    match = initialMatch,
                    sensorAvailable = sensorAvailable,
                    leftHanded = config.leftHanded || prefs.leftHanded,
                    touchOnlyAim = config.touchOnlyAim || prefs.touchOnlyAim || !sensorAvailable,
                )
            }
            val stateJob = viewModelScope.launch {
                mpController.state.collect { updatedMp ->
                    val match = updatedMp.matchState ?: return@collect
                    // Ignore les snapshots tant qu'une trajectoire 2.5D canonique est en cours d'animation
                    if (!_uiState.value.isAnimatingThrow) {
                        applyMultiplayerSnapshot(
                            mpState = updatedMp,
                            match = match,
                            sensorAvailable = sensorAvailable,
                            leftHanded = _uiState.value.leftHanded || prefs.leftHanded,
                            touchOnlyAim = _uiState.value.touchOnlyAim || !sensorAvailable,
                        )
                    }
                }
            }
            val throwJob = viewModelScope.launch {
                mpController.canonicalThrows.collect { notif ->
                    replayCanonicalMultiplayerThrow(notif)
                }
            }
            val reactionJob = viewModelScope.launch {
                mpController.reactionEvents.collect { event ->
                    reactionCounter += 1L
                    val nextId = reactionCounter
                    soundEngine.play(PubSoundEvent.PUB_BELL, volumeScale = 0.55f)
                    haptics.trigger(PubSoundEvent.UI_COASTER_TAP)
                    _uiState.update {
                        it.copy(
                            activeReactionBanner = PubReactionBanner(
                                id = nextId,
                                senderName = event.senderName,
                                kind = event.kind,
                            ),
                        )
                    }
                    viewModelScope.launch {
                        delay(2_600L)
                        _uiState.update { state ->
                            if (state.activeReactionBanner?.id == nextId) {
                                state.copy(activeReactionBanner = null)
                            } else {
                                state
                            }
                        }
                    }
                }
            }
            mpObserveJobs = listOf(stateJob, throwJob, reactionJob)
        }
    }

    private fun applyMultiplayerSnapshot(
        mpState: MultiplayerSessionState,
        match: MatchState,
        sensorAvailable: Boolean,
        leftHanded: Boolean,
        touchOnlyAim: Boolean,
    ) {
        val chalkTargets = mpState.session?.peers.orEmpty().filter {
            it.isConnected && it.role != PeerRole.SPECTATOR_SCOREBOARD && it.peerId != mpState.localPeerId
        }
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                match = match,
                checkoutSuggestion = computeCheckout(match),
                recommendedTargets = computeRecommendedTargets(match),
                plantedDarts = derivePlantedDarts(match),
                canUndo = mpState.canUndo,
                leftHanded = leftHanded,
                touchOnlyAim = touchOnlyAim,
                sensorAvailable = sensorAvailable,
                isMultiplayer = true,
                isMultiplayerHost = mpState.isHost,
                isSpectatorScoreboard = mpState.isSpectator,
                multiplayerTableLabel = mpState.session?.tableName,
                canControlMultiplayerInput = mpState.canLocalControlInput,
                hasChalk = mpState.hasChalk,
                isHostDisconnected = !mpState.isHost && mpState.phase == MultiplayerPhase.RECONNECTING,
                isCurrentPlayerDisconnected = mpState.isCurrentPlayerDisconnected(),
                disconnectedPlayerName = mpState.disconnectedPeerNameForCurrentTurn(),
                canSkipDisconnectedTurn = mpState.isHost &&
                    (mpState.isCurrentPlayerDisconnected() || mpState.hasStaleDisconnectedPeer(now)),
                availableChalkTargets = chalkTargets,
            )
        }
    }

    private fun replayCanonicalMultiplayerThrow(notif: CanonicalThrowNotification) {
        val previousMatch = _uiState.value.match
        val result = notif.impact
        val updatedMatch = notif.updatedMatch
        val isLocalThrow = notif.actorPlayerId == mpController.state.value.localPeerId

        if (isLocalThrow) {
            soundEngine.play(PubSoundEvent.BEENNESS_POUR, volumeScale = 0.65f)
            haptics.trigger(PubSoundEvent.BEENNESS_POUR)
        }

        _uiState.update { it.copy(isAnimatingThrow = true, lastScoredBanner = null) }
        activeThrowJob?.cancel()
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

            emitFeedbackAndMoment(
                segment = result.segment,
                wasBounceOut = result.isBounceOut,
                wasRobinHood = result.isRobinHood,
                feedback = updatedMatch.lastFeedback,
            )

            // Anti-triche strict : on évalue les succès uniquement sur les lancers du joueur local
            if (isLocalThrow && previousMatch != null) {
                val throwRecord = updatedMatch.currentVisitThrows.lastOrNull()
                    ?: updatedMatch.history.lastOrNull()?.throws?.lastOrNull()
                if (throwRecord != null) {
                    val eval = AchievementEvaluator.evaluateThrow(previousMatch, updatedMatch, throwRecord)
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
                    canUndo = mpController.state.value.canUndo,
                    lastScoredBanner = banner,
                    canControlMultiplayerInput = mpController.state.value.canLocalControlInput,
                    hasChalk = mpController.state.value.hasChalk,
                )
            }
        }
    }

    private fun cancelMultiplayerObservers() {
        mpObserveJobs.forEach { it.cancel() }
        mpObserveJobs = emptyList()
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
