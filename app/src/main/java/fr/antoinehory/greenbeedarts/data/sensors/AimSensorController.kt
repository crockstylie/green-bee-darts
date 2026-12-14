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

/**
 * Coordonnées de visée normalisées (bord Double = 1.0).
 */
data class AimPoint(
    val x: Float = 0f,
    val y: Float = 0f,
)

/**
 * Contrôleur de visée 1 main basé sur [Sensor.TYPE_GAME_ROTATION_VECTOR].
 * - Calibration relative (zéro au début de volée ou via le bouton Calibrer).
 * - Filtre passe-bas pour éliminer le micro-tremblement du capteur.
 * - Tampon circulaire anti-recul lisant la fenêtre [t - 80ms, t - 40ms] au lâcher.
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
    private var needsRecalibration = true

    // Sensibilité de confort (0.5x .. 2.0x — indépendante de la difficulté)
    var sensitivity: Float = 1.15f

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3) // [azimuth, pitch, roll]

    private var basePitchRad = 0f
    private var baseRollRad = 0f
    private var filteredX = 0f
    private var filteredY = 0f

    // Tampon circulaire anti-recul (~200 ms @ 60 Hz ≈ 16 échantillons, dimensionné à 32)
    private data class TimestampedSample(val timeNs: Long, val x: Float, val y: Float)

    private val bufferCapacity = 32
    private val sampleBuffer = arrayOfNulls<TimestampedSample>(bufferCapacity)
    private var writeIndex = 0
    private var sampleCount = 0

    fun start() {
        val sensor = rotationSensor ?: return
        if (isListening) return
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        isListening = true
    }

    fun stop() {
        if (!isListening) return
        sensorManager.unregisterListener(this)
        isListening = false
    }

    /** Déclenche une recalibration relative au prochain événement capteur. */
    fun calibrate() {
        needsRecalibration = true
        filteredX = 0f
        filteredY = 0f
        sampleCount = 0
        _aimPoint.value = AimPoint(0f, 0f)
    }

    /**
     * Retourne la position de visée stabilisée de la fenêtre [t - 80ms, t - 40ms]
     * afin d'ignorer l'à-coup physique du pouce au relâchement.
     */
    fun readAntiRecoilAim(releaseTimeNs: Long = SystemClock.elapsedRealtimeNanos()): AimPoint {
        if (sampleCount == 0) return _aimPoint.value

        val windowStart = releaseTimeNs - 80_000_000L
        val windowEnd = releaseTimeNs - 40_000_000L

        var sumX = 0f
        var sumY = 0f
        var count = 0

        for (i in 0 until sampleCount) {
            val idx = (writeIndex - 1 - i + bufferCapacity) % bufferCapacity
            val sample = sampleBuffer[idx] ?: continue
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

        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        SensorManager.getOrientation(rotationMatrix, orientationAngles)

        val pitch = orientationAngles[1]
        val roll = orientationAngles[2]

        if (needsRecalibration) {
            basePitchRad = pitch
            baseRollRad = roll
            needsRecalibration = false
            return
        }

        val deltaRoll = wrapAngleRad(roll - baseRollRad)
        val deltaPitch = wrapAngleRad(pitch - basePitchRad)

        // Inclinaison confortable (~18° pour atteindre le bord de la cible à sensibilité 1.0)
        val fullScaleRad = (PI / 10.0).toFloat() / sensitivity.coerceIn(0.5f, 2.0f)
        val rawX = (deltaRoll / fullScaleRad).coerceIn(-1.18f, 1.18f)
        val rawY = (deltaPitch / fullScaleRad).coerceIn(-1.18f, 1.18f)

        // Filtre passe-bas doux
        val alpha = 0.28f
        filteredX += alpha * (rawX - filteredX)
        filteredY += alpha * (rawY - filteredY)

        val nowNs = event.timestamp.takeIf { it > 0L } ?: SystemClock.elapsedRealtimeNanos()
        sampleBuffer[writeIndex] = TimestampedSample(nowNs, filteredX, filteredY)
        writeIndex = (writeIndex + 1) % bufferCapacity
        if (sampleCount < bufferCapacity) sampleCount++

        _aimPoint.value = AimPoint(filteredX, filteredY)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun wrapAngleRad(angle: Float): Float {
        var result = angle
        while (result > PI) result -= (2.0 * PI).toFloat()
        while (result < -PI) result += (2.0 * PI).toFloat()
        return result
    }
}
