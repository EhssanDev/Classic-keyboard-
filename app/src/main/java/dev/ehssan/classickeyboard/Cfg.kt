package dev.ehssan.classickeyboard

import android.content.Context
import android.content.SharedPreferences

object Cfg {
    private const val PREFS = "ck_prefs"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_VOLUME = "sound_volume"
    private const val KEY_HAPTIC = "haptic_enabled"
    private const val KEY_SAVE_HISTORY = "save_clip_history"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun soundEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SOUND, true)
    fun setSoundEnabled(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_SOUND, v).apply()

    /** 0f..1f */
    fun volume(ctx: Context): Float = prefs(ctx).getFloat(KEY_VOLUME, 0.85f)
    fun setVolume(ctx: Context, v: Float) = prefs(ctx).edit().putFloat(KEY_VOLUME, v).apply()

    fun hapticEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_HAPTIC, true)
    fun setHapticEnabled(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_HAPTIC, v).apply()

    fun saveClipHistory(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SAVE_HISTORY, true)
    fun setSaveClipHistory(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_SAVE_HISTORY, v).apply()
}
