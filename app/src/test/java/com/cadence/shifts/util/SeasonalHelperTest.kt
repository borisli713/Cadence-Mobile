package com.cadence.shifts.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class SeasonalHelperTest {

    private val gmtPlus8 = ZoneOffset.ofHours(8)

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
    fun remainingMillis_andSleepChunk_clampSafely() {
        assertEquals(500L, SeasonalHelper.remainingMillis(SeasonalHelper.CUTOFF_EPOCH_MS - 500L))
        assertEquals(0L, SeasonalHelper.remainingMillis(SeasonalHelper.CUTOFF_EPOCH_MS))
        assertEquals(0L, SeasonalHelper.remainingMillis(SeasonalHelper.CUTOFF_EPOCH_MS + 10_000L))

        val hugeRemaining = SeasonalHelper.CUTOFF_EPOCH_MS - (30L * 24L * 3_600_000L)
        assertEquals(6L * 3_600_000L, SeasonalHelper.nextSleepChunkMillis(hugeRemaining))
        assertEquals(250L, SeasonalHelper.nextSleepChunkMillis(SeasonalHelper.CUTOFF_EPOCH_MS - 250L))
    }
}
