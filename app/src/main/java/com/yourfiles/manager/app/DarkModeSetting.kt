package com.yourfiles.manager.app

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf

/**
 * User's dark-mode preference.
 */
enum class DarkModePref { LIGHT, DARK, SYSTEM }

/**
 * Centralised dark mode preference holder.
 *
 * Supports Light / Dark / Follow system. The resolved value is used by
 * [com.yourfiles.manager.app.uim3.theme.AppTheme]; reading [resolve] inside
 * a Composable keeps system-theme changes reactive.
 */
object DarkModeSetting {

    private const val PREFS_NAME = "yourfiles_settings"
    private const val KEY_DARK_MODE = "dark_mode" // legacy boolean
    private const val KEY_DARK_MODE_MODE = "dark_mode_mode" // tri-state

    /** Current preference. Read via [resolve] in Composables. */
    val mode = mutableStateOf(DarkModePref.LIGHT)

    /** Load the persisted value from SharedPreferences. Call once at app start. */
    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // Migrate legacy boolean (null when tri-state never written).
        val legacy = if (prefs.contains(KEY_DARK_MODE)) {
            prefs.getBoolean(KEY_DARK_MODE, false)
        } else null
        val stored = prefs.getString(KEY_DARK_MODE_MODE, null)
        mode.value = when {
            stored != null -> runCatching { DarkModePref.valueOf(stored) }.getOrDefault(DarkModePref.LIGHT)
            legacy != null -> if (legacy) DarkModePref.DARK else DarkModePref.LIGHT
            else -> DarkModePref.SYSTEM
        }
    }

    /** Change the preference and persist it. */
    fun setMode(context: Context, next: DarkModePref) {
        mode.value = next
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DARK_MODE_MODE, next.name)
            .remove(KEY_DARK_MODE) // migrated into the tri-state key
            .apply()
    }

    /** Resolved dark-theme flag, reactive to system changes while in SYSTEM mode. */
    @Composable
    fun resolve(): Boolean = when (mode.value) {
        DarkModePref.LIGHT -> false
        DarkModePref.DARK -> true
        DarkModePref.SYSTEM -> isSystemInDarkTheme()
    }

    /** Resolved dark-theme flag for non-composable contexts (window setup). */
    fun resolveStatic(systemDark: Boolean): Boolean = when (mode.value) {
        DarkModePref.LIGHT -> false
        DarkModePref.DARK -> true
        DarkModePref.SYSTEM -> systemDark
    }
}
