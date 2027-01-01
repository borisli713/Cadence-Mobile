package com.cadence.shifts.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.cadence.shifts.MainActivity
import com.cadence.shifts.R
import com.cadence.shifts.data.model.ShiftStatus
import com.cadence.shifts.domain.FairnessEngine
import com.cadence.shifts.ui.theme.Amber100
import com.cadence.shifts.ui.theme.Amber300
import com.cadence.shifts.ui.theme.Amber700
import com.cadence.shifts.ui.theme.Blue100
import com.cadence.shifts.ui.theme.Blue300
import com.cadence.shifts.ui.theme.Blue50
import com.cadence.shifts.ui.theme.Blue500
import com.cadence.shifts.ui.theme.Blue700
import com.cadence.shifts.ui.theme.DarkDangerBg
import com.cadence.shifts.ui.theme.DarkInfoBg
import com.cadence.shifts.ui.theme.DarkSuccessBg
import com.cadence.shifts.ui.theme.DarkSurface
import com.cadence.shifts.ui.theme.DarkSurfaceMuted
import com.cadence.shifts.ui.theme.DarkSurfaceSubtle
import com.cadence.shifts.ui.theme.DarkVioletBg
import com.cadence.shifts.ui.theme.DarkWarningBg
import com.cadence.shifts.ui.theme.Emerald100
import com.cadence.shifts.ui.theme.Emerald300
import com.cadence.shifts.ui.theme.Emerald700
import com.cadence.shifts.ui.theme.FestiveCrimson
import com.cadence.shifts.ui.theme.FestiveCrimsonBright
import com.cadence.shifts.ui.theme.FestiveCrimsonDarkBg
import com.cadence.shifts.ui.theme.FestiveCrimsonLightBg
import com.cadence.shifts.ui.theme.FestiveGoldBright
import com.cadence.shifts.ui.theme.NewYearChampagne
import com.cadence.shifts.ui.theme.NewYearGold
import com.cadence.shifts.ui.theme.NewYearGoldDarkBg
import com.cadence.shifts.ui.theme.NewYearGoldLightBg
import com.cadence.shifts.ui.theme.PureWhite
import com.cadence.shifts.ui.theme.Rose100
import com.cadence.shifts.ui.theme.Rose300
import com.cadence.shifts.ui.theme.Rose700
import com.cadence.shifts.ui.theme.Slate100
import com.cadence.shifts.ui.theme.Slate200
import com.cadence.shifts.ui.theme.Slate300
import com.cadence.shifts.ui.theme.Slate400
import com.cadence.shifts.ui.theme.Slate50
import com.cadence.shifts.ui.theme.Slate500
import com.cadence.shifts.ui.theme.Slate600
import com.cadence.shifts.ui.theme.Slate800
import com.cadence.shifts.ui.theme.Slate900
import com.cadence.shifts.ui.theme.Violet100
import com.cadence.shifts.ui.theme.Violet300
import com.cadence.shifts.ui.theme.Violet700
import com.cadence.shifts.util.AppThemeMode
import com.cadence.shifts.util.LocaleHelper
import com.cadence.shifts.util.NotificationHelper
import com.cadence.shifts.util.SeasonalHelper
import com.cadence.shifts.util.SeasonalThemeMode
import com.cadence.shifts.util.ThemeHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

object CadenceWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val widget = CadenceWidget()
        val manager = GlanceAppWidgetManager(appContext)
        val glanceIds = runCatching { manager.getGlanceIds(CadenceWidget::class.java) }.getOrDefault(emptyList())
        val langTag = LocaleHelper.currentLocale(appContext).toLanguageTag()
        for (glanceId in glanceIds) {
            runCatching {
                updateAppWidgetState(appContext, glanceId) { prefs ->
                    prefs[CadenceWidget.KEY_REVISION] = (prefs[CadenceWidget.KEY_REVISION] ?: 0) + 1
                    prefs[CadenceWidget.KEY_LANGUAGE_TAG] = langTag
                }
                widget.update(appContext, glanceId)
            }
        }
    }

    fun updateAllAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            updateAll(appContext)
        }
    }
}

class CadenceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val revision = prefs[KEY_REVISION] ?: 0
            val activeMode = (prefs[KEY_WIDGET_MODE] ?: MODE_SHIFTS).coerceIn(MODE_SHIFTS, MODE_OPEN)
            val languageTag = prefs[KEY_LANGUAGE_TAG].orEmpty()
            val loc = LocaleHelper.localizedContext(context)
            val activeLocale = LocaleHelper.currentLocale(context)
            val themeMode = ThemeHelper.getSelectedThemeMode(context)
            val snapshot = WidgetSnapshotStore.loadSnapshot(context)
            val size = LocalSize.current

            GlanceTheme {
                CadenceWidgetContent(
                    context = context,
                    loc = loc,
                    activeLocale = activeLocale,
                    themeMode = themeMode,
                    snapshot = snapshot,
                    size = size,
                    activeMode = activeMode,
                    revision = revision,
                    languageTag = languageTag
                )
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val loc = LocaleHelper.localizedContext(context)
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, loc.getString(R.string.widget_fallback_error))
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        val KEY_REVISION = intPreferencesKey("cadence_widget_revision")
        val KEY_LANGUAGE_TAG = stringPreferencesKey("cadence_widget_language")
        val KEY_WIDGET_MODE = intPreferencesKey("cadence_widget_mode")

        const val MODE_SHIFTS = 0
        const val MODE_ALERTS = 1
        const val MODE_OPEN = 2
    }
}

private fun themeColor(mode: AppThemeMode, day: Color, night: Color): ColorProvider = when (mode) {
    AppThemeMode.LIGHT -> ColorProvider(day)
    AppThemeMode.DARK -> ColorProvider(night)
    AppThemeMode.SYSTEM -> DayNightColorProvider(day = day, night = night)
}

@Composable
private fun CadenceWidgetContent(
    context: Context,
    loc: Context,
    activeLocale: Locale,
    themeMode: AppThemeMode,
    snapshot: CadenceWidgetSnapshot,
    size: DpSize,
    activeMode: Int,
    revision: Int,
    languageTag: String
) {
    val isCompact = size.height < 160.dp || size.width < 220.dp
    val isExpanded = size.height >= 245.dp && size.width >= 220.dp

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(themeColor(themeMode, PureWhite, DarkSurface))
            .cornerRadius(20.dp)
            .padding(if (isCompact) 10.dp else 13.dp)
    ) {
        WidgetHeaderBar(
            context = context,
            loc = loc,
            themeMode = themeMode,
            snapshot = snapshot,
            isCompact = isCompact,
            revision = revision,
            languageTag = languageTag
        )

        Spacer(modifier = GlanceModifier.height(if (isCompact) 6.dp else 8.dp))

        if (!snapshot.isSignedIn) {
            SignedOutCard(
                context = context,
                loc = loc,
                themeMode = themeMode,
                modifier = GlanceModifier.fillMaxSize()
            )
            return@Column
        }

        if (!isCompact) {
            WidgetModeTabBar(
                loc = loc,
                themeMode = themeMode,
                snapshot = snapshot,
                activeMode = activeMode
            )
            Spacer(modifier = GlanceModifier.height(8.dp))
        }

        val effectiveMode = if (isCompact) CadenceWidget.MODE_SHIFTS else activeMode
        when (effectiveMode) {
            CadenceWidget.MODE_ALERTS -> {
                AlertsModeSection(
                    context = context,
                    loc = loc,
                    themeMode = themeMode,
                    snapshot = snapshot,
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                )
            }
            CadenceWidget.MODE_OPEN -> {
                OpenShiftsModeSection(
                    context = context,
                    loc = loc,
                    activeLocale = activeLocale,
                    themeMode = themeMode,
                    snapshot = snapshot,
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                )
            }
            else -> {
                ShiftsModeSection(
                    context = context,
                    loc = loc,
                    activeLocale = activeLocale,
                    themeMode = themeMode,
                    snapshot = snapshot,
                    isCompact = isCompact,
                    isExpanded = isExpanded,
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                )
            }
        }

        if (isExpanded) {
            Spacer(modifier = GlanceModifier.height(6.dp))
            WidgetBottomBar(
                context = context,
                loc = loc,
                activeLocale = activeLocale,
                themeMode = themeMode,
                updatedAtMillis = snapshot.updatedAtMillis,
                isExpanded = true,
                hasShifts = snapshot.upcomingShifts.isNotEmpty() || snapshot.openShifts.isNotEmpty()
            )
        }
    }
}

@Composable
private fun WidgetHeaderBar(
    context: Context,
    loc: Context,
    themeMode: AppThemeMode,
    snapshot: CadenceWidgetSnapshot,
    isCompact: Boolean,
    revision: Int,
    languageTag: String
) {
    val openOverview = openTabAction(context, "overview")
    val seasonalMode = SeasonalHelper.getSelectedMode(context)
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(openOverview),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(if (isCompact) 24.dp else 28.dp)
                    .background(
                        when (seasonalMode) {
                            SeasonalThemeMode.CHRISTMAS -> themeColor(themeMode, FestiveCrimson, FestiveCrimsonBright)
                            SeasonalThemeMode.NEW_YEAR -> themeColor(themeMode, NewYearGold, FestiveGoldBright)
                            SeasonalThemeMode.OFF -> themeColor(themeMode, Blue700, Blue500)
                        }
                    )
                    .cornerRadius(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_notification),
                    contentDescription = loc.getString(R.string.app_name),
                    colorFilter = ColorFilter.tint(ColorProvider(PureWhite)),
                    modifier = GlanceModifier.size(if (isCompact) 14.dp else 16.dp)
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Column {
                Text(
                    text = loc.getString(R.string.app_name),
                    style = TextStyle(
                        color = themeColor(themeMode, Slate900, Slate50),
                        fontSize = if (isCompact) 13.sp else 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                if (!isCompact && snapshot.isSignedIn && snapshot.displayName.isNotBlank()) {
                    val roleText = loc.getString(
                        if (snapshot.isManager) R.string.role_manager else R.string.role_staff
                    )
                    Text(
                        text = loc.getString(R.string.email_role_format, snapshot.displayName, roleText),
                        style = TextStyle(
                            color = themeColor(themeMode, Slate600, Slate300),
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        if (seasonalMode != SeasonalThemeMode.OFF && !isCompact && snapshot.conflictCount == 0) {
            val isNewYear = seasonalMode == SeasonalThemeMode.NEW_YEAR
            Box(
                modifier = GlanceModifier
                    .background(
                        if (isNewYear) {
                            themeColor(themeMode, NewYearGoldLightBg, NewYearGoldDarkBg)
                        } else {
                            themeColor(themeMode, FestiveCrimsonLightBg, FestiveCrimsonDarkBg)
                        }
                    )
                    .cornerRadius(8.dp)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = loc.getString(
                        if (isNewYear) R.string.seasonal_new_year_greeting else R.string.seasonal_greeting
                    ),
                    style = TextStyle(
                        color = if (isNewYear) {
                            themeColor(themeMode, NewYearGold, NewYearChampagne)
                        } else {
                            themeColor(themeMode, FestiveCrimson, FestiveGoldBright)
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
        }

        if (snapshot.conflictCount > 0 && !isCompact) {
            Box(
                modifier = GlanceModifier
                    .background(themeColor(themeMode, Rose100, DarkDangerBg))
                    .cornerRadius(8.dp)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
                    .clickable(openTabAction(context, "schedule"))
            ) {
                Text(
                    text = "${snapshot.conflictCount} ${loc.getString(R.string.widget_kpi_overlaps)}",
                    style = TextStyle(
                        color = themeColor(themeMode, Rose700, Rose300),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
        }

        Box(
            modifier = GlanceModifier
                .size(if (isCompact) 28.dp else 30.dp)
                .background(themeColor(themeMode, Slate100, DarkSurfaceMuted))
                .cornerRadius(9.dp)
                .clickable(actionRunCallback<RefreshCadenceWidgetAction>()),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_refresh),
                contentDescription = "${loc.getString(R.string.widget_cd_refresh)} #$revision-$languageTag",
                colorFilter = ColorFilter.tint(themeColor(themeMode, Slate800, Slate200)),
                modifier = GlanceModifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun WidgetModeTabBar(
    loc: Context,
    themeMode: AppThemeMode,
    snapshot: CadenceWidgetSnapshot,
    activeMode: Int
) {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        ModeTabPill(
            label = loc.getString(R.string.widget_tab_shifts),
            selected = activeMode == CadenceWidget.MODE_SHIFTS,
            targetMode = CadenceWidget.MODE_SHIFTS,
            themeMode = themeMode,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(5.dp))
        val alertsLabel = if (snapshot.unreadAlertsCount > 0) {
            loc.getString(
                R.string.widget_tab_count_format,
                loc.getString(R.string.widget_tab_alerts),
                snapshot.unreadAlertsCount
            )
        } else {
            loc.getString(R.string.widget_tab_alerts)
        }
        ModeTabPill(
            label = alertsLabel,
            selected = activeMode == CadenceWidget.MODE_ALERTS,
            targetMode = CadenceWidget.MODE_ALERTS,
            themeMode = themeMode,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(5.dp))
        val openLabel = if (snapshot.openShiftsCount > 0) {
            loc.getString(
                R.string.widget_tab_count_format,
                loc.getString(R.string.widget_tab_open),
                snapshot.openShiftsCount
            )
        } else {
            loc.getString(R.string.widget_tab_open)
        }
        ModeTabPill(
            label = openLabel,
            selected = activeMode == CadenceWidget.MODE_OPEN,
            targetMode = CadenceWidget.MODE_OPEN,
            themeMode = themeMode,
            modifier = GlanceModifier.defaultWeight()
        )
    }
}

@Composable
private fun ModeTabPill(
    label: String,
    selected: Boolean,
    targetMode: Int,
    themeMode: AppThemeMode,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        modifier = modifier
            .background(
                if (selected) themeColor(themeMode, Blue700, Blue500)
                else themeColor(themeMode, Slate100, DarkSurfaceMuted)
            )
            .cornerRadius(9.dp)
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .clickable(
                actionRunCallback<SwitchWidgetModeAction>(
                    actionParametersOf(WidgetActionKeys.TARGET_MODE to targetMode)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = if (selected) ColorProvider(PureWhite) else themeColor(themeMode, Slate600, Slate300),
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun ShiftsModeSection(
    context: Context,
    loc: Context,
    activeLocale: Locale,
    themeMode: AppThemeMode,
    snapshot: CadenceWidgetSnapshot,
    isCompact: Boolean,
    isExpanded: Boolean,
    modifier: GlanceModifier = GlanceModifier
) {
    if (isCompact) {
        Column(modifier = modifier) {
            HeroNextShiftCard(
                context = context,
                loc = loc,
                activeLocale = activeLocale,
                themeMode = themeMode,
                shift = snapshot.upcomingShifts.firstOrNull(),
                isCompact = true
            )
            Spacer(modifier = GlanceModifier.height(6.dp))
            WidgetKpiRow(
                context = context,
                loc = loc,
                themeMode = themeMode,
                snapshot = snapshot,
                isCompact = true
            )
        }
        return
    }

    val remainingShifts = snapshot.upcomingShifts.drop(1)
    LazyColumn(modifier = modifier) {
        item {
            Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 8.dp)) {
                HeroNextShiftCard(
                    context = context,
                    loc = loc,
                    activeLocale = activeLocale,
                    themeMode = themeMode,
                    shift = snapshot.upcomingShifts.firstOrNull(),
                    isCompact = false
                )
            }
        }

        item {
            Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 8.dp)) {
                WeeklyHoursProgressStrip(
                    context = context,
                    loc = loc,
                    themeMode = themeMode,
                    snapshot = snapshot
                )
            }
        }

        item {
            Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 8.dp)) {
                WidgetKpiRow(
                    context = context,
                    loc = loc,
                    themeMode = themeMode,
                    snapshot = snapshot,
                    isCompact = false
                )
            }
        }

        if (remainingShifts.isNotEmpty()) {
            item {
                Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    Text(
                        text = loc.getString(R.string.widget_upcoming_header),
                        style = TextStyle(
                            color = themeColor(themeMode, Slate600, Slate300),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
            items(count = remainingShifts.size) { idx ->
                Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    UpcomingShiftRow(
                        context = context,
                        loc = loc,
                        activeLocale = activeLocale,
                        themeMode = themeMode,
                        shift = remainingShifts[idx]
                    )
                }
            }
        }

        if (snapshot.latestAlertTitle.isNotBlank()) {
            item {
                Column(modifier = GlanceModifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp)) {
                    LatestAlertBanner(
                        context = context,
                        loc = loc,
                        themeMode = themeMode,
                        title = snapshot.latestAlertTitle,
                        message = snapshot.latestAlertMessage,
                        unreadCount = snapshot.unreadAlertsCount
                    )
                }
            }
        }

        if (!isExpanded) {
            item {
                Column(modifier = GlanceModifier.fillMaxWidth().padding(top = 2.dp)) {
                    WidgetBottomBar(
                        context = context,
                        loc = loc,
                        activeLocale = activeLocale,
                        themeMode = themeMode,
                        updatedAtMillis = snapshot.updatedAtMillis,
                        isExpanded = false,
                        hasShifts = snapshot.upcomingShifts.isNotEmpty() || snapshot.openShifts.isNotEmpty()
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyHoursProgressStrip(
    context: Context,
    loc: Context,
    themeMode: AppThemeMode,
    snapshot: CadenceWidgetSnapshot
) {
    val target = snapshot.weeklyTarget.coerceAtLeast(1.0)
    val progress = (snapshot.totalActiveHours / target).toFloat().coerceIn(0f, 1f)
    val percent = ((snapshot.totalActiveHours / target) * 100.0).roundToInt()

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(themeColor(themeMode, Slate50, DarkSurfaceSubtle))
            .cornerRadius(10.dp)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .clickable(openTabAction(context, "my_schedule"))
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = loc.getString(
                    R.string.widget_hours_breakdown_format,
                    FairnessEngine.formatHours(snapshot.loggedHours),
                    FairnessEngine.formatHours(snapshot.scheduledHours),
                    FairnessEngine.formatHours(snapshot.weeklyTarget)
                ),
                style = TextStyle(
                    color = themeColor(themeMode, Slate800, Slate200),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = "$percent%",
                style = TextStyle(
                    color = themeColor(themeMode, Emerald700, Emerald300),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = progress,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(6.dp)
                .cornerRadius(3.dp),
            color = themeColor(themeMode, Emerald700, Emerald300),
            backgroundColor = themeColor(themeMode, Slate200, DarkSurfaceMuted)
        )
    }
}

@Composable
private fun AlertsModeSection(
    context: Context,
    loc: Context,
    themeMode: AppThemeMode,
    snapshot: CadenceWidgetSnapshot,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = loc.getString(R.string.widget_alerts_inbox_header),
                style = TextStyle(
                    color = themeColor(themeMode, Slate800, Slate200),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            if (snapshot.unreadAlertsCount > 0) {
                Box(
                    modifier = GlanceModifier
                        .background(themeColor(themeMode, Blue100, DarkInfoBg))
                        .cornerRadius(7.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clickable(actionRunCallback<MarkAllReadWidgetAction>())
                ) {
                    Text(
                        text = loc.getString(R.string.widget_btn_mark_read),
                        style = TextStyle(
                            color = themeColor(themeMode, Blue700, Blue300),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            item {
                Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(
                                if (snapshot.pendingApprovalsCount > 0) themeColor(themeMode, Amber100, DarkWarningBg)
                                else themeColor(themeMode, Slate50, DarkSurfaceSubtle)
                            )
                            .cornerRadius(11.dp)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .clickable(openTabAction(context, NotificationHelper.TAB_APPROVALS)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = loc.getString(R.string.widget_pending_queue_format, snapshot.pendingApprovalsCount),
                                style = TextStyle(
                                    color = if (snapshot.pendingApprovalsCount > 0) {
                                        themeColor(themeMode, Amber700, Amber300)
                                    } else {
                                        themeColor(themeMode, Slate800, Slate200)
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            if (snapshot.pendingTimeOffCount > 0) {
                                Text(
                                    text = loc.getString(R.string.widget_pending_timeoff_format, snapshot.pendingTimeOffCount),
                                    style = TextStyle(
                                        color = themeColor(themeMode, Slate600, Slate300),
                                        fontSize = 10.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                        if (snapshot.isManager && snapshot.pendingApprovalsCount > 0) {
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Box(
                                modifier = GlanceModifier
                                    .background(themeColor(themeMode, Slate900, Blue500))
                                    .cornerRadius(8.dp)
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                    .clickable(actionRunCallback<AcceptAllApprovalsWidgetAction>())
                            ) {
                                Text(
                                    text = loc.getString(R.string.widget_btn_accept_all),
                                    style = TextStyle(
                                        color = ColorProvider(PureWhite),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            val alerts = snapshot.recentAlerts
            if (alerts.isEmpty()) {
                item {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(themeColor(themeMode, Slate50, DarkSurfaceSubtle))
                            .cornerRadius(11.dp)
                            .padding(10.dp)
                            .clickable(openTabAction(context, NotificationHelper.TAB_NOTIFICATIONS)),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = loc.getString(R.string.widget_no_alerts),
                            style = TextStyle(
                                color = themeColor(themeMode, Slate600, Slate300),
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            } else {
                items(count = alerts.size) { idx ->
                    val alert = alerts[idx]
                    Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 5.dp)) {
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(
                                    if (!alert.isRead) themeColor(themeMode, Blue50, DarkInfoBg)
                                    else themeColor(themeMode, Slate50, DarkSurfaceSubtle)
                                )
                                .cornerRadius(10.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .clickable(openTabAction(context, NotificationHelper.TAB_NOTIFICATIONS)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_bell),
                                contentDescription = loc.getString(R.string.widget_latest_alert_label),
                                colorFilter = ColorFilter.tint(
                                    if (!alert.isRead) themeColor(themeMode, Blue700, Blue300)
                                    else themeColor(themeMode, Slate400, Slate500)
                                ),
                                modifier = GlanceModifier.size(14.dp)
                            )
                            Spacer(modifier = GlanceModifier.width(7.dp))
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = alert.title.ifBlank { loc.getString(R.string.notif_fallback_title) },
                                    style = TextStyle(
                                        color = themeColor(themeMode, Slate900, Slate50),
                                        fontSize = 11.sp,
                                        fontWeight = if (!alert.isRead) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                                if (alert.message.isNotBlank()) {
                                    Text(
                                        text = alert.message,
                                        style = TextStyle(
                                            color = themeColor(themeMode, Slate600, Slate300),
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenShiftsModeSection(
    context: Context,
    loc: Context,
    activeLocale: Locale,
    themeMode: AppThemeMode,
    snapshot: CadenceWidgetSnapshot,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(openTabAction(context, "schedule")),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = loc.getString(R.string.widget_open_shifts_header),
                style = TextStyle(
                    color = themeColor(themeMode, Slate800, Slate200),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "${snapshot.openShiftsCount}",
                style = TextStyle(
                    color = themeColor(themeMode, Violet700, Violet300),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        val items = snapshot.openShifts
        if (items.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(themeColor(themeMode, Slate50, DarkSurfaceSubtle))
                    .cornerRadius(12.dp)
                    .padding(12.dp)
                    .clickable(openTabAction(context, "schedule")),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = loc.getString(R.string.widget_no_open_shifts),
                    style = TextStyle(
                        color = themeColor(themeMode, Slate600, Slate300),
                        fontSize = 12.sp
                    ),
                    maxLines = 1
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(count = items.size) { idx ->
                    val shift = items[idx]
                    Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 5.dp)) {
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(themeColor(themeMode, Violet100, DarkVioletBg))
                                .cornerRadius(11.dp)
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .clickable(openTabAction(context, "schedule")),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = shift.title,
                                    style = TextStyle(
                                        color = themeColor(themeMode, Slate900, Slate50),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                                val formattedDate = formatShortDate(activeLocale, shift.date)
                                Text(
                                    text = loc.getString(
                                        R.string.widget_shift_time_format,
                                        formattedDate,
                                        shift.startTime,
                                        shift.endTime,
                                        FairnessEngine.formatHours(shift.durationHours)
                                    ),
                                    style = TextStyle(
                                        color = themeColor(themeMode, Violet700, Violet300),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            val chipAction = if (snapshot.isManager) {
                                openTabAction(context, "schedule")
                            } else {
                                actionRunCallback<ClaimOpenShiftWidgetAction>(
                                    actionParametersOf(WidgetActionKeys.OPEN_SHIFT_ID to shift.id)
                                )
                            }
                            Box(
                                modifier = GlanceModifier
                                    .background(themeColor(themeMode, Violet700, Color(0xFF7C3AED)))
                                    .cornerRadius(8.dp)
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                    .clickable(chipAction)
                            ) {
                                Text(
                                    text = loc.getString(
                                        if (snapshot.isManager) R.string.widget_btn_assign else R.string.widget_btn_claim
                                    ),
                                    style = TextStyle(
                                        color = ColorProvider(PureWhite),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignedOutCard(
    context: Context,
    loc: Context,
    themeMode: AppThemeMode,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        modifier = modifier
            .background(themeColor(themeMode, Blue50, DarkInfoBg))
            .cornerRadius(14.dp)
            .padding(14.dp)
            .clickable(openTabAction(context, "overview")),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            Text(
                text = loc.getString(R.string.widget_sign_in_title),
                style = TextStyle(
                    color = themeColor(themeMode, Blue700, Blue300),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = loc.getString(R.string.widget_sign_in_body),
                style = TextStyle(
                    color = themeColor(themeMode, Slate600, Slate300),
                    fontSize = 12.sp
                ),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun HeroNextShiftCard(
    context: Context,
    loc: Context,
    activeLocale: Locale,
    themeMode: AppThemeMode,
    shift: WidgetShiftItem?,
    isCompact: Boolean
) {
    if (shift == null) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(themeColor(themeMode, Slate50, DarkSurfaceSubtle))
                .cornerRadius(14.dp)
                .padding(if (isCompact) 8.dp else 11.dp)
                .clickable(openTabAction(context, "schedule"))
        ) {
            Text(
                text = loc.getString(R.string.widget_no_upcoming_title),
                style = TextStyle(
                    color = themeColor(themeMode, Slate900, Slate50),
                    fontSize = if (isCompact) 12.sp else 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            if (!isCompact) {
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = loc.getString(R.string.widget_no_upcoming_subtitle),
                    style = TextStyle(
                        color = themeColor(themeMode, Slate600, Slate300),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }
        return
    }

    val statusEnum = ShiftStatus.from(shift.statusRaw)
    val relLabel = relativeDayLabel(loc, shift.date)
    val formattedDate = formatShortDate(activeLocale, shift.date)
    val statusBg: ColorProvider
    val statusFg: ColorProvider
    when (statusEnum) {
        ShiftStatus.CONFLICT -> {
            statusBg = themeColor(themeMode, Rose100, DarkDangerBg)
            statusFg = themeColor(themeMode, Rose700, Rose300)
        }
        ShiftStatus.PENDING_CHANGE -> {
            statusBg = themeColor(themeMode, Amber100, DarkWarningBg)
            statusFg = themeColor(themeMode, Amber700, Amber300)
        }
        ShiftStatus.COMPLETED -> {
            statusBg = themeColor(themeMode, Emerald100, DarkSuccessBg)
            statusFg = themeColor(themeMode, Emerald700, Emerald300)
        }
        ShiftStatus.OPEN -> {
            statusBg = themeColor(themeMode, Violet100, DarkVioletBg)
            statusFg = themeColor(themeMode, Violet700, Violet300)
        }
        ShiftStatus.SCHEDULED -> {
            statusBg = themeColor(themeMode, Blue100, DarkInfoBg)
            statusFg = themeColor(themeMode, Blue700, Blue300)
        }
    }

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(themeColor(themeMode, Blue50, DarkInfoBg))
            .cornerRadius(14.dp)
            .padding(if (isCompact) 8.dp else 10.dp)
            .clickable(openTabAction(context, "my_schedule"))
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .background(themeColor(themeMode, Blue700, Blue500))
                    .cornerRadius(6.dp)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = relLabel,
                    style = TextStyle(
                        color = ColorProvider(PureWhite),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = loc.getString(R.string.widget_next_shift_label),
                style = TextStyle(
                    color = themeColor(themeMode, Blue700, Blue300),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            if (!isCompact) {
                Box(
                    modifier = GlanceModifier
                        .background(statusBg)
                        .cornerRadius(6.dp)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = loc.getString(statusEnum.labelRes),
                        style = TextStyle(
                            color = statusFg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(if (isCompact) 3.dp else 4.dp))

        Text(
            text = shift.title,
            style = TextStyle(
                color = themeColor(themeMode, Slate900, Slate50),
                fontSize = if (isCompact) 13.sp else 14.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )

        Spacer(modifier = GlanceModifier.height(2.dp))

        Text(
            text = loc.getString(
                R.string.widget_shift_time_format,
                formattedDate,
                shift.startTime,
                shift.endTime,
                FairnessEngine.formatHours(shift.durationHours)
            ),
            style = TextStyle(
                color = themeColor(themeMode, Blue700, Blue300),
                fontSize = if (isCompact) 11.sp else 12.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetKpiRow(
    context: Context,
    loc: Context,
    themeMode: AppThemeMode,
    snapshot: CadenceWidgetSnapshot,
    isCompact: Boolean
) {
    val activeHoursText = FairnessEngine.formatHours(snapshot.totalActiveHours)
    val targetHoursText = FairnessEngine.formatHours(snapshot.weeklyTarget)

    Row(modifier = GlanceModifier.fillMaxWidth()) {
        KpiPillCard(
            label = loc.getString(R.string.widget_kpi_hours),
            value = loc.getString(R.string.widget_kpi_hours_pair, activeHoursText, targetHoursText),
            bgColor = themeColor(themeMode, Emerald100, DarkSuccessBg),
            valueColor = themeColor(themeMode, Emerald700, Emerald300),
            labelColor = themeColor(themeMode, Slate600, Slate300),
            isCompact = isCompact,
            action = openTabAction(context, "my_schedule"),
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        KpiPillCard(
            label = loc.getString(R.string.widget_kpi_alerts),
            value = snapshot.unreadAlertsCount.toString(),
            bgColor = if (snapshot.unreadAlertsCount > 0) themeColor(themeMode, Blue100, DarkInfoBg) else themeColor(themeMode, Slate100, DarkSurfaceMuted),
            valueColor = if (snapshot.unreadAlertsCount > 0) themeColor(themeMode, Blue700, Blue300) else themeColor(themeMode, Slate800, Slate200),
            labelColor = themeColor(themeMode, Slate600, Slate300),
            isCompact = isCompact,
            action = openTabAction(context, NotificationHelper.TAB_NOTIFICATIONS),
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        KpiPillCard(
            label = loc.getString(R.string.widget_kpi_pending),
            value = snapshot.pendingApprovalsCount.toString(),
            bgColor = if (snapshot.pendingApprovalsCount > 0) themeColor(themeMode, Amber100, DarkWarningBg) else themeColor(themeMode, Slate100, DarkSurfaceMuted),
            valueColor = if (snapshot.pendingApprovalsCount > 0) themeColor(themeMode, Amber700, Amber300) else themeColor(themeMode, Slate800, Slate200),
            labelColor = themeColor(themeMode, Slate600, Slate300),
            isCompact = isCompact,
            action = openTabAction(context, NotificationHelper.TAB_APPROVALS),
            modifier = GlanceModifier.defaultWeight()
        )
    }
}

@Composable
private fun KpiPillCard(
    label: String,
    value: String,
    bgColor: ColorProvider,
    valueColor: ColorProvider,
    labelColor: ColorProvider,
    isCompact: Boolean,
    action: Action,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        modifier = modifier
            .background(bgColor)
            .cornerRadius(11.dp)
            .padding(horizontal = if (isCompact) 6.dp else 8.dp, vertical = if (isCompact) 5.dp else 6.dp)
            .clickable(action),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = TextStyle(
                color = valueColor,
                fontSize = if (isCompact) 12.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
        Text(
            text = label,
            style = TextStyle(
                color = labelColor,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun UpcomingShiftRow(
    context: Context,
    loc: Context,
    activeLocale: Locale,
    themeMode: AppThemeMode,
    shift: WidgetShiftItem
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(themeColor(themeMode, Slate50, DarkSurfaceSubtle))
            .cornerRadius(10.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clickable(openTabAction(context, "my_schedule")),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = shift.title,
                style = TextStyle(
                    color = themeColor(themeMode, Slate900, Slate50),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            Text(
                text = loc.getString(
                    R.string.widget_shift_time_format,
                    formatShortDate(activeLocale, shift.date),
                    shift.startTime,
                    shift.endTime,
                    FairnessEngine.formatHours(shift.durationHours)
                ),
                style = TextStyle(
                    color = themeColor(themeMode, Slate600, Slate300),
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = relativeDayLabel(loc, shift.date),
            style = TextStyle(
                color = themeColor(themeMode, Blue700, Blue300),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun LatestAlertBanner(
    context: Context,
    loc: Context,
    themeMode: AppThemeMode,
    title: String,
    message: String,
    unreadCount: Int
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(
                if (unreadCount > 0) themeColor(themeMode, Amber100, DarkWarningBg)
                else themeColor(themeMode, Slate100, DarkSurfaceMuted)
            )
            .cornerRadius(10.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clickable(openTabAction(context, NotificationHelper.TAB_NOTIFICATIONS)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_bell),
            contentDescription = loc.getString(R.string.widget_latest_alert_label),
            colorFilter = ColorFilter.tint(
                if (unreadCount > 0) themeColor(themeMode, Amber700, Amber300)
                else themeColor(themeMode, Slate600, Slate300)
            ),
            modifier = GlanceModifier.size(14.dp)
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = title,
                style = TextStyle(
                    color = themeColor(themeMode, Slate900, Slate50),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            if (message.isNotBlank()) {
                Text(
                    text = message,
                    style = TextStyle(
                        color = themeColor(themeMode, Slate600, Slate300),
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun WidgetBottomBar(
    context: Context,
    loc: Context,
    activeLocale: Locale,
    themeMode: AppThemeMode,
    updatedAtMillis: Long,
    isExpanded: Boolean,
    hasShifts: Boolean
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .background(themeColor(themeMode, Slate900, Blue500))
                .cornerRadius(8.dp)
                .padding(horizontal = 9.dp, vertical = 5.dp)
                .clickable(
                    openWidgetAction(
                        context = context,
                        widgetAction = NotificationHelper.ACTION_OPEN_LOG_REPORT,
                        fallbackTab = NotificationHelper.TAB_REPORTS
                    )
                )
        ) {
            Text(
                text = loc.getString(R.string.widget_action_log_report),
                style = TextStyle(
                    color = ColorProvider(PureWhite),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(5.dp))
        Box(
            modifier = GlanceModifier
                .background(themeColor(themeMode, Slate100, DarkSurfaceMuted))
                .cornerRadius(8.dp)
                .padding(horizontal = 9.dp, vertical = 5.dp)
                .clickable(
                    if (hasShifts) {
                        openWidgetAction(
                            context = context,
                            widgetAction = NotificationHelper.ACTION_OPEN_REQUEST_CHANGE,
                            fallbackTab = "overview"
                        )
                    } else {
                        openTabAction(context, "schedule")
                    }
                )
        ) {
            Text(
                text = loc.getString(R.string.widget_action_change),
                style = TextStyle(
                    color = themeColor(themeMode, Slate900, Slate50),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(5.dp))
        Box(
            modifier = GlanceModifier
                .background(themeColor(themeMode, Slate100, DarkSurfaceMuted))
                .cornerRadius(8.dp)
                .padding(horizontal = 9.dp, vertical = 5.dp)
                .clickable(openTabAction(context, NotificationHelper.TAB_TIME_OFF))
        ) {
            Text(
                text = loc.getString(R.string.widget_action_time_off),
                style = TextStyle(
                    color = themeColor(themeMode, Slate900, Slate50),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
        if (isExpanded) {
            Spacer(modifier = GlanceModifier.defaultWeight())
            if (updatedAtMillis > 0L) {
                val timeStr = Instant.ofEpochMilli(updatedAtMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm", activeLocale))
                Text(
                    text = loc.getString(R.string.widget_updated_at_format, timeStr),
                    style = TextStyle(
                        color = themeColor(themeMode, Slate400, Slate400),
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

private fun openTabAction(context: Context, tabRoute: String): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        action = "com.cadence.shifts.widget.OPEN_TAB"
        data = Uri.parse("cadence://widget/tab/$tabRoute")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(NotificationHelper.EXTRA_OPEN_TAB, tabRoute)
    }
    return actionStartActivity(intent)
}

private fun openWidgetAction(context: Context, widgetAction: String, fallbackTab: String): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        action = "com.cadence.shifts.widget.ACTION_$widgetAction"
        data = Uri.parse("cadence://widget/action/$widgetAction")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(NotificationHelper.EXTRA_OPEN_TAB, fallbackTab)
        putExtra(NotificationHelper.EXTRA_WIDGET_ACTION, widgetAction)
    }
    return actionStartActivity(intent)
}

private fun formatShortDate(locale: Locale, isoDate: String): String {
    val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    return parsed.format(DateTimeFormatter.ofPattern("MMM d", locale))
}

private fun relativeDayLabel(loc: Context, isoDate: String): String {
    val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    val diff = ChronoUnit.DAYS.between(LocalDate.now(), parsed)
    return when {
        diff == 0L -> loc.getString(R.string.rel_today)
        diff == 1L -> loc.getString(R.string.rel_tomorrow)
        diff < 0L -> loc.getString(R.string.rel_past)
        else -> loc.getString(R.string.rel_in_days_format, diff.toInt())
    }
}
