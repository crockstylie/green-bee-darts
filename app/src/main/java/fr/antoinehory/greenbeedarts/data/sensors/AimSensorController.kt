package fr.antoinehory.greenbeedarts.data.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.atan2

/**
 * Coordonnées de visée normalisées (bord Double = 1.0).
 */
data class AimPoint(
    val x: Float = 0f,
    val y: Float = 0f,
)

/**
 * Contrôleur de visée 1 main basé sur [Sensor.TYPE_GAME_ROTATION_VECTOR].
 * - Calcul en repère local 3D relatif (`R_rel = R_ref^T * R_curr`) : **zéro gimbal lock**,
 *   fonctionne aussi bien téléphone à plat qu'à la verticale (90°) ou incliné en arrière dans un canapé.
 * - Auto-calibration instantanée dès que le pouce touche la zone de tir (plus besoin de bouton Calibrer).
 * - Filtre passe-bas réactif éliminant le micro-bruit sans latence molle.
 * - Tampon circulaire anti-recul lisant la fenêtre `[t - 80ms, t - 35ms]` au lâcher.
 * - Arrêt strict hors visée active pour maîtriser la batterie (0 mA en Mode Compteur / pause).
 */
class AimSensorController(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    val isSensorAvailable: Boolean
        get() = rotationSensor != null

    private val _aimPoint = MutableStateFlow(AimPoint())
    val aimPoint: StateFlow<AimPoint> = _aimPoint.asStateFlow()

    private var isListening = false
    private var hasReceivedSample = false
    private var needsRecalibration = true

    // Sensibilité de confort (0.5x .. 2.0x — indépendante de la difficulté)
    var sensitivity: Float = 1.15f

    private val currentRotationMatrix = FloatArray(9)
    private val referenceRotationMatrix = floatArrayOf(
        1f, 0f, 0f,
        0f, 1f, 0f,
        0f, 0f, 1f,
    )

    private var filteredX = 0f
    private var filteredY = 0f

    // Tampon circulaire anti-recul (~200 ms @ 60 Hz ≈ 16 échantillons, dimensionné à 32)
    private class TimestampedSample(
        var timeNs: Long = 0L,
        var x: Float = 0f,
        var y: Float = 0f,
    )

    private val bufferCapacity = 32
    private val sampleBuffer = Array(bufferCapacity) { TimestampedSample() }
    private var writeIndex = 0
    private var sampleCount = 0

    fun start() {
        val sensor = rotationSensor ?: return
        if (isListening) return
        hasReceivedSample = false
        needsRecalibration = true
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        isListening = true
    }

    fun stop() {
        if (!isListening) return
        sensorManager.unregisterListener(this)
        isListening = false
    }

    /**
     * Capture immédiatement la posture 3D actuelle du téléphone comme origine `(0, 0)` de la cible.
     * Appelée automatiquement dès le début du toucher sur la jauge de tir.
     */
    fun calibrate() {
        if (hasReceivedSample) {
            System.arraycopy(currentRotationMatrix, 0, referenceRotationMatrix, 0, 9)
            needsRecalibration = false
        } else {
            needsRecalibration = true
        }
        filteredX = 0f
        filteredY = 0f
        sampleCount = 0
        writeIndex = 0
        _aimPoint.value = AimPoint(0f, 0f)
    }

    /**
     * Retourne la position de visée stabilisée de la fenêtre `[t - 80ms, t - 35ms]`
     * afin d'ignorer l'à-coup physique du pouce au relâchement.
     */
    fun readAntiRecoilAim(releaseTimeNs: Long = SystemClock.elapsedRealtimeNanos()): AimPoint {
        if (sampleCount == 0) return _aimPoint.value

        val windowStart = releaseTimeNs - 80_000_000L
        val windowEnd = releaseTimeNs - 35_000_000L

        var sumX = 0f
        var sumY = 0f
        var count = 0

        for (i in 0 until sampleCount) {
            val idx = (writeIndex - 1 - i + bufferCapacity) % bufferCapacity
            val sample = sampleBuffer[idx]
            if (sample.timeNs in windowStart..windowEnd) {
                sumX += sample.x
                sumY += sample.y
                count++
            } else if (sample.timeNs < windowStart) {
                break
            }
        }

        return if (count > 0) {
            AimPoint(sumX / count, sumY / count)
        } else {
            _aimPoint.value
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_GAME_ROTATION_VECTOR) return

        SensorManager.getRotationMatrixFromVector(currentRotationMatrix, event.values)
        hasReceivedSample = true

        if (needsRecalibration) {
            System.arraycopy(currentRotationMatrix, 0, referenceRotationMatrix, 0, 9)
            needsRecalibration = false
            filteredX = 0f
            filteredY = 0f
            _aimPoint.value = AimPoint(0f, 0f)
            return
        }

        val raw = computeLocalRelativeAim(
            refMatrix = referenceRotationMatrix,
            currMatrix = currentRotationMatrix,
            sensitivity = sensitivity,
        )

        // Filtre passe-bas réactif (zéro flottement mou tout en lissant le bruit MEMS)
        val alpha = 0.38f
        filteredX += alpha * (raw.x - filteredX)
        filteredY += alpha * (raw.y - filteredY)

        val nowNs = event.timestamp.takeIf { it > 0L } ?: SystemClock.elapsedRealtimeNanos()
        val slot = sampleBuffer[writeIndex]
        slot.timeNs = nowNs
        slot.x = filteredX
        slot.y = filteredY
        writeIndex = (writeIndex + 1) % bufferCapacity
        if (sampleCount < bufferCapacity) sampleCount++

        _aimPoint.value = AimPoint(filteredX, filteredY)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val IN_PLANE_LEAN_COUPLING = 0.42f
        private const val MAX_AIM_RANGE = 1.18f

        /**
         * Calcule le déplacement de visée normalisé directement dans le repère local 3D de référence
         * (`R_rel = R_ref^T * R_curr`), éliminant totalement le gimbal lock d'Euler à 90° vertical.
         */
        internal fun computeLocalRelativeAim(
            refMatrix: FloatArray,
            currMatrix: FloatArray,
            sensitivity: Float,
        ): AimPoint {
            // R_rel[i, j] = sum_k ref[k, i] * curr[k, j]
            val rel01 = refMatrix[0] * currMatrix[1] + refMatrix[3] * currMatrix[4] + refMatrix[6] * currMatrix[7]
            val rel11 = refMatrix[1] * currMatrix[1] + refMatrix[4] * currMatrix[4] + refMatrix[7] * currMatrix[7]
            val rel02 = refMatrix[0] * currMatrix[2] + refMatrix[3] * currMatrix[5] + refMatrix[6] * currMatrix[8]
            val rel12 = refMatrix[1] * currMatrix[2] + refMatrix[4] * currMatrix[5] + refMatrix[7] * currMatrix[8]
            val rel22 = refMatrix[2] * currMatrix[2] + refMatrix[5] * currMatrix[5] + refMatrix[8] * currMatrix[8]

            // Inclinaison latérale locale (roulis autour de Y_local + léger couplage d'inclinaison écran Z_local)
            val rollLocalRad = atan2(rel02.toDouble(), rel22.toDouble()).toFloat()
            val leanLocalRad = atan2(rel01.toDouble(), rel11.toDouble()).toFloat()
            val deltaHorizontalRad = rollLocalRad + IN_PLANE_LEAN_COUPLING * leanLocalRad

            // Inclinaison verticale locale (tangage autour de X_local : lever le haut du mobile -> aimY < 0 vers le 20)
            val deltaVerticalRad = atan2(rel12.toDouble(), rel22.toDouble()).toFloat()

            // Pleine échelle confortable (~16.5° à sensibilité 1.0 pour couvrir le rayon complet de la cible)
            val fullScaleRad = (PI / 10.8).toFloat() / sensitivity.coerceIn(0.5f, 2.0f)
            val rawX = (deltaHorizontalRad / fullScaleRad).coerceIn(-MAX_AIM_RANGE, MAX_AIM_RANGE)
            val rawY = (deltaVerticalRad / fullScaleRad).coerceIn(-MAX_AIM_RANGE, MAX_AIM_RANGE)
            return AimPoint(rawX, rawY)
        }
    }
}
