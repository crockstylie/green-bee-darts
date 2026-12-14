package fr.antoinehory.greenbeedarts.domain.board

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Géométrie officielle WDF/PDC normalisée par rapport au bord extérieur du Double (rayon = 1.0 = 170 mm).
 * Repère cartésien standard écran : (0,0) au centre, +X vers la droite, +Y vers le bas, 20 centré en haut (-Y).
 * Pure Kotlin : aucun import Android.
 */
object DartboardGeometry {

    const val DOUBLE_BULL_RADIUS: Float = 0.0374f     // 6.35 mm / 170 mm
    const val SINGLE_BULL_RADIUS: Float = 0.0941f     // 16.0 mm / 170 mm
    const val TRIPLE_INNER_RADIUS: Float = 0.5824f    // 99.0 mm / 170 mm
    const val TRIPLE_OUTER_RADIUS: Float = 0.6294f    // 107.0 mm / 170 mm
    const val DOUBLE_INNER_RADIUS: Float = 0.9529f    // 162.0 mm / 170 mm
    const val DOUBLE_OUTER_RADIUS: Float = 1.0000f    // 170.0 mm / 170 mm
    const val NUMBER_RING_RADIUS: Float = 1.155f      // Rayon médian de la couronne de chiffres
    const val OUTER_RIM_RADIUS: Float = 1.28f         // Bord extérieur du cerclage de cible

    /** Largeur de demi-fil métallique normalisée (≈ 0.9 mm / 170 mm * facteur de jouabilité). */
    const val DEFAULT_WIRE_HALF_WIDTH: Float = 0.0085f

    /** Ordre horaire officiel des 20 secteurs en partant de 12h (en haut). */
    val SECTOR_ORDER: List<Int> = listOf(
        20, 1, 18, 4, 13, 6, 10, 15, 2, 17,
        3, 19, 7, 16, 8, 11, 14, 9, 12, 5,
    )

    const val SECTOR_ANGLE_DEG: Float = 18f
    const val SECTOR_ANGLE_RAD: Float = (PI / 10.0).toFloat()

    /** Rayons de tous les fils circulaires concentriques. */
    val CIRCULAR_WIRE_RADII: FloatArray = floatArrayOf(
        DOUBLE_BULL_RADIUS,
        SINGLE_BULL_RADIUS,
        TRIPLE_INNER_RADIUS,
        TRIPLE_OUTER_RADIUS,
        DOUBLE_INNER_RADIUS,
        DOUBLE_OUTER_RADIUS,
    )

    /**
     * Convertit un point normalisé (x, y) en [DartSegment] officiel.
     */
    fun resolveSegment(x: Float, y: Float): DartSegment {
        val radius = hypot(x.toDouble(), y.toDouble()).toFloat()
        if (radius > DOUBLE_OUTER_RADIUS) return DartSegment.MISS
        if (radius <= DOUBLE_BULL_RADIUS) return DartSegment.DOUBLE_BULL
        if (radius <= SINGLE_BULL_RADIUS) return DartSegment.BULL

        val sectorIndex = sectorIndexFor(x, y)
        val number = SECTOR_ORDER[sectorIndex]
        val ring = when {
            radius < TRIPLE_INNER_RADIUS -> RingType.SINGLE_INNER
            radius <= TRIPLE_OUTER_RADIUS -> RingType.TRIPLE
            radius < DOUBLE_INNER_RADIUS -> RingType.SINGLE_OUTER
            else -> RingType.DOUBLE
        }
        return DartSegment(number = number, ring = ring)
    }

    /**
     * Renvoie l'index (0..19) dans [SECTOR_ORDER] pour un point (x, y) non nul.
     * Le secteur 0 (20) est centré à 12h (angle écran -90° = -π/2).
     */
    fun sectorIndexFor(x: Float, y: Float): Int {
        // Conversion en angle horaire depuis 12h (0° = haut, 90° = droite, etc.)
        val rawRad = atan2(y.toDouble(), x.toDouble()) + (PI / 2.0)
        val normalizedRad = ((rawRad % (2.0 * PI)) + (2.0 * PI)) % (2.0 * PI)
        val shiftedRad = (normalizedRad + (SECTOR_ANGLE_RAD / 2.0)) % (2.0 * PI)
        return (shiftedRad / SECTOR_ANGLE_RAD).toInt().coerceIn(0, SECTOR_ORDER.lastIndex)
    }

    /**
     * Renvoie l'angle central en radians (repère écran Canvas, 0 = 3h, -π/2 = 12h) d'un numéro.
     */
    fun centerAngleRadForNumber(number: Int): Float {
        val idx = SECTOR_ORDER.indexOf(number)
        require(idx >= 0) { "Invalid dartboard sector number: $number" }
        return (-PI / 2.0 + idx * SECTOR_ANGLE_RAD).toFloat()
    }

    /**
     * Calcule un point cible central normalisé (x, y) pour un segment donné.
     * Utile pour le repère checkout, l'IA bot et les tests unitaires.
     */
    fun centerPointOf(segment: DartSegment): Pair<Float, Float> {
        if (segment.ring == RingType.MISS) return 0f to 1.2f
        if (segment.ring == RingType.DOUBLE_BULL) return 0f to 0f
        if (segment.ring == RingType.BULL) {
            return 0f to -(DOUBLE_BULL_RADIUS + SINGLE_BULL_RADIUS) / 2f
        }
        val radius = when (segment.ring) {
            RingType.SINGLE_INNER -> (SINGLE_BULL_RADIUS + TRIPLE_INNER_RADIUS) / 2f
            RingType.TRIPLE -> (TRIPLE_INNER_RADIUS + TRIPLE_OUTER_RADIUS) / 2f
            RingType.SINGLE_OUTER -> (TRIPLE_OUTER_RADIUS + DOUBLE_INNER_RADIUS) / 2f
            RingType.DOUBLE -> (DOUBLE_INNER_RADIUS + DOUBLE_OUTER_RADIUS) / 2f
            else -> 0f
        }
        val angle = centerAngleRadForNumber(segment.number)
        return (cos(angle.toDouble()) * radius).toFloat() to (sin(angle.toDouble()) * radius).toFloat()
    }

    /**
     * Détecte si un impact (x, y) tombe sur un fil métallique circulaire ou radial.
     * Retourne la distance au fil le plus proche si <= [wireHalfWidth], sinon null.
     */
    fun distanceToNearestWire(
        x: Float,
        y: Float,
        wireHalfWidth: Float = DEFAULT_WIRE_HALF_WIDTH,
    ): Float? {
        val radius = hypot(x.toDouble(), y.toDouble()).toFloat()
        if (radius > DOUBLE_OUTER_RADIUS + wireHalfWidth) return null

        var minDist = Float.MAX_VALUE
        // Fils circulaires
        for (wireRadius in CIRCULAR_WIRE_RADII) {
            val d = abs(radius - wireRadius)
            if (d < minDist) minDist = d
        }
        // Fils radiaux (présents uniquement à l'extérieur du Simple Bull)
        if (radius > SINGLE_BULL_RADIUS - wireHalfWidth) {
            val rawRad = atan2(y.toDouble(), x.toDouble()) + (PI / 2.0)
            val normalizedRad = ((rawRad % (2.0 * PI)) + (2.0 * PI)) % (2.0 * PI)
            val withinSector = ((normalizedRad + SECTOR_ANGLE_RAD / 2.0) % SECTOR_ANGLE_RAD)
            val angularDistToEdge = minOf(withinSector, SECTOR_ANGLE_RAD - withinSector)
            val radialWireDist = (radius * angularDistToEdge).toFloat()
            if (radialWireDist < minDist) minDist = radialWireDist
        }

        return if (minDist <= wireHalfWidth) minDist else null
    }

    /**
     * Renvoie l'arc (angleStartRad, sweepRad) de bordure pour dessiner un surlignage sur un numéro.
     */
    fun sectorArcBoundsRad(number: Int): Pair<Float, Float> {
        val center = centerAngleRadForNumber(number)
        return (center - SECTOR_ANGLE_RAD / 2f) to SECTOR_ANGLE_RAD
    }
}
