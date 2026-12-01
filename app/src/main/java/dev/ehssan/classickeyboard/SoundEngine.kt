package dev.ehssan.classickeyboard

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlin.random.Random

/**
 * Loads the synthesized typewriter sound effects once and plays them
 * with tiny pitch/volume randomization so repeated key taps don't
 * sound robotically identical, like a real mechanical action.
 */
class SoundEngine(context: Context) {

    private val appCtx = context.applicationContext
    private var pool: SoundPool? = null
    private var idClick = IntArray(0)
    private var idSpace = -1
    private var idBackspace = -1
    private var idShift = -1
    private var idReturn = -1
    private var loaded = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()
        pool = p
        idClick = intArrayOf(
            p.load(appCtx, R.raw.key_click_0, 1),
            p.load(appCtx, R.raw.key_click_1, 1),
            p.load(appCtx, R.raw.key_click_2, 1),
        )
        idSpace = p.load(appCtx, R.raw.space_bar, 1)
        idBackspace = p.load(appCtx, R.raw.backspace, 1)
        idShift = p.load(appCtx, R.raw.shift_toggle, 1)
        idReturn = p.load(appCtx, R.raw.return_combo, 1)
        p.setOnLoadCompleteListener { _, _, _ -> loaded = true }
    }

    private fun enabled(): Boolean = Cfg.soundEnabled(appCtx) && loaded

    private fun vol(): Float = Cfg.volume(appCtx).coerceIn(0f, 1f)

    fun playKey() {
        if (!enabled()) return
        val p = pool ?: return
        val id = idClick[Random.nextInt(idClick.size)]
        val rate = 0.94f + Random.nextFloat() * 0.14f
        val v = vol()
        p.play(id, v, v, 1, 0, rate)
    }

    fun playSpace() {
        if (!enabled()) return
        val p = pool ?: return
        val v = vol()
        p.play(idSpace, v, v, 1, 0, 0.97f + Random.nextFloat() * 0.06f)
    }

    fun playBackspace() {
        if (!enabled()) return
        val p = pool ?: return
        val v = vol()
        p.play(idBackspace, v, v, 1, 0, 0.95f + Random.nextFloat() * 0.1f)
    }

    fun playShift() {
        if (!enabled()) return
        val p = pool ?: return
        val v = vol()
        p.play(idShift, v, v, 1, 0, 1f)
    }

    fun playReturn() {
        if (!enabled()) return
        val p = pool ?: return
        val v = vol()
        p.play(idReturn, v, v, 1, 0, 1f)
    }

    fun release() {
        pool?.release()
        pool = null
    }
}
