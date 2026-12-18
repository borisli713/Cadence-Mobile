package com.cadence.shifts.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * Controls time-gated seasonal UI elements.
 * Automatically disables at 2026-12-26 00:00:00 GMT+8 (2026-12-25T16:00:00Z).
 */
object SeasonalHelper {
    const val CUTOFF_EPOCH_MS: Long = 1_798_214_400_000L
    private const val MAX_DELAY_CHUNK_MS: Long = 6L * 60L * 60L * 1000L

    fun isActive(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        nowEpochMs < CUTOFF_EPOCH_MS

    fun remainingMillis(nowEpochMs: Long = System.currentTimeMillis()): Long =
        (CUTOFF_EPOCH_MS - nowEpochMs).coerceAtLeast(0L)

    fun nextSleepChunkMillis(nowEpochMs: Long = System.currentTimeMillis()): Long {
        val remaining = remainingMillis(nowEpochMs)
        return remaining.coerceAtMost(MAX_DELAY_CHUNK_MS)
    }
}

/**
 * Returns whether seasonal visuals should be displayed right now, and automatically
 * transitions to false once 2026-12-26 00:00:00 GMT+8 is reached even if the app stays open.
 */
@Composable
fun rememberSeasonalActive(): Boolean {
    var active by remember { mutableStateOf(SeasonalHelper.isActive()) }

    LaunchedEffect(active) {
        while (active) {
            val remaining = SeasonalHelper.remainingMillis()
            if (remaining <= 0L) {
                active = false
                break
            }
            delay(SeasonalHelper.nextSleepChunkMillis())
            if (!SeasonalHelper.isActive()) {
                active = false
                break
            }
        }
    }

    return active
}
