package fr.antoinehory.greenbeedarts.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.sin
import kotlin.random.Random

/**
 * Textures procédurales légères générées une seule fois et mises en cache
 * (0 allocation par frame, basse luminance OLED).
 */
object PubTextures {

    @Volatile
    private var woodGrainCache: ImageBitmap? = null

    @Volatile
    private var chalkDustCache: ImageBitmap? = null

    @Volatile
    private var sisalGrainCache: ImageBitmap? = null

    @Volatile
    private var brushedBrassCache: ImageBitmap? = null

    /** Grain vertical d'acajou/noyer subtil à superposer en alpha léger. */
    fun woodGrain(): ImageBitmap = woodGrainCache ?: synchronized(this) {
        woodGrainCache ?: buildWoodGrain().also { woodGrainCache = it }
    }

    /** Poussière de craie micro-texturée pour les ardoises de score. */
    fun chalkDust(): ImageBitmap = chalkDustCache ?: synchronized(this) {
        chalkDustCache ?: buildChalkDust().also { chalkDustCache = it }
    }

    /** Grain fin de fibre de sisal pour la cible de fléchettes. */
    fun sisalGrain(): ImageBitmap = sisalGrainCache ?: synchronized(this) {
        sisalGrainCache ?: buildSisalGrain().also { sisalGrainCache = it }
    }

    /** Micro-stries horizontales de laiton brossé pour la plaque Beenness. */
    fun brushedBrass(): ImageBitmap = brushedBrassCache ?: synchronized(this) {
        brushedBrassCache ?: buildBrushedBrass().also { brushedBrassCache = it }
    }

    private fun buildWoodGrain(w: Int = 160, h: Int = 256): ImageBitmap {
        val pixels = IntArray(w * h)
        val rng = Random(4201)
        val stripeOffsets = FloatArray(w) { rng.nextFloat() * 6.283f }
        for (y in 0 until h) {
            val wy = y * 0.045f
            for (x in 0 until w) {
                val wave = sin(x * 0.24f + sin(wy * 0.7f + stripeOffsets[x]) * 1.4f)
                val fine = (rng.nextFloat() - 0.5f) * 0.25f
                val intensity = ((wave * 0.5f + 0.5f) * 0.65f + fine).coerceIn(0f, 1f)
                val alpha = (intensity * 40f).toInt().coerceIn(0, 48)
                val warm = if (wave > 0f) 0x008A5A32 else 0x00120A05
                pixels[y * w + x] = (alpha shl 24) or warm
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    private fun buildChalkDust(w: Int = 128, h: Int = 128): ImageBitmap {
        val pixels = IntArray(w * h)
        val rng = Random(1800)
        for (y in 0 until h) {
            val streak = (sin(y * 0.14f) * 0.5f + 0.5f)
            for (x in 0 until w) {
                val dust = rng.nextFloat()
                val smudge = if (dust > 0.72f) (dust - 0.72f) * 3.0f else 0f
                val wipe = (sin(x * 0.09f + y * 0.05f) * 0.5f + 0.5f) * 0.18f
                val alpha = (((smudge * 0.6f) + (streak * 0.15f) + wipe) * 28f).toInt().coerceIn(0, 30)
                pixels[y * w + x] = (alpha shl 24) or 0x00EAE2CE
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    private fun buildSisalGrain(w: Int = 160, h: Int = 160): ImageBitmap {
        val pixels = IntArray(w * h)
        val rng = Random(5010)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val dot = rng.nextFloat()
                val alpha = if (dot > 0.52f) ((dot - 0.52f) * 48f).toInt().coerceIn(0, 26) else 0
                val tint = if (dot > 0.78f) 0x00F0E6CC else 0x00080A08
                pixels[y * w + x] = (alpha shl 24) or tint
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    private fun buildBrushedBrass(w: Int = 160, h: Int = 96): ImageBitmap {
        val pixels = IntArray(w * h)
        val rng = Random(1620)
        for (y in 0 until h) {
            val rowTone = rng.nextFloat()
            val alpha = (rowTone * 28f).toInt().coerceIn(0, 28)
            val tint = if (rowTone > 0.5f) 0x00F5DDA0 else 0x003D2A0B
            for (x in 0 until w) {
                val j = if (rng.nextFloat() > 0.85f) 6 else 0
                pixels[y * w + x] = ((alpha + j).coerceIn(0, 36) shl 24) or tint
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
}
