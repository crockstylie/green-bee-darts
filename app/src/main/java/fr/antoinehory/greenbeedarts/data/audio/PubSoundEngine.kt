package fr.antoinehory.greenbeedarts.data.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Événements sonores synthétisés du Pub Green Bee Darts. */
enum class PubSoundEvent {
    SISAL_HIT,
    BULL_HIT,
    WIRE_BOUNCE,
    ROBIN_HOOD,
    BEENNESS_POUR,
    PUB_BELL,
    SCORE_180,
    CHECKOUT_FANFARE,
    SHANGHAI_FANFARE,
    UI_COASTER_TAP,
    UNDO_TICK,
}

/**
 * Moteur de synthèse audio PCM 16-bit Kotlin pur (`AudioTrack.MODE_STATIC`, ADR-008).
 * - Zéro fichier MP3/OGG lourd.
 * - Pré-génération asynchrone sur `Dispatchers.Default` (zéro blocage UI).
 * - Respecte le mode silencieux système (`AudioManager.RINGER_MODE_NORMAL`).
 */
class PubSoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 22_050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val buffers = ConcurrentHashMap<PubSoundEvent, ShortArray>()

    @Volatile
    private var prewarmed = false

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var hapticOnlyPubMode: Boolean = false

    @Volatile
    var volume: Float = 0.85f

    private val activeTracks = mutableListOf<AudioTrack>()

    /** Pré-génère tous les buffers PCM en tâche de fond pour une latence < 15 ms. */
    fun prewarm() {
        if (prewarmed) return
        prewarmed = true
        scope.launch {
            PubSoundEvent.entries.forEach { event ->
                buffers.computeIfAbsent(event) { synthesize(it) }
            }
        }
    }

    /** Joue un son synthétisé si l'audio est actif et le téléphone non silencieux. */
    fun play(event: PubSoundEvent, volumeScale: Float = 1f) {
        if (!enabled || hapticOnlyPubMode || volume <= 0.01f) return
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return

        val finalVolume = (volume * volumeScale).coerceIn(0f, 1f)
        scope.launch {
            val pcm = buffers.getOrPut(event) { synthesize(event) }
            playPcmStatic(pcm, finalVolume)
        }
    }

    fun release() {
        synchronized(activeTracks) {
            activeTracks.forEach { track ->
                runCatching {
                    track.stop()
                    track.release()
                }
            }
            activeTracks.clear()
        }
    }

    private fun playPcmStatic(pcm: ShortArray, vol: Float) {
        val byteCount = pcm.size * 2
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(byteCount)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return

        runCatching {
            track.write(pcm, 0, pcm.size)
            track.setVolume(vol)
            synchronized(activeTracks) {
                // Nettoie les pistes déjà terminées
                activeTracks.removeAll { existing ->
                    if (existing.playState == AudioTrack.PLAYSTATE_STOPPED && existing.playbackHeadPosition > 0) {
                        runCatching { existing.release() }
                        true
                    } else {
                        false
                    }
                }
                while (activeTracks.size >= 6) {
                    val oldest = activeTracks.removeAt(0)
                    runCatching {
                        oldest.stop()
                        oldest.release()
                    }
                }
                activeTracks.add(track)
            }
            track.play()
        }.onFailure {
            runCatching { track.release() }
        }
    }

    private fun synthesize(event: PubSoundEvent): ShortArray = when (event) {
        PubSoundEvent.SISAL_HIT -> makeSisalThump(freq = 128.0, durationMs = 78, noiseAmt = 0.42, gain = 0.85)
        PubSoundEvent.BULL_HIT -> makeBullPop()
        PubSoundEvent.WIRE_BOUNCE -> makeWirePing()
        PubSoundEvent.ROBIN_HOOD -> makeRobinHoodClack()
        PubSoundEvent.BEENNESS_POUR -> makeBeennessPour()
        PubSoundEvent.PUB_BELL -> makePubBell()
        PubSoundEvent.SCORE_180 -> makeFanfare(doubleArrayOf(392.0, 493.88, 587.33, 783.99), noteMs = 92)
        PubSoundEvent.CHECKOUT_FANFARE -> makeFanfare(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), noteMs = 110)
        PubSoundEvent.SHANGHAI_FANFARE -> makeFanfare(doubleArrayOf(440.0, 554.37, 659.25, 880.0, 1108.73), noteMs = 88)
        PubSoundEvent.UI_COASTER_TAP -> makeSisalThump(freq = 210.0, durationMs = 42, noiseAmt = 0.18, gain = 0.48)
        PubSoundEvent.UNDO_TICK -> makeTone(startFreq = 460.0, endFreq = 310.0, durationMs = 55, decay = 28.0, gain = 0.42)
    }

    private fun makeSisalThump(
        freq: Double,
        durationMs: Int,
        noiseAmt: Double,
        gain: Double,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(freq.toInt() + durationMs)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * (1000.0 / durationMs) * 4.2)
            val instFreq = freq * (1.0 + 0.55 * exp(-t * 55.0))
            phase += 2.0 * PI * instFreq / sampleRate
            val body = sin(phase)
            val fiber = (rng.nextDouble() * 2.0 - 1.0) * noiseAmt * exp(-t * 68.0)
            out[i] = ((body * (1.0 - noiseAmt) + fiber) * env * gain * Short.MAX_VALUE)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun makeBullPop(): ShortArray {
        val thump = makeSisalThump(freq = 148.0, durationMs = 95, noiseAmt = 0.30, gain = 0.80)
        val ping = makeTone(startFreq = 784.0, endFreq = 784.0, durationMs = 150, decay = 18.0, gain = 0.34)
        return mix(thump, ping)
    }

    private fun makeWirePing(): ShortArray {
        val count = (sampleRate * 190) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 19.0)
            val s = 0.55 * sin(2.0 * PI * 1840.0 * t) +
                0.30 * sin(2.0 * PI * 2760.0 * t) +
                0.15 * sin(2.0 * PI * 4120.0 * t)
            out[i] = (s * env * 0.62 * Short.MAX_VALUE)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun makeRobinHoodClack(): ShortArray {
        val a = makeTone(startFreq = 980.0, endFreq = 640.0, durationMs = 85, decay = 32.0, gain = 0.65)
        val b = makeTone(startFreq = 1640.0, endFreq = 1120.0, durationMs = 140, decay = 20.0, gain = 0.50)
        return concat(a, b, gapMs = 28)
    }

    private fun makeBeennessPour(): ShortArray {
        val count = (sampleRate * 260) / 1000
        val out = ShortArray(count)
        val rng = Random(1759)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = sin(PI * (i.toDouble() / count)) * exp(-t * 2.2)
            // Bruit filtré doux façon mousse crémeuse + tintement verre discret
            val raw = rng.nextDouble() * 2.0 - 1.0
            prev = prev * 0.72 + raw * 0.28
            val glass = if (t < 0.09) sin(2.0 * PI * 1568.0 * t) * exp(-t * 36.0) * 0.28 else 0.0
            out[i] = ((prev * 0.35 + glass) * env * 0.72 * Short.MAX_VALUE)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun makePubBell(): ShortArray {
        val count = (sampleRate * 540) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 5.8)
            val s = 0.52 * sin(2.0 * PI * 1046.5 * t) +
                0.28 * sin(2.0 * PI * 2093.0 * t) +
                0.20 * sin(2.0 * PI * 3136.0 * t)
            out[i] = (s * env * 0.56 * Short.MAX_VALUE)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun makeFanfare(notes: DoubleArray, noteMs: Int): ShortArray {
        val gap = (sampleRate * 12) / 1000
        val noteSamples = (sampleRate * noteMs) / 1000
        val out = ShortArray(notes.size * (noteSamples + gap) + (sampleRate * 180) / 1000)
        var cursor = 0
        notes.forEachIndexed { idx, freq ->
            val len = if (idx == notes.lastIndex) noteSamples + (sampleRate * 180) / 1000 else noteSamples
            for (i in 0 until len) {
                val t = i.toDouble() / sampleRate
                val attack = (i / 110.0).coerceAtMost(1.0)
                val decay = exp(-t * (if (idx == notes.lastIndex) 5.5 else 11.0))
                val s = 0.68 * sin(2.0 * PI * freq * t) + 0.32 * sin(2.0 * PI * freq * 1.5 * t)
                val sampleIdx = cursor + i
                if (sampleIdx < out.size) {
                    val mixed = out[sampleIdx] + (s * attack * decay * 0.52 * Short.MAX_VALUE).toInt()
                    out[sampleIdx] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            cursor += noteSamples + gap
        }
        return out
    }

    private fun makeTone(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        decay: Double,
        gain: Double,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val frac = i.toDouble() / count
            val f = startFreq + (endFreq - startFreq) * frac
            phase += 2.0 * PI * f / sampleRate
            val env = exp(-t * decay)
            out[i] = (sin(phase) * env * gain * Short.MAX_VALUE)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun mix(a: ShortArray, b: ShortArray): ShortArray {
        val out = ShortArray(maxOf(a.size, b.size))
        for (i in out.indices) {
            val sum = (if (i < a.size) a[i].toInt() else 0) + (if (i < b.size) b[i].toInt() else 0)
            out[i] = sum.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun concat(a: ShortArray, b: ShortArray, gapMs: Int): ShortArray {
        val gap = (sampleRate * gapMs) / 1000
        val out = ShortArray(a.size + gap + b.size)
        a.copyInto(out, 0)
        b.copyInto(out, a.size + gap)
        return out
    }
}
