package fr.antoinehory.greenbeedarts.domain.physics

import fr.antoinehory.greenbeedarts.domain.board.DartPhysicsConfig
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.DartboardGeometry
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Source aléatoire injectable pour rendre les tests balistiques 100 % déterministes.
 */
fun interface BallisticsRng {
    fun nextFloat(): Float

    fun nextGaussian(): Float {
        val u1 = nextFloat().coerceAtLeast(1e-6f)
        val u2 = nextFloat()
        return (sqrt(-2.0 * ln(u1.toDouble())) * cos(2.0 * PI * u2.toDouble())).toFloat()
    }
}

/**
 * Implémentation par défaut basée sur [kotlin.random.Random].
 */
class SeededBallisticsRng(seed: Long) : BallisticsRng {
    private val random = Random(seed)
    override fun nextFloat(): Float = random.nextFloat()
}

/**
 * Moteur balistique 2.5D pur Kotlin :
 * - gravité verticale selon l'écart au sweet spot de puissance (*Beenness*)
 * - dispersion selon la difficulté + fatigue éventuelle (Légende du Pub)
 * - déviation/rebond métallique sur fils WDF/PDC (*bounce-out*)
 * - collision / empalement rare (*Robin Hood*) entre fléchettes d'une même volée
 */
class DartBallisticsEngine(
    private val rngFactory: (Long) -> BallisticsRng = { SeededBallisticsRng(it) },
) {

    fun simulateThrow(
        input: ThrowInput,
        difficulty: DifficultyLevel,
        physicsConfig: DartPhysicsConfig,
        existingDarts: List<PlantedDart> = emptyList(),
        rngOverride: BallisticsRng? = null,
    ): DartImpactResult {
        val rng = rngOverride ?: rngFactory(input.seed)
        val clampedPower = input.power01.coerceIn(0f, 1f)
        val powerDelta = clampedPower - DifficultyLevel.SWEET_SPOT_CENTER_POWER

        // Écart hors sweet spot : sous-puissance tire vers le bas (+Y), sur-puissance tire vers le haut (-Y)
        val absDelta = abs(powerDelta)
        val excessPower = (absDelta - difficulty.sweetSpotHalfWidth).coerceAtLeast(0f)
        val powerVerticalOffset = when {
            powerDelta < 0f -> -(powerDelta * 0.16f) + excessPower * 0.95f
            else -> -(powerDelta * 0.16f) - excessPower * 0.72f
        }
        val powerHorizontalDrift = if (powerDelta > difficulty.sweetSpotHalfWidth) {
            rng.nextGaussian() * excessPower * 0.45f
        } else {
            0f
        }

        // Facteur de fatigue (ex. Légende du Pub après 2.5s de maintien)
        val fatigueMultiplier = difficulty.fatigueAfterMs?.let { threshold ->
            if (input.holdDurationMs > threshold) {
                val extra = ((input.holdDurationMs - threshold) / 2_000f).coerceIn(0f, 1.0f)
                1f + extra * 0.85f
            } else {
                1f
            }
        } ?: 1f

        val sigma = difficulty.dispersionSigma * fatigueMultiplier
        val spreadX = rng.nextGaussian() * sigma
        val spreadY = rng.nextGaussian() * sigma

        var x = input.aimX + powerHorizontalDrift + spreadX
        var y = input.aimY + powerVerticalOffset + spreadY

        var isWireDeflection = false
        var isBounceOut = false
        var collidedIndex: Int? = null
        var isRobinHood = false

        // 1. Collision avec les fléchettes déjà plantées dans la volée
        if (physicsConfig.dartCollisionEnabled && existingDarts.isNotEmpty()) {
            for (index in existingDarts.indices) {
                val other = existingDarts[index]
                if (other.isBouncedOut) continue
                val dist = hypot((x - other.x).toDouble(), (y - other.y).toDouble()).toFloat()
                if (dist <= physicsConfig.collisionRadius) {
                    collidedIndex = index
                    val roll = rng.nextFloat()
                    if (roll < 0.08f) {
                        // Robin Hood : la fléchette s'empale dans l'empennage = 0 pt
                        isRobinHood = true
                        x = other.x + 0.008f
                        y = other.y + 0.012f
                    } else {
                        // Déviation réaliste autour de la fléchette existante
                        val pushAngle = if (dist > 1e-4f) {
                            kotlin.math.atan2((y - other.y).toDouble(), (x - other.x).toDouble()).toFloat()
                        } else {
                            rng.nextFloat() * (2f * PI.toFloat())
                        }
                        val pushDist = physicsConfig.collisionRadius * (0.95f + rng.nextFloat() * 0.45f)
                        x = other.x + cos(pushAngle.toDouble()).toFloat() * pushDist
                        y = other.y + sin(pushAngle.toDouble()).toFloat() * pushDist
                    }
                    break
                }
            }
        }

        // 2. Détection des fils métalliques circulaires / radiaux
        if (!isRobinHood && physicsConfig.wireBounceEnabled) {
            val wireHalfWidth = DartboardGeometry.DEFAULT_WIRE_HALF_WIDTH * physicsConfig.wireThicknessFactor
            val wireDist = DartboardGeometry.distanceToNearestWire(x, y, wireHalfWidth)
            if (wireDist != null) {
                val roll = rng.nextFloat()
                if (roll < 0.24f) {
                    // Bounce-out franc : tombe au sol = 0 pt
                    isBounceOut = true
                } else {
                    // Micro-déviation latérale dans un segment voisin
                    isWireDeflection = true
                    val nudge = wireHalfWidth * (1.6f + rng.nextFloat())
                    val angle = rng.nextFloat() * (2f * PI.toFloat())
                    x += cos(angle.toDouble()).toFloat() * nudge
                    y += sin(angle.toDouble()).toFloat() * nudge
                }
            }
        }

        val segment = if (isBounceOut || isRobinHood) {
            DartSegment.MISS
        } else {
            DartboardGeometry.resolveSegment(x, y)
        }

        // Trajectoire 2.5D partant du bas de l'écran vers (x, y) avec léger arc parabolique
        val startX = (x * 0.35f).coerceIn(-0.45f, 0.45f)
        val startY = 1.62f
        val flightCurve = buildFlightCurve(startX, startY, x, y, steps = 10)
        val angleOffset = (rng.nextFloat() - 0.5f) * 0.22f

        return DartImpactResult(
            finalX = x,
            finalY = y,
            segment = segment,
            isWireDeflection = isWireDeflection,
            isBounceOut = isBounceOut,
            collidedDartIndex = collidedIndex,
            isRobinHood = isRobinHood,
            flightCurve = flightCurve,
            dartAngleOffsetRad = angleOffset,
        )
    }

    private fun buildFlightCurve(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        steps: Int,
    ): List<FlightPoint> {
        val points = ArrayList<FlightPoint>(steps + 1)
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val eased = 1f - (1f - t) * (1f - t)
            // Léger arc en hauteur (parabole négative en Y)
            val arcLift = -sin((t * PI).toDouble()).toFloat() * 0.24f
            val px = startX + (endX - startX) * eased
            val py = startY + (endY - startY) * eased + arcLift
            val depthScale = 2.15f - eased * 1.15f
            points.add(FlightPoint(px, py, t, depthScale))
        }
        return points
    }
}
