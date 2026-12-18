package fr.antoinehory.greenbeedarts.data.audio

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Signatures haptiques différenciées par événement de fléchettes.
 * S'adapte automatiquement aux APIs 29–37 sans permission supplémentaire
 * (Android requiert VIBRATE dans le Manifest).
 */
class PubHaptics(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile
    var enabled: Boolean = true

    private var lastPullTickMs: Long = 0L

    /**
     * Micro-impulsion feutrée au poser du pouce sur la jauge (auto-calibration gyroscope).
     */
    fun triggerPullEngage() {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
            ) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.20f)
                    .compose()
                v.vibrate(effect)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
            ) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.16f)
                    .compose()
                v.vibrate(effect)
            } else {
                v.vibrate(VibrationEffect.createOneShot(5L, 28))
            }
        }
    }

    /**
     * Retour haptique très légèrement incrémentiel lors de la traction de la fléchette :
     * - grain ultra-fin et progressif pendant le remplissage de la pinte,
     * - léger cran net à l'entrée dans la zone optimale (pinte pleine),
     * - frémissement doux si la mousse déborde au-delà de l'optimum.
     */
    fun triggerPullIncrement(
        power01: Float,
        enteredSweetSpot: Boolean,
        isOverflowing: Boolean,
    ) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        val now = SystemClock.elapsedRealtime()
        val minIntervalMs = if (enteredSweetSpot) 18L else 28L
        if (now - lastPullTickMs < minIntervalMs) return
        lastPullTickMs = now

        val clamped = power01.coerceIn(0f, 1f)
        runCatching {
            if (enteredSweetSpot) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
                ) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.36f)
                        .compose()
                    v.vibrate(effect)
                } else {
                    v.vibrate(VibrationEffect.createOneShot(8L, 82))
                }
                return
            }

            val scale = if (isOverflowing) {
                0.32f
            } else {
                (0.10f + 0.18f * clamped).coerceIn(0.10f, 0.28f)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
            ) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, scale)
                    .compose()
                v.vibrate(effect)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
            ) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (scale * 0.85f).coerceIn(0.08f, 0.26f))
                    .compose()
                v.vibrate(effect)
            } else {
                val amp = (18 + (clamped * 32f).toInt()).coerceIn(16, 56)
                v.vibrate(VibrationEffect.createOneShot(5L, amp))
            }
        }
    }

    fun trigger(event: PubSoundEvent) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        runCatching {
            val effect = when (event) {
                PubSoundEvent.SISAL_HIT -> VibrationEffect.createOneShot(22, 130)
                PubSoundEvent.BULL_HIT -> VibrationEffect.createWaveform(longArrayOf(0, 26, 35, 42), intArrayOf(0, 175, 0, 235), -1)
                PubSoundEvent.WIRE_BOUNCE -> VibrationEffect.createWaveform(longArrayOf(0, 16, 28, 16), intArrayOf(0, 200, 0, 160), -1)
                PubSoundEvent.ROBIN_HOOD -> VibrationEffect.createWaveform(longArrayOf(0, 50, 40, 35), intArrayOf(0, 255, 0, 210), -1)
                PubSoundEvent.BEENNESS_POUR -> VibrationEffect.createOneShot(16, 105)
                PubSoundEvent.PUB_BELL -> VibrationEffect.createWaveform(longArrayOf(0, 30, 50, 40), intArrayOf(0, 160, 0, 200), -1)
                PubSoundEvent.SCORE_180,
                PubSoundEvent.CHECKOUT_FANFARE,
                PubSoundEvent.SHANGHAI_FANFARE,
                -> VibrationEffect.createWaveform(
                    longArrayOf(0, 30, 30, 38, 30, 62),
                    intArrayOf(0, 160, 0, 210, 0, 255),
                    -1,
                )
                PubSoundEvent.UI_COASTER_TAP -> VibrationEffect.createOneShot(12, 70)
                PubSoundEvent.UNDO_TICK -> VibrationEffect.createOneShot(14, 95)
            }
            v.vibrate(effect)
        }
    }
}
