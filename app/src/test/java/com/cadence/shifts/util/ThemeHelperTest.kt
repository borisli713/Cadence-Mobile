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

@RunWith(AndroidJUnit4::class)
class ThemeHelperTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("cadence_theme_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun appThemeMode_fromKey_parsesValidAndFallsBackToSystem() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromKey("system"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromKey("  LIGHT "))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromKey("Dark"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromKey(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromKey(""))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromKey("sepia"))
    }

    @Test
    fun getSelectedThemeMode_defaultsToSystemWhenUnset() {
        val loaded = ThemeHelper.getSelectedThemeMode(context)
        assertEquals(AppThemeMode.SYSTEM, loaded)
        assertEquals(AppThemeMode.SYSTEM, ThemeHelper.themeModeFlow.value)
    }

    @Test
    fun setThemeMode_persistsAcrossReadsAndUpdatesStateFlow() {
        ThemeHelper.setThemeMode(context, AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, ThemeHelper.themeModeFlow.value)
        assertEquals(AppThemeMode.DARK, ThemeHelper.getSelectedThemeMode(context))

        ThemeHelper.setThemeMode(context, AppThemeMode.LIGHT)
        assertEquals(AppThemeMode.LIGHT, ThemeHelper.themeModeFlow.value)
        assertEquals(AppThemeMode.LIGHT, ThemeHelper.getSelectedThemeMode(context))

        ThemeHelper.setThemeMode(context, AppThemeMode.SYSTEM)
        assertEquals(AppThemeMode.SYSTEM, ThemeHelper.themeModeFlow.value)
        assertEquals(AppThemeMode.SYSTEM, ThemeHelper.getSelectedThemeMode(context))
    }

    @Test
    fun resolveIsDark_respectsExplicitAndSystemAutoModes() {
        assertFalse(ThemeHelper.resolveIsDark(AppThemeMode.SYSTEM, isSystemDark = false))
        assertTrue(ThemeHelper.resolveIsDark(AppThemeMode.SYSTEM, isSystemDark = true))

        assertFalse(ThemeHelper.resolveIsDark(AppThemeMode.LIGHT, isSystemDark = false))
        assertFalse(ThemeHelper.resolveIsDark(AppThemeMode.LIGHT, isSystemDark = true))

        assertTrue(ThemeHelper.resolveIsDark(AppThemeMode.DARK, isSystemDark = false))
        assertTrue(ThemeHelper.resolveIsDark(AppThemeMode.DARK, isSystemDark = true))
    }
}
