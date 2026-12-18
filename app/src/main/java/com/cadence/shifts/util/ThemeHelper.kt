package com.cadence.shifts.util

import android.content.Context
import androidx.annotation.StringRes
import com.cadence.shifts.R
import com.cadence.shifts.widget.CadenceWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(
    val key: String,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int
) {
    SYSTEM(
        key = "system",
        labelRes = R.string.theme_system_default,
        descriptionRes = R.string.theme_system_subtitle
    ),
    LIGHT(
        key = "light",
        labelRes = R.string.theme_light,
        descriptionRes = R.string.theme_light_subtitle
    ),
    DARK(
        key = "dark",
        labelRes = R.string.theme_dark,
        descriptionRes = R.string.theme_dark_subtitle
    );

    companion object {
        fun fromKey(rawKey: String?): AppThemeMode {
            val clean = rawKey?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: SYSTEM
        }
    }
}

object ThemeHelper {
    private const val PREFS_NAME = "cadence_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"

    private val _themeModeFlow = MutableStateFlow(AppThemeMode.SYSTEM)
    val themeModeFlow: StateFlow<AppThemeMode> = _themeModeFlow.asStateFlow()

    @Volatile
    private var initialized = false

    fun getSelectedThemeMode(context: Context): AppThemeMode {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val resolved = AppThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.key))
        _themeModeFlow.value = resolved
        initialized = true
        return resolved
    }

    fun ensureLoaded(context: Context): AppThemeMode {
        return if (initialized) {
            _themeModeFlow.value
        } else {
            getSelectedThemeMode(context)
        }
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.key)
            .commit()
        _themeModeFlow.value = mode
        initialized = true
        CadenceWidgetUpdater.updateAllAsync(context.applicationContext)
    }

    fun resolveIsDark(mode: AppThemeMode, isSystemDark: Boolean): Boolean = when (mode) {
        AppThemeMode.SYSTEM -> isSystemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
}
