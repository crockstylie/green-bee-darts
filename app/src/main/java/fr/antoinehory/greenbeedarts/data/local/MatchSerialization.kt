package fr.antoinehory.greenbeedarts.data.local

import fr.antoinehory.greenbeedarts.domain.board.DartPhysicsConfig
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.HeatmapPoint
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.model.VisitRecord
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.rules.AllowedRingFilter
import fr.antoinehory.greenbeedarts.domain.rules.AroundTheClockOrder
import fr.antoinehory.greenbeedarts.domain.rules.CricketMode
import fr.antoinehory.greenbeedarts.domain.rules.CustomBaseType
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec
import fr.antoinehory.greenbeedarts.domain.rules.X01InMode
import fr.antoinehory.greenbeedarts.domain.rules.X01OutMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Couche DTO de sérialisation JSON hors du package [domain] afin de conserver
 * une pureté Kotlin absolue dans le moteur de règles.
 */
object MatchSerialization {

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Serializable
    data class RulesDto(
        val mode: String = GameModeId.X01.name,
        val x01StartScore: Int = 501,
        val x01InMode: String = X01InMode.STRAIGHT_IN.name,
        val x01OutMode: String = X01OutMode.DOUBLE_OUT.name,
        val legsToWinSet: Int = 1,
        val setsToWinMatch: Int = 1,
        val showCheckoutHint: Boolean = true,
        val maxVisits: Int? = null,
        val cricketMode: String = CricketMode.STANDARD.name,
        val cricketNumbers: List<Int> = DartRulesConfig.DEFAULT_CRICKET_NUMBERS,
        val cricketRandomNumbers: Boolean = false,
        val cricketMarksToClose: Int = 3,
        val atcOrder: String = AroundTheClockOrder.ASC_1_20.name,
        val atcSkipBonus: Boolean = false,
        val atcRingFilter: String = AllowedRingFilter.ALL.name,
        val shanghaiStartRound: Int = 1,
        val shanghaiEndRound: Int = 7,
        val shanghaiInstantWin: Boolean = true,
        val killerStartingLives: Int = 3,
        val killerChargeOnDoubleOnly: Boolean = true,
        val killerSelfHitSuicide: Boolean = true,
        val killerBlindMode: Boolean = false,
        val halveItSequence: List<String> = DartRulesConfig.DEFAULT_HALVE_IT_SEQUENCE.map { it.encode() },
        val halveItPenaltyPercent: Int = 50,
        val bobs27StartScore: Int = 27,
        val bobs27IncludeBull: Boolean = true,
        val bobs27Elimination: Boolean = true,
        val highScoreVisits: Int = 7,
        val highScoreMultiplierBonus: Boolean = false,
        val customBaseType: String = CustomBaseType.ACCUMULATION.name,
        val customMissPenaltyPercent: Int = 0,
        val customAllowedRing: String = AllowedRingFilter.ALL.name,
        val customTargets: List<String> = emptyList(),
        val customName: String = "",
        val difficulty: String = DifficultyLevel.NORMAL.name,
        val wireBounceEnabled: Boolean = true,
        val dartCollisionEnabled: Boolean = true,
    )

    @Serializable
    data class DartThrowDto(
        val number: Int,
        val ring: String,
        val effectivePoints: Int,
        val wasBounceOut: Boolean = false,
        val wasRobinHood: Boolean = false,
        val impactX: Float? = null,
        val impactY: Float? = null,
        val angleOffsetRad: Float = 0f,
    )

    @Serializable
    data class VisitDto(
        val playerId: String,
        val playerName: String,
        val visitNumber: Int,
        val throws: List<DartThrowDto>,
        val netScore: Int,
        val wasBust: Boolean = false,
        val wasCheckout: Boolean = false,
    )

    @Serializable
    data class PlayerDto(
        val id: String,
        val name: String,
        val type: String = PlayerType.HUMAN.name,
        val score: Int = 0,
        val hasStartedScoring: Boolean = true,
        val totalDartsThrown: Int = 0,
        val totalPointsScored: Int = 0,
        val first9Points: Int = 0,
        val first9Darts: Int = 0,
        val legsWon: Int = 0,
        val setsWon: Int = 0,
        val cricketMarks: Map<Int, Int> = emptyMap(),
        val targetIndex: Int = 0,
        val killerNumber: Int? = null,
        val killerLives: Int = 0,
        val isKiller: Boolean = false,
        val isEliminated: Boolean = false,
        val completedVisits: Int = 0,
        val roundHitMask: Int = 0,
        val hitAnyTargetThisVisit: Boolean = false,
        val botDifficulty: String? = null,
    )

    @Serializable
    data class MatchDto(
        val matchId: String,
        val sessionType: String,
        val rules: RulesDto,
        val players: List<PlayerDto>,
        val currentPlayerIndex: Int = 0,
        val legStartingPlayerIndex: Int = 0,
        val setStartingPlayerIndex: Int = 0,
        val currentLegNumber: Int = 1,
        val currentSetNumber: Int = 1,
        val currentVisitNumber: Int = 1,
        val currentVisitThrows: List<DartThrowDto> = emptyList(),
        val visitStartSnapshotPlayer: PlayerDto? = null,
        val activeCricketNumbers: List<Int> = emptyList(),
        val history: List<VisitDto> = emptyList(),
        val status: String = MatchStatus.IN_PROGRESS.name,
        val winnerId: String? = null,
        val lastLegWinnerId: String? = null,
    )

    @Serializable
    data class HeatmapPointDto(val x: Float, val y: Float, val w: Int = 1)

    fun encodeRules(rules: DartRulesConfig): String = json.encodeToString(rules.toDto())

    fun decodeRules(raw: String): DartRulesConfig =
        runCatching { json.decodeFromString<RulesDto>(raw).toDomain() }
            .getOrDefault(DartRulesConfig.quick501())

    fun encodeMatch(state: MatchState): String = json.encodeToString(state.toDto())

    fun decodeMatch(raw: String): MatchState? =
        runCatching { json.decodeFromString<MatchDto>(raw).toDomain() }.getOrNull()

    fun encodeFloatList(values: List<Float>): String = json.encodeToString(values)
    fun decodeFloatList(raw: String): List<Float> =
        runCatching { json.decodeFromString<List<Float>>(raw) }.getOrDefault(emptyList())

    fun encodeStringIntMap(map: Map<String, Int>): String = json.encodeToString(map)
    fun decodeStringIntMap(raw: String): Map<String, Int> =
        runCatching { json.decodeFromString<Map<String, Int>>(raw) }.getOrDefault(emptyMap())

    fun encodeHeatmapPoints(points: List<HeatmapPoint>): String =
        json.encodeToString(points.map { HeatmapPointDto(it.x, it.y, it.weight) })

    fun decodeHeatmapPoints(raw: String): List<HeatmapPoint> =
        runCatching { json.decodeFromString<List<HeatmapPointDto>>(raw).map { HeatmapPoint(it.x, it.y, it.w) } }
            .getOrDefault(emptyList())

    private fun DartRulesConfig.toDto() = RulesDto(
        mode = mode.name,
        x01StartScore = x01StartScore,
        x01InMode = x01InMode.name,
        x01OutMode = x01OutMode.name,
        legsToWinSet = legsToWinSet,
        setsToWinMatch = setsToWinMatch,
        showCheckoutHint = showCheckoutHint,
        maxVisits = maxVisits,
        cricketMode = cricketMode.name,
        cricketNumbers = cricketNumbers,
        cricketRandomNumbers = cricketRandomNumbers,
        cricketMarksToClose = cricketMarksToClose,
        atcOrder = atcOrder.name,
        atcSkipBonus = atcSkipBonus,
        atcRingFilter = atcRingFilter.name,
        shanghaiStartRound = shanghaiStartRound,
        shanghaiEndRound = shanghaiEndRound,
        shanghaiInstantWin = shanghaiInstantWin,
        killerStartingLives = killerStartingLives,
        killerChargeOnDoubleOnly = killerChargeOnDoubleOnly,
        killerSelfHitSuicide = killerSelfHitSuicide,
        killerBlindMode = killerBlindMode,
        halveItSequence = halveItSequence.map { it.encode() },
        halveItPenaltyPercent = halveItPenaltyPercent,
        bobs27StartScore = bobs27StartScore,
        bobs27IncludeBull = bobs27IncludeBull,
        bobs27Elimination = bobs27Elimination,
        highScoreVisits = highScoreVisits,
        highScoreMultiplierBonus = highScoreMultiplierBonus,
        customBaseType = customBaseType.name,
        customMissPenaltyPercent = customMissPenaltyPercent,
        customAllowedRing = customAllowedRing.name,
        customTargets = customTargets.map { it.encode() },
        customName = customName,
        difficulty = difficulty.name,
        wireBounceEnabled = physicsConfig.wireBounceEnabled,
        dartCollisionEnabled = physicsConfig.dartCollisionEnabled,
    )

    private fun RulesDto.toDomain() = DartRulesConfig(
        mode = GameModeId.entries.firstOrNull { it.name == mode } ?: GameModeId.X01,
        x01StartScore = x01StartScore,
        x01InMode = X01InMode.entries.firstOrNull { it.name == x01InMode } ?: X01InMode.STRAIGHT_IN,
        x01OutMode = X01OutMode.entries.firstOrNull { it.name == x01OutMode } ?: X01OutMode.DOUBLE_OUT,
        legsToWinSet = legsToWinSet,
        setsToWinMatch = setsToWinMatch,
        showCheckoutHint = showCheckoutHint,
        maxVisits = maxVisits,
        cricketMode = CricketMode.entries.firstOrNull { it.name == cricketMode } ?: CricketMode.STANDARD,
        cricketNumbers = cricketNumbers.ifEmpty { DartRulesConfig.DEFAULT_CRICKET_NUMBERS },
        cricketRandomNumbers = cricketRandomNumbers,
        cricketMarksToClose = cricketMarksToClose,
        atcOrder = AroundTheClockOrder.entries.firstOrNull { it.name == atcOrder } ?: AroundTheClockOrder.ASC_1_20,
        atcSkipBonus = atcSkipBonus,
        atcRingFilter = AllowedRingFilter.entries.firstOrNull { it.name == atcRingFilter } ?: AllowedRingFilter.ALL,
        shanghaiStartRound = shanghaiStartRound,
        shanghaiEndRound = shanghaiEndRound,
        shanghaiInstantWin = shanghaiInstantWin,
        killerStartingLives = killerStartingLives,
        killerChargeOnDoubleOnly = killerChargeOnDoubleOnly,
        killerSelfHitSuicide = killerSelfHitSuicide,
        killerBlindMode = killerBlindMode,
        halveItSequence = halveItSequence.mapNotNull(VariantTargetSpec::decode).ifEmpty { DartRulesConfig.DEFAULT_HALVE_IT_SEQUENCE },
        halveItPenaltyPercent = halveItPenaltyPercent,
        bobs27StartScore = bobs27StartScore,
        bobs27IncludeBull = bobs27IncludeBull,
        bobs27Elimination = bobs27Elimination,
        highScoreVisits = highScoreVisits,
        highScoreMultiplierBonus = highScoreMultiplierBonus,
        customBaseType = CustomBaseType.entries.firstOrNull { it.name == customBaseType } ?: CustomBaseType.ACCUMULATION,
        customMissPenaltyPercent = customMissPenaltyPercent,
        customAllowedRing = AllowedRingFilter.entries.firstOrNull { it.name == customAllowedRing } ?: AllowedRingFilter.ALL,
        customTargets = customTargets.mapNotNull(VariantTargetSpec::decode),
        customName = customName,
        difficulty = DifficultyLevel.entries.firstOrNull { it.name == difficulty } ?: DifficultyLevel.NORMAL,
        physicsConfig = DartPhysicsConfig(
            wireBounceEnabled = wireBounceEnabled,
            dartCollisionEnabled = dartCollisionEnabled,
        ),
    )

    private fun DartThrowRecord.toDto() = DartThrowDto(
        number = segment.number,
        ring = segment.ring.name,
        effectivePoints = effectivePoints,
        wasBounceOut = wasBounceOut,
        wasRobinHood = wasRobinHood,
        impactX = impactX,
        impactY = impactY,
        angleOffsetRad = angleOffsetRad,
    )

    private fun DartThrowDto.toDomain() = DartThrowRecord(
        segment = DartSegment(
            number = number,
            ring = RingType.entries.firstOrNull { it.name == ring } ?: RingType.MISS,
        ),
        effectivePoints = effectivePoints,
        wasBounceOut = wasBounceOut,
        wasRobinHood = wasRobinHood,
        impactX = impactX,
        impactY = impactY,
        angleOffsetRad = angleOffsetRad,
    )

    private fun VisitRecord.toDto() = VisitDto(
        playerId = playerId,
        playerName = playerName,
        visitNumber = visitNumber,
        throws = throws.map { it.toDto() },
        netScore = netScore,
        wasBust = wasBust,
        wasCheckout = wasCheckout,
    )

    private fun VisitDto.toDomain() = VisitRecord(
        playerId = playerId,
        playerName = playerName,
        visitNumber = visitNumber,
        throws = throws.map { it.toDomain() },
        netScore = netScore,
        wasBust = wasBust,
        wasCheckout = wasCheckout,
    )

    private fun PlayerState.toDto() = PlayerDto(
        id = id,
        name = name,
        type = type.name,
        score = score,
        hasStartedScoring = hasStartedScoring,
        totalDartsThrown = totalDartsThrown,
        totalPointsScored = totalPointsScored,
        first9Points = first9Points,
        first9Darts = first9Darts,
        legsWon = legsWon,
        setsWon = setsWon,
        cricketMarks = cricketMarks,
        targetIndex = targetIndex,
        killerNumber = killerNumber,
        killerLives = killerLives,
        isKiller = isKiller,
        isEliminated = isEliminated,
        completedVisits = completedVisits,
        roundHitMask = roundHitMask,
        hitAnyTargetThisVisit = hitAnyTargetThisVisit,
        botDifficulty = botDifficulty?.name,
    )

    private fun PlayerDto.toDomain() = PlayerState(
        id = id,
        name = name,
        type = PlayerType.entries.firstOrNull { it.name == type } ?: PlayerType.HUMAN,
        score = score,
        hasStartedScoring = hasStartedScoring,
        totalDartsThrown = totalDartsThrown,
        totalPointsScored = totalPointsScored,
        first9Points = first9Points,
        first9Darts = first9Darts,
        legsWon = legsWon,
        setsWon = setsWon,
        cricketMarks = cricketMarks,
        targetIndex = targetIndex,
        killerNumber = killerNumber,
        killerLives = killerLives,
        isKiller = isKiller,
        isEliminated = isEliminated,
        completedVisits = completedVisits,
        roundHitMask = roundHitMask,
        hitAnyTargetThisVisit = hitAnyTargetThisVisit,
        botDifficulty = botDifficulty?.let { d -> DifficultyLevel.entries.firstOrNull { it.name == d } },
    )

    private fun MatchState.toDto() = MatchDto(
        matchId = matchId,
        sessionType = sessionType.name,
        rules = rules.toDto(),
        players = players.map { it.toDto() },
        currentPlayerIndex = currentPlayerIndex,
        legStartingPlayerIndex = legStartingPlayerIndex,
        setStartingPlayerIndex = setStartingPlayerIndex,
        currentLegNumber = currentLegNumber,
        currentSetNumber = currentSetNumber,
        currentVisitNumber = currentVisitNumber,
        currentVisitThrows = currentVisitThrows.map { it.toDto() },
        visitStartSnapshotPlayer = visitStartSnapshotPlayer?.toDto(),
        activeCricketNumbers = activeCricketNumbers,
        history = history.map { it.toDto() },
        status = status.name,
        winnerId = winnerId,
        lastLegWinnerId = lastLegWinnerId,
    )

    private fun MatchDto.toDomain() = MatchState(
        matchId = matchId,
        sessionType = PlaySessionType.entries.firstOrNull { it.name == sessionType } ?: PlaySessionType.VIRTUAL_DARTS,
        rules = rules.toDomain(),
        players = players.map { it.toDomain() },
        currentPlayerIndex = currentPlayerIndex.coerceIn(0, (players.size - 1).coerceAtLeast(0)),
        legStartingPlayerIndex = legStartingPlayerIndex,
        setStartingPlayerIndex = setStartingPlayerIndex,
        currentLegNumber = currentLegNumber,
        currentSetNumber = currentSetNumber,
        currentVisitNumber = currentVisitNumber,
        currentVisitThrows = currentVisitThrows.map { it.toDomain() },
        visitStartSnapshotPlayer = visitStartSnapshotPlayer?.toDomain(),
        activeCricketNumbers = activeCricketNumbers,
        history = history.map { it.toDomain() },
        status = MatchStatus.entries.firstOrNull { it.name == status } ?: MatchStatus.IN_PROGRESS,
        winnerId = winnerId,
        lastLegWinnerId = lastLegWinnerId,
    )
}
