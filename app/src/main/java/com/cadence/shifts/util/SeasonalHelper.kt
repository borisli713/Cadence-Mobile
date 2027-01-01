package com.cadence.shifts.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.shifts.R
import com.cadence.shifts.widget.CadenceWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SeasonalThemeMode(
    val key: String,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int
) {
    OFF(
        key = "off",
        labelRes = R.string.seasonal_mode_off,
        descriptionRes = R.string.seasonal_mode_off_subtitle
    ),
    CHRISTMAS(
        key = "christmas",
        labelRes = R.string.seasonal_mode_christmas,
        descriptionRes = R.string.seasonal_mode_christmas_subtitle
    ),
    NEW_YEAR(
        key = "new_year",
        labelRes = R.string.seasonal_mode_new_year,
        descriptionRes = R.string.seasonal_mode_new_year_subtitle
    );

    companion object {
        fun fromKey(rawKey: String?): SeasonalThemeMode {
            val clean = rawKey?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: OFF
        }
    }
}

/**
 * Controls optional seasonal UI styles persisted in SharedPreferences.
 * When unset, defaults to CHRISTMAS before 2026-12-26 00:00:00 GMT+8 and OFF afterwards.
 * Any explicit choice made by the user in Settings (Off, Christmas, or New Year) is always honored.
 */
object SeasonalHelper {
    const val CUTOFF_EPOCH_MS: Long = 1_798_214_400_000L
    private const val MAX_DELAY_CHUNK_MS: Long = 6L * 60L * 60L * 1000L
    private const val PREFS_NAME = "cadence_seasonal_prefs"
    private const val KEY_SEASONAL_MODE = "seasonal_mode"

    private val _seasonalModeFlow = MutableStateFlow(resolveDefaultMode())
    val seasonalModeFlow: StateFlow<SeasonalThemeMode> = _seasonalModeFlow.asStateFlow()

    @Volatile
    private var initialized = false

    fun isActive(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        nowEpochMs < CUTOFF_EPOCH_MS

    fun resolveDefaultMode(nowEpochMs: Long = System.currentTimeMillis()): SeasonalThemeMode =
        if (isActive(nowEpochMs)) SeasonalThemeMode.CHRISTMAS else SeasonalThemeMode.OFF

    fun remainingMillis(nowEpochMs: Long = System.currentTimeMillis()): Long =
        (CUTOFF_EPOCH_MS - nowEpochMs).coerceAtLeast(0L)

    fun nextSleepChunkMillis(nowEpochMs: Long = System.currentTimeMillis()): Long {
        val remaining = remainingMillis(nowEpochMs)
        return remaining.coerceAtMost(MAX_DELAY_CHUNK_MS)
    }

    fun getSelectedMode(context: Context): SeasonalThemeMode {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SEASONAL_MODE, null)
        val resolved = if (raw.isNullOrBlank()) {
            resolveDefaultMode()
        } else {
            SeasonalThemeMode.fromKey(raw)
        }
        _seasonalModeFlow.value = resolved
        initialized = true
        return resolved
    }

    fun ensureLoaded(context: Context): SeasonalThemeMode {
        return if (initialized) {
            _seasonalModeFlow.value
        } else {
            getSelectedMode(context)
        }
    }

    fun setMode(context: Context, mode: SeasonalThemeMode) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SEASONAL_MODE, mode.key)
            .commit()
        _seasonalModeFlow.value = mode
        initialized = true
        CadenceWidgetUpdater.updateAllAsync(context.applicationContext)
    }
}

/**
 * Observes the currently active seasonal style live across Compose screens.
 */
@Composable
fun rememberSeasonalMode(): SeasonalThemeMode {
    val mode by SeasonalHelper.seasonalModeFlow.collectAsStateWithLifecycle()
    return mode
}

/**
 * Backwards-compatible helper returning true whenever a seasonal visual mode is active.
 */
@Composable
fun rememberSeasonalActive(): Boolean = rememberSeasonalMode() != SeasonalThemeMode.OFF
