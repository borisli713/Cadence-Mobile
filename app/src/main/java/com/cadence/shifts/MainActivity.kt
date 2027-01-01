package com.cadence.shifts

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.shifts.ui.CadenceApp
import com.cadence.shifts.ui.theme.CadenceTheme
import com.cadence.shifts.util.LocaleHelper
import com.cadence.shifts.util.NotificationHelper
import com.cadence.shifts.util.SeasonalHelper
import com.cadence.shifts.util.ThemeHelper

class MainActivity : ComponentActivity() {
    private var requestedTabRoute by mutableStateOf<String?>(null)
    private var requestedWidgetAction by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        LocaleHelper.syncRuntimeLocale(this)
        ThemeHelper.ensureLoaded(this)
        SeasonalHelper.ensureLoaded(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeIntentExtras(intent)
        setContent {
            val themeMode by ThemeHelper.themeModeFlow.collectAsStateWithLifecycle()
            val isDark = ThemeHelper.resolveIsDark(
                mode = themeMode,
                isSystemDark = isSystemInDarkTheme()
            )
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }
            CadenceTheme(darkTheme = isDark) {
                CadenceApp(
                    requestedTabRoute = requestedTabRoute,
                    onConsumedRequestedTab = { requestedTabRoute = null },
                    requestedWidgetAction = requestedWidgetAction,
                    onConsumedRequestedWidgetAction = { requestedWidgetAction = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntentExtras(intent)
    }

    private fun consumeIntentExtras(intent: Intent?) {
        intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB)?.let { route ->
            requestedTabRoute = route
        }
        intent?.getStringExtra(NotificationHelper.EXTRA_WIDGET_ACTION)?.let { action ->
            requestedWidgetAction = action
        }
    }
}
