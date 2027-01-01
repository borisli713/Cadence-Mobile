package com.cadence.shifts.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneOffset
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class SeasonalHelperTest {

    private val gmtPlus8 = ZoneOffset.ofHours(8)
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("cadence_seasonal_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun cutoffEpoch_matchesDec26_2026_midnightGmtPlus8() {
        val expected = ZonedDateTime.of(2026, 12, 26, 0, 0, 0, 0, gmtPlus8)
            .toInstant()
            .toEpochMilli()
        assertEquals(expected, SeasonalHelper.CUTOFF_EPOCH_MS)
    }

    @Test
    fun isActive_trueBeforeCutoff_falseAtAndAfterCutoff() {
        val oneHourBefore = SeasonalHelper.CUTOFF_EPOCH_MS - 3_600_000L
        val oneMsBefore = SeasonalHelper.CUTOFF_EPOCH_MS - 1L
        val exactCutoff = SeasonalHelper.CUTOFF_EPOCH_MS
        val oneSecondAfter = SeasonalHelper.CUTOFF_EPOCH_MS + 1_000L

        assertTrue(SeasonalHelper.isActive(oneHourBefore))
        assertTrue(SeasonalHelper.isActive(oneMsBefore))
        assertFalse(SeasonalHelper.isActive(exactCutoff))
        assertFalse(SeasonalHelper.isActive(oneSecondAfter))
    }

    @Test
    fun resolveDefaultMode_matchesCutoffSchedule() {
        assertEquals(SeasonalThemeMode.CHRISTMAS, SeasonalHelper.resolveDefaultMode(SeasonalHelper.CUTOFF_EPOCH_MS - 1L))
        assertEquals(SeasonalThemeMode.OFF, SeasonalHelper.resolveDefaultMode(SeasonalHelper.CUTOFF_EPOCH_MS))
        assertEquals(SeasonalThemeMode.OFF, SeasonalHelper.resolveDefaultMode(SeasonalHelper.CUTOFF_EPOCH_MS + 86_400_000L))
    }

    @Test
    fun seasonalThemeMode_fromKey_parsesValidAndFallsBackToOff() {
        assertEquals(SeasonalThemeMode.OFF, SeasonalThemeMode.fromKey("off"))
        assertEquals(SeasonalThemeMode.CHRISTMAS, SeasonalThemeMode.fromKey("  CHRISTMAS "))
        assertEquals(SeasonalThemeMode.NEW_YEAR, SeasonalThemeMode.fromKey("New_Year"))
        assertEquals(SeasonalThemeMode.OFF, SeasonalThemeMode.fromKey(null))
        assertEquals(SeasonalThemeMode.OFF, SeasonalThemeMode.fromKey(""))
        assertEquals(SeasonalThemeMode.OFF, SeasonalThemeMode.fromKey("halloween"))
    }

    @Test
    fun setMode_persistsExplicitSelectionRegardlessOfDate() {
        SeasonalHelper.setMode(context, SeasonalThemeMode.NEW_YEAR)
        assertEquals(SeasonalThemeMode.NEW_YEAR, SeasonalHelper.seasonalModeFlow.value)
        assertEquals(SeasonalThemeMode.NEW_YEAR, SeasonalHelper.getSelectedMode(context))

        SeasonalHelper.setMode(context, SeasonalThemeMode.CHRISTMAS)
        assertEquals(SeasonalThemeMode.CHRISTMAS, SeasonalHelper.seasonalModeFlow.value)
        assertEquals(SeasonalThemeMode.CHRISTMAS, SeasonalHelper.getSelectedMode(context))

        SeasonalHelper.setMode(context, SeasonalThemeMode.OFF)
        assertEquals(SeasonalThemeMode.OFF, SeasonalHelper.seasonalModeFlow.value)
        assertEquals(SeasonalThemeMode.OFF, SeasonalHelper.getSelectedMode(context))
    }

    @Test
    fun remainingMillis_andSleepChunk_clampSafely() {
        assertEquals(500L, SeasonalHelper.remainingMillis(SeasonalHelper.CUTOFF_EPOCH_MS - 500L))
        assertEquals(0L, SeasonalHelper.remainingMillis(SeasonalHelper.CUTOFF_EPOCH_MS))
        assertEquals(0L, SeasonalHelper.remainingMillis(SeasonalHelper.CUTOFF_EPOCH_MS + 10_000L))

        val hugeRemaining = SeasonalHelper.CUTOFF_EPOCH_MS - (30L * 24L * 3_600_000L)
        assertEquals(6L * 3_600_000L, SeasonalHelper.nextSleepChunkMillis(hugeRemaining))
        assertEquals(250L, SeasonalHelper.nextSleepChunkMillis(SeasonalHelper.CUTOFF_EPOCH_MS - 250L))
    }
}
