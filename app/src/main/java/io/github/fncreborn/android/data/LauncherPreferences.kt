package io.github.fncreborn.android.data

import android.content.Context

/**
 * UI & runtime preferences stored in SharedPreferences, matching the original
 * launcher ("ui" prefs) for FPS overlay, SDL audio driver, and one-time readback
 * default migration.
 */
object LauncherPreferences {
    private const val PREFS_UI = "ui"
    private const val KEY_SHOW_FPS = "show_fps"
    private const val KEY_AUDIO_DRIVER = "audio_driver"
    private const val KEY_READBACK_CAREFUL_DEFAULT = "readback_careful_default"

    fun showFps(context: Context): Boolean =
        context.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
            .getBoolean(KEY_SHOW_FPS, false)

    fun setShowFps(context: Context, show: Boolean) {
        context.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SHOW_FPS, show)
            .apply()
    }

    /** SDL's Android audio driver: "" for SDL's choice (AAudio) or "openslES". */
    fun audioDriver(context: Context): String =
        context.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
            .getString(KEY_AUDIO_DRIVER, "") ?: ""

    fun setAudioDriver(context: Context, driver: String) {
        context.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_AUDIO_DRIVER, driver)
            .apply()
    }

    fun isReadbackCarefulDefaultApplied(context: Context): Boolean =
        context.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
            .getBoolean(KEY_READBACK_CAREFUL_DEFAULT, false)

    fun markReadbackCarefulDefaultApplied(context: Context) {
        context.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_READBACK_CAREFUL_DEFAULT, true)
            .apply()
    }
}
