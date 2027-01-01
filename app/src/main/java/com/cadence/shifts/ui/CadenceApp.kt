package com.cadence.shifts.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.annotation.StringRes
import com.cadence.shifts.R
import com.cadence.shifts.data.model.Shift
import com.cadence.shifts.data.repository.CadenceRepository
import com.cadence.shifts.notifications.BackgroundSyncScheduler
import com.cadence.shifts.notifications.RealtimeAlertMonitor
import com.cadence.shifts.ui.auth.AuthScreen
import com.cadence.shifts.ui.components.BadgeTone
import com.cadence.shifts.ui.components.CadenceAmbientBackground
import com.cadence.shifts.ui.components.CadenceAppRevealContainer
import com.cadence.shifts.ui.components.CadenceCard
import com.cadence.shifts.ui.components.LanguagePickerDialog
import com.cadence.shifts.ui.components.LanguageSettingsRow
import com.cadence.shifts.ui.components.PlatformLinksCard
import com.cadence.shifts.ui.components.SeasonalGarlandStrip
import com.cadence.shifts.ui.components.SeasonalLogoAccent
import com.cadence.shifts.ui.components.SeasonalPickerDialog
import com.cadence.shifts.ui.components.SeasonalSettingsRow
import com.cadence.shifts.ui.components.StatusPill
import com.cadence.shifts.ui.components.ThemePickerDialog
import com.cadence.shifts.ui.components.ThemeSettingsRow
import com.cadence.shifts.ui.screens.ManagerApprovalsScreen
import com.cadence.shifts.ui.screens.MyScheduleScreen
import com.cadence.shifts.ui.screens.NotificationsScreen
import com.cadence.shifts.ui.screens.OverviewScreen
import com.cadence.shifts.ui.screens.ScheduleFairnessScreen
import com.cadence.shifts.ui.screens.ShiftHistoryScreen
import com.cadence.shifts.ui.screens.ShiftReportsScreen
import com.cadence.shifts.ui.screens.TeamHoursScreen
import com.cadence.shifts.ui.screens.TimeOffRequestsScreen
import com.cadence.shifts.ui.theme.Amber600
import com.cadence.shifts.ui.theme.Blue700
import com.cadence.shifts.ui.theme.HeroMidnightStart
import com.cadence.shifts.ui.theme.PureWhite
import com.cadence.shifts.ui.theme.Rose600
import com.cadence.shifts.ui.theme.cadenceColors
import com.cadence.shifts.ui.viewmodel.CadenceViewModel
import com.cadence.shifts.ui.viewmodel.ProfileUiState
import com.cadence.shifts.ui.viewmodel.WorkspaceUiData
import com.cadence.shifts.util.AppUpdateChecker
import com.cadence.shifts.util.AppVersionInfo
import com.cadence.shifts.util.BatteryMode
import com.cadence.shifts.util.BatteryOptimizationHelper
import com.cadence.shifts.util.GoogleAuthHelper
import com.cadence.shifts.util.InstallSource
import com.cadence.shifts.util.LocaleHelper
import com.cadence.shifts.util.NotificationHelper
import com.cadence.shifts.util.SeasonalHelper
import com.cadence.shifts.util.ThemeHelper
import com.cadence.shifts.util.UpdateCheckResult
import com.cadence.shifts.util.rememberSeasonalMode
import com.cadence.shifts.widget.CadenceWidgetUpdater
import com.cadence.shifts.widget.WidgetPinHelper
import com.cadence.shifts.widget.WidgetSnapshotStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

enum class CadenceTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    OVERVIEW("overview", R.string.nav_overview, Icons.Rounded.Dashboard),
    MY_SCHEDULE("my_schedule", R.string.nav_my_schedule, Icons.Rounded.Today),
    SCHEDULE("schedule", R.string.nav_schedule, Icons.Rounded.CalendarMonth),
    REPORTS("reports", R.string.nav_reports, Icons.Rounded.Assignment),
    APPROVALS("approvals", R.string.nav_approvals, Icons.Rounded.FactCheck),
    HISTORY("history", R.string.nav_history, Icons.Rounded.History),
    TEAM("team", R.string.nav_team, Icons.Rounded.Groups),
    TIME_OFF("time_off", R.string.nav_timeoff, Icons.Rounded.EventBusy),
    NOTIFICATIONS("notifications", R.string.nav_alerts, Icons.Rounded.Notifications)
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun CadenceApp(
    requestedTabRoute: String? = null,
    onConsumedRequestedTab: () -> Unit = {},
    requestedWidgetAction: String? = null,
    onConsumedRequestedWidgetAction: () -> Unit = {}
) {
    val auth = Firebase.auth
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var verificationTick by remember { mutableStateOf(0) }
    val installedAppInfo = remember(context) { AppUpdateChecker.getInstalledAppInfo(context) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isCheckingUpdates by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        NotificationHelper.ensureChannel(context)
        launch {
            val result = AppUpdateChecker.checkForUpdate(context)
            if (result != null) {
                updateResult = result
                if (result.updateAvailable) {
                    showUpdateDialog = true
                }
            }
        }
        if (auth.currentUser == null) {
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { verificationTick++ },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    val isVerified = remember(user, verificationTick) {
        (Firebase.auth.currentUser ?: user)?.isEmailVerified == true
    }

    val appLifecycleOwner = LocalLifecycleOwner.current
    var welcomeTriggerKey by remember { mutableIntStateOf(1) }
    var wasAppStopped by remember { mutableStateOf(false) }

    DisposableEffect(appLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    wasAppStopped = true
                }
                Lifecycle.Event.ON_START -> {
                    if (wasAppStopped) {
                        wasAppStopped = false
                        welcomeTriggerKey++
                    }
                }
                else -> Unit
            }
        }
        appLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { appLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(user, isVerified) {
        if (user == null || !isVerified) {
            BackgroundSyncScheduler.stopBackgroundSync(context)
            if (WidgetSnapshotStore.saveSignedOut(context)) {
                CadenceWidgetUpdater.updateAllAsync(context)
            }
        }
    }

    CadenceAppRevealContainer(
        triggerKey = welcomeTriggerKey,
        displayName = if (isVerified) user?.displayName else null
    ) {
        if (user == null || !isVerified) {
            AuthScreen(
                unverifiedUser = user,
                onAuthSuccess = { verificationTick++ },
                onVerificationConfirmed = { verificationTick++ }
            )
        } else {
            val uid = user.uid
            key(uid) {
                WorkspaceRoot(
                    currentUserId = uid,
                    requestedTabRoute = requestedTabRoute,
                    onConsumedRequestedTab = onConsumedRequestedTab,
                    requestedWidgetAction = requestedWidgetAction,
                    onConsumedRequestedWidgetAction = onConsumedRequestedWidgetAction,
                    installedAppInfo = installedAppInfo,
                    updateResult = updateResult,
                    isCheckingUpdates = isCheckingUpdates,
                    isUpdateDialogShowing = showUpdateDialog,
                    onOpenUpdateDialog = { showUpdateDialog = true },
                    onCheckForUpdates = { onFeedback ->
                        if (!isCheckingUpdates) {
                            isCheckingUpdates = true
                            val loc = LocaleHelper.localizedContext(context)
                            scope.launch {
                                val result = AppUpdateChecker.checkForUpdate(context)
                                isCheckingUpdates = false
                                if (result == null) {
                                    onFeedback(loc.getString(R.string.update_server_unreachable))
                                } else {
                                    updateResult = result
                                    if (result.updateAvailable) {
                                        showUpdateDialog = true
                                    } else {
                                        onFeedback(loc.getString(R.string.latest_version_banner, result.installed.versionName))
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    val activeUpdate = updateResult
    if (showUpdateDialog && activeUpdate != null && activeUpdate.updateAvailable) {
        AppUpdateDialog(
            result = activeUpdate,
            onOpenUrl = { url ->
                showUpdateDialog = false
                AppUpdateChecker.openUrl(context, url)
            },
            onOpenFdroid = {
                showUpdateDialog = false
                AppUpdateChecker.openFdroidRepo(
                    context = context,
                    installSource = activeUpdate.installed.installSource,
                    preferredClientPackage = activeUpdate.installed.primaryInstallerPackage,
                    fdroidRepoUri = activeUpdate.latest.fdroidRepoUri
                )
            },
            onDismiss = { showUpdateDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceRoot(
    currentUserId: String,
    requestedTabRoute: String?,
    onConsumedRequestedTab: () -> Unit,
    requestedWidgetAction: String?,
    onConsumedRequestedWidgetAction: () -> Unit,
    installedAppInfo: AppVersionInfo,
    updateResult: UpdateCheckResult?,
    isCheckingUpdates: Boolean,
    isUpdateDialogShowing: Boolean,
    onOpenUpdateDialog: () -> Unit,
    onCheckForUpdates: (onFeedback: (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CadenceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CadenceViewModel(CadenceRepository(db, Firebase.auth), currentUserId, app)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val workspaceData by viewModel.workspaceData.collectAsStateWithLifecycle()
    val weekSlots by viewModel.weekSlots.collectAsStateWithLifecycle()
    val busyAction by viewModel.busyAction.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf(CadenceTab.OVERVIEW) }
    var openReportModalFromOverview by remember { mutableStateOf(false) }
    var openChangeModalFromWidget by remember { mutableStateOf(false) }
    var reportPreselectedShift by remember { mutableStateOf<Shift?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var hasOsNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var batteryMode by remember {
        mutableStateOf(BatteryOptimizationHelper.getBatteryMode(context))
    }
    var showBatteryOptimizationDialog by remember(currentUserId) { mutableStateOf(false) }
    var batteryPromptedThisSession by remember(currentUserId) { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasOsNotifPermission = granted
        if (granted) {
            val loc = LocaleHelper.localizedContext(context)
            viewModel.showBanner(loc.getString(R.string.device_notifications_enabled_banner))
            val ready = profileState as? ProfileUiState.Ready
            if (ready != null) {
                BackgroundSyncScheduler.ensureBackgroundSync(context, ready.profile.pushNotificationsEnabled)
            }
        }
    }

    var askedNotificationPermissionOnce by remember(currentUserId) { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, profileState) {
        val currentPushEnabled = (profileState as? ProfileUiState.Ready)?.profile?.pushNotificationsEnabled ?: true
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            BackgroundSyncScheduler.onAppForegrounded(context, currentPushEnabled)
        }
        val observer = LifecycleEventObserver { _, event ->
            val push = (profileState as? ProfileUiState.Ready)?.profile?.pushNotificationsEnabled ?: true
            when (event) {
                Lifecycle.Event.ON_START -> {
                    BackgroundSyncScheduler.onAppForegrounded(context, push)
                }
                Lifecycle.Event.ON_RESUME -> {
                    hasOsNotifPermission = NotificationHelper.hasNotificationPermission(context)
                    batteryMode = BatteryOptimizationHelper.getBatteryMode(context)
                    if (profileState is ProfileUiState.Ready) {
                        BackgroundSyncScheduler.onAppForegrounded(context, push)
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    BackgroundSyncScheduler.onAppBackgrounded(context, push)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(requestedTabRoute, requestedWidgetAction) {
        val target = CadenceTab.entries.firstOrNull { it.route == requestedTabRoute }
        if (target != null) {
            activeTab = target
            onConsumedRequestedTab()
        }
        when (requestedWidgetAction) {
            NotificationHelper.ACTION_OPEN_LOG_REPORT -> {
                reportPreselectedShift = null
                openReportModalFromOverview = true
                activeTab = CadenceTab.REPORTS
                onConsumedRequestedWidgetAction()
            }
            NotificationHelper.ACTION_OPEN_REQUEST_CHANGE -> {
                openChangeModalFromWidget = true
                activeTab = CadenceTab.OVERVIEW
                onConsumedRequestedWidgetAction()
            }
        }
    }

    LaunchedEffect(profileState, hasOsNotifPermission, batteryMode, isUpdateDialogShowing) {
        val ready = profileState as? ProfileUiState.Ready ?: return@LaunchedEffect
        BackgroundSyncScheduler.ensureBackgroundSync(context, ready.profile.pushNotificationsEnabled)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasOsNotifPermission &&
            ready.profile.pushNotificationsEnabled &&
            !askedNotificationPermissionOnce
        ) {
            askedNotificationPermissionOnce = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return@LaunchedEffect
        }

        if (!isUpdateDialogShowing &&
            ready.profile.pushNotificationsEnabled &&
            batteryMode == BatteryMode.RESTRICTED &&
            !batteryPromptedThisSession
        ) {
            batteryPromptedThisSession = true
            showBatteryOptimizationDialog = true
        }
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    LaunchedEffect(viewModel) {
        RealtimeAlertMonitor.incomingBannerEvents.collect { message ->
            viewModel.showBanner(message)
        }
    }

    // Back press from secondary tabs returns to Overview cleanly
    BackHandler(enabled = activeTab != CadenceTab.OVERVIEW) {
        activeTab = CadenceTab.OVERVIEW
    }

    val palette = MaterialTheme.cadenceColors
    val seasonalMode = rememberSeasonalMode()
    when (val pState = profileState) {
        ProfileUiState.Loading -> {
            val infiniteTransition = rememberInfiniteTransition(label = "workspace_loading_pulse")
            val logoScale by infiniteTransition.animateFloat(
                initialValue = 0.94f,
                targetValue = 1.06f,
                animationSpec = infiniteRepeatable(
                    animation = tween(900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "loading_logo_scale"
            )
            CadenceAmbientBackground {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .graphicsLayer {
                                    scaleX = logoScale
                                    scaleY = logoScale
                                }
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(listOf(HeroMidnightStart, Blue700))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = stringResource(R.string.app_name),
                                tint = PureWhite,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                            color = palette.brandAccent
                        )
                        Text(
                            text = stringResource(R.string.loading_workspace),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        is ProfileUiState.Error -> {
            CadenceAmbientBackground {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CadenceCard(modifier = Modifier.widthIn(max = 460.dp)) {
                        Text(stringResource(R.string.workspace_load_error), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Text(pState.message, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.hydrateCurrentUser() }) {
                                Text(stringResource(R.string.retry))
                            }
                            OutlinedButton(onClick = {
                                BackgroundSyncScheduler.stopBackgroundSync(context)
                                GoogleAuthHelper.signOut(credentialManager, scope)
                            }) {
                                Text(stringResource(R.string.sign_out))
                            }
                        }
                    }
                }
            }
        }

        is ProfileUiState.Ready -> {
            val data: WorkspaceUiData = workspaceData ?: WorkspaceUiData(profile = pState.profile)
            val bottomBarTabs = listOf(
                CadenceTab.OVERVIEW,
                CadenceTab.SCHEDULE,
                CadenceTab.REPORTS,
                CadenceTab.APPROVALS,
                CadenceTab.TEAM
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Surface(
                            color = palette.navContainer.copy(alpha = 0.96f),
                            shadowElevation = 2.dp
                        ) {
                            Column {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = Color.Transparent,
                                        titleContentColor = palette.textPrimary
                                    ),
                                    title = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(modifier = Modifier.size(34.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            Brush.linearGradient(listOf(HeroMidnightStart, Blue700))
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Schedule,
                                                        contentDescription = null,
                                                        tint = PureWhite,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                SeasonalLogoAccent(
                                                    mode = seasonalMode,
                                                    size = 22.dp,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 7.dp, y = (-9).dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = stringResource(R.string.app_name),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                AnimatedContent(
                                                    targetState = activeTab,
                                                    transitionSpec = {
                                                        (fadeIn(tween(180)) + slideInVertically { it / 3 }) togetherWith
                                                            (fadeOut(tween(130)) + slideOutVertically { -it / 3 })
                                                    },
                                                    label = "topbar_tab_label"
                                                ) { tab ->
                                                    Text(
                                                        text = stringResource(tab.labelRes),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.brandAccentStrong,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    actions = {
                                        if (!useRail) {
                                            IconButton(
                                                onClick = { activeTab = CadenceTab.HISTORY },
                                                modifier = Modifier.testTag("top_history_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.History,
                                                    contentDescription = stringResource(R.string.nav_history),
                                                    tint = if (activeTab == CadenceTab.HISTORY) palette.navSelectedFg else palette.textSecondary
                                                )
                                            }

                                            IconButton(
                                                onClick = { activeTab = CadenceTab.TIME_OFF },
                                                modifier = Modifier.testTag("top_timeoff_button")
                                            ) {
                                                BadgedBox(
                                                    badge = {
                                                        if (data.pendingTimeOffCount > 0) {
                                                            Badge { Text("${data.pendingTimeOffCount}") }
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.EventBusy,
                                                        contentDescription = stringResource(R.string.cd_time_off_requests),
                                                        tint = if (activeTab == CadenceTab.TIME_OFF) palette.navSelectedFg else palette.textSecondary
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = { activeTab = CadenceTab.NOTIFICATIONS },
                                                modifier = Modifier.testTag("top_notifications_button")
                                            ) {
                                                BadgedBox(
                                                    badge = {
                                                        if (data.unreadNotificationsCount > 0) {
                                                            Badge { Text("${data.unreadNotificationsCount}") }
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Notifications,
                                                        contentDescription = stringResource(R.string.cd_notifications),
                                                        tint = if (activeTab == CadenceTab.NOTIFICATIONS) palette.navSelectedFg else palette.textSecondary
                                                    )
                                                }
                                            }
                                        }

                                        IconButton(
                                            onClick = { showProfileDialog = true },
                                            modifier = Modifier.testTag("top_profile_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Settings,
                                                contentDescription = stringResource(R.string.profile_settings),
                                                tint = palette.textPrimary
                                            )
                                        }
                                    }
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.hairline)
                                SeasonalGarlandStrip(
                                    mode = seasonalMode,
                                    height = 16.dp,
                                    count = if (useRail) 18 else 10
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            Surface(
                                color = palette.navContainer,
                                shadowElevation = 6.dp
                            ) {
                                Column {
                                    HorizontalDivider(thickness = 1.dp, color = palette.hairline)
                                    NavigationBar(
                                        containerColor = palette.navContainer,
                                        tonalElevation = 0.dp,
                                        modifier = Modifier.navigationBarsPadding()
                                    ) {
                                        bottomBarTabs.forEach { tab ->
                                            val selected = activeTab == tab
                                            val tabLabel = stringResource(tab.labelRes)
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { activeTab = tab },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = palette.navSelectedFg,
                                                    selectedTextColor = palette.navSelectedFg,
                                                    indicatorColor = palette.navSelectedBg,
                                                    unselectedIconColor = palette.navUnselectedFg,
                                                    unselectedTextColor = palette.navUnselectedFg
                                                ),
                                                icon = {
                                                    val badgeCount = when (tab) {
                                                        CadenceTab.APPROVALS -> data.pendingApprovalsCount
                                                        CadenceTab.SCHEDULE -> data.conflictShiftsCount
                                                        else -> 0
                                                    }
                                                    BadgedBox(
                                                        badge = {
                                                            if (badgeCount > 0) {
                                                                Badge { Text("$badgeCount") }
                                                            }
                                                        }
                                                    ) {
                                                        Icon(tab.icon, contentDescription = tabLabel)
                                                    }
                                                },
                                                label = {
                                                    Text(
                                                        text = tabLabel,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                    )
                                                },
                                                modifier = Modifier.testTag("nav_${tab.route}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    CadenceAmbientBackground(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = palette.navContainer,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    CadenceTab.entries.forEach { tab ->
                                        val badgeCount = when (tab) {
                                            CadenceTab.APPROVALS -> data.pendingApprovalsCount
                                            CadenceTab.TIME_OFF -> data.pendingTimeOffCount
                                            CadenceTab.NOTIFICATIONS -> data.unreadNotificationsCount
                                            CadenceTab.SCHEDULE -> data.conflictShiftsCount
                                            else -> 0
                                        }
                                        val tabLabel = stringResource(tab.labelRes)
                                        NavigationRailItem(
                                            selected = activeTab == tab,
                                            onClick = { activeTab = tab },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = palette.navSelectedFg,
                                                selectedTextColor = palette.navSelectedFg,
                                                indicatorColor = palette.navSelectedBg,
                                                unselectedIconColor = palette.navUnselectedFg,
                                                unselectedTextColor = palette.navUnselectedFg
                                            ),
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (badgeCount > 0) {
                                                            Badge { Text("$badgeCount") }
                                                        }
                                                    }
                                                ) {
                                                    Icon(tab.icon, contentDescription = tabLabel)
                                                }
                                            },
                                            label = { Text(tabLabel) },
                                            modifier = Modifier.testTag("rail_${tab.route}")
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 1040.dp)
                                ) {
                                    AnimatedContent(
                                        targetState = activeTab,
                                        transitionSpec = {
                                            (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                                slideInVertically(
                                                    animationSpec = spring(
                                                        dampingRatio = 0.88f,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                ) { it / 28 } +
                                                scaleIn(initialScale = 0.985f, animationSpec = tween(240))) togetherWith
                                                (fadeOut(tween(150)) + scaleOut(targetScale = 0.99f, animationSpec = tween(150)))
                                        },
                                        label = "cadence_tab_transition"
                                    ) { currentTab ->
                                        when (currentTab) {
                                            CadenceTab.OVERVIEW -> OverviewScreen(
                                                data = data,
                                                openChangeModalInitially = openChangeModalFromWidget,
                                                onConsumedChangeModal = { openChangeModalFromWidget = false },
                                                onNavigateToMySchedule = { activeTab = CadenceTab.MY_SCHEDULE },
                                                onNavigateToSchedule = { activeTab = CadenceTab.SCHEDULE },
                                                onNavigateToApprovals = { activeTab = CadenceTab.APPROVALS },
                                                onNavigateToHistory = { activeTab = CadenceTab.HISTORY },
                                                onNavigateToTimeOff = { activeTab = CadenceTab.TIME_OFF },
                                                onNavigateToNotifications = { activeTab = CadenceTab.NOTIFICATIONS },
                                                onOpenLogReport = {
                                                    reportPreselectedShift = null
                                                    openReportModalFromOverview = true
                                                    activeTab = CadenceTab.REPORTS
                                                },
                                                onSubmitScheduleChange = viewModel::submitScheduleChange
                                            )

                                            CadenceTab.MY_SCHEDULE -> MyScheduleScreen(
                                                data = data,
                                                onNavigateToTeamSchedule = { activeTab = CadenceTab.SCHEDULE },
                                                onOpenLogReportForShift = { shift ->
                                                    reportPreselectedShift = shift
                                                    openReportModalFromOverview = true
                                                    activeTab = CadenceTab.REPORTS
                                                },
                                                onSubmitScheduleChange = viewModel::submitScheduleChange,
                                                onUpdateShift = viewModel::updateShift,
                                                onDeleteShift = viewModel::deleteShift
                                            )

                                            CadenceTab.SCHEDULE -> ScheduleFairnessScreen(
                                                data = data,
                                                weekSlots = weekSlots,
                                                busyAction = busyAction,
                                                onNavigateToMySchedule = { activeTab = CadenceTab.MY_SCHEDULE },
                                                onArrangeOverlaps = viewModel::arrangeAllOverlapsByFairness,
                                                onAssignOpenShifts = { viewModel.assignOpenShiftsByFairness(false) },
                                                onGenerateWeekSchedule = viewModel::generateWeeklySchedule,
                                                onUpdateWeekSlots = viewModel::updateWeekSlots,
                                                onCreateShift = viewModel::createShift,
                                                onUpdateShift = viewModel::updateShift,
                                                onDeleteShift = viewModel::deleteShift,
                                                onSubmitScheduleChange = viewModel::submitScheduleChange,
                                                onSubmitAvailability = viewModel::submitShiftAvailability,
                                                onWithdrawSubmission = viewModel::withdrawSubmission
                                            )

                                            CadenceTab.REPORTS -> ShiftReportsScreen(
                                                data = data,
                                                busyAction = busyAction,
                                                openModalInitially = openReportModalFromOverview,
                                                initialShiftForReport = reportPreselectedShift,
                                                onConsumedInitialModal = {
                                                    openReportModalFromOverview = false
                                                    reportPreselectedShift = null
                                                },
                                                onSubmitReport = viewModel::submitShiftReport,
                                                onVerifyOrFlag = viewModel::verifyOrFlagReport
                                            )

                                            CadenceTab.APPROVALS -> ManagerApprovalsScreen(
                                                data = data,
                                                busyAction = busyAction,
                                                onAcceptAll = viewModel::acceptAllPendingChanges,
                                                onDecide = viewModel::decideScheduleChange,
                                                onSubmitScheduleChange = viewModel::submitScheduleChange,
                                                onNavigateToHistory = { activeTab = CadenceTab.HISTORY }
                                            )

                                            CadenceTab.HISTORY -> ShiftHistoryScreen(
                                                data = data
                                            )

                                            CadenceTab.TIME_OFF -> TimeOffRequestsScreen(
                                                data = data,
                                                busyAction = busyAction,
                                                onCreateTimeOff = viewModel::createTimeOffRequest,
                                                onWithdrawTimeOff = viewModel::withdrawTimeOffRequest,
                                                onDecideTimeOff = viewModel::decideTimeOffRequest
                                            )

                                            CadenceTab.NOTIFICATIONS -> NotificationsScreen(
                                                data = data,
                                                hasOsNotificationPermission = hasOsNotifPermission,
                                                batteryMode = batteryMode,
                                                busyAction = busyAction,
                                                onRequestOsPermission = {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                },
                                                onOpenBatteryDialog = { showBatteryOptimizationDialog = true },
                                                onSendTestAlert = viewModel::sendTestAlert,
                                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                                onToggleRead = viewModel::markNotificationRead
                                            )

                                            CadenceTab.TEAM -> TeamHoursScreen(
                                                data = data,
                                                busyAction = busyAction,
                                                onSeedSampleData = viewModel::seedSampleData,
                                                onAddRosterStaff = viewModel::addRosterMember,
                                                onToggleManagerRole = viewModel::toggleManagerRole
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showProfileDialog) {
                ProfileSettingsDialog(
                    data = data,
                    installedAppInfo = installedAppInfo,
                    updateResult = updateResult,
                    isCheckingUpdates = isCheckingUpdates,
                    onOpenUpdateDialog = {
                        showProfileDialog = false
                        onOpenUpdateDialog()
                    },
                    onCheckForUpdates = {
                        onCheckForUpdates { msg -> viewModel.showBanner(msg) }
                    },
                    onPinWidgetFeedback = { msg -> viewModel.showBanner(msg) },
                    onDismiss = { showProfileDialog = false },
                    onSave = { name, dept, target, push ->
                        viewModel.updatePreferences(name, dept, target, push)
                        BackgroundSyncScheduler.ensureBackgroundSync(context, push)
                        showProfileDialog = false
                    },
                    onSignOut = {
                        showProfileDialog = false
                        BackgroundSyncScheduler.stopBackgroundSync(context)
                        WidgetSnapshotStore.saveSignedOut(context)
                        CadenceWidgetUpdater.updateAllAsync(context)
                        GoogleAuthHelper.signOut(credentialManager, scope)
                    }
                )
            }

            if (showBatteryOptimizationDialog) {
                BatteryOptimizationDialog(
                    onOpenAppSettings = {
                        showBatteryOptimizationDialog = false
                        BatteryOptimizationHelper.openAppBatterySettings(context)
                    },
                    onOpenBatteryList = {
                        showBatteryOptimizationDialog = false
                        BatteryOptimizationHelper.openBatteryOptimizationList(context)
                    },
                    onDismiss = { showBatteryOptimizationDialog = false }
                )
            }
        }
    }
}

@Composable
private fun BatteryOptimizationDialog(
    onOpenAppSettings: () -> Unit,
    onOpenBatteryList: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = MaterialTheme.cadenceColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.BatteryAlert,
                contentDescription = null,
                tint = Amber600
            )
        },
        title = {
            Text(
                text = stringResource(R.string.battery_dialog_title),
                color = palette.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.battery_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Text(
                    text = stringResource(R.string.battery_dialog_steps),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenAppSettings,
                modifier = Modifier.testTag("battery_dialog_open_settings")
            ) {
                Text(stringResource(R.string.battery_dialog_open_settings))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onOpenBatteryList,
                    modifier = Modifier.testTag("battery_dialog_all_list")
                ) {
                    Text(stringResource(R.string.battery_dialog_all_list))
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("battery_dialog_later")
                ) {
                    Text(stringResource(R.string.battery_dialog_later))
                }
            }
        }
    )
}

@Composable
private fun AppUpdateDialog(
    result: UpdateCheckResult,
    onOpenUrl: (String) -> Unit,
    onOpenFdroid: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = MaterialTheme.cadenceColors
    val source = result.installed.installSource
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = palette.brandAccent
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_dialog_title),
                color = palette.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.infoBg,
                    border = BorderStroke(1.dp, palette.borderStrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "v${result.installed.versionName}  →  v${result.latest.versionName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.infoFg
                        )
                        Text(
                            text = stringResource(R.string.source_format, stringResource(source.labelRes)),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.update_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )

                if (result.latest.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surfaceSubtle,
                        border = BorderStroke(1.dp, palette.borderStrong)
                    ) {
                        Text(
                            text = result.latest.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }

                if (source == InstallSource.DIRECT_OR_UNKNOWN) {
                    OutlinedButton(
                        onClick = onOpenFdroid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_dialog_open_fdroid_secondary")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.update_open_fdroid))
                    }
                }
            }
        },
        confirmButton = {
            val primaryLabel = when (source) {
                InstallSource.FDROID -> stringResource(R.string.update_open_fdroid)
                InstallSource.GITHUB -> stringResource(R.string.update_open_github)
                InstallSource.DIRECT_OR_UNKNOWN -> stringResource(R.string.update_open_github)
            }
            Button(
                onClick = {
                    if (source == InstallSource.FDROID) {
                        onOpenFdroid()
                    } else {
                        onOpenUrl(result.latest.downloadPageUrl)
                    }
                },
                modifier = Modifier.testTag("update_dialog_open_primary")
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(primaryLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("update_dialog_later")
            ) {
                Text(stringResource(R.string.update_later))
            }
        }
    )
}

@Composable
private fun ProfileSettingsDialog(
    data: WorkspaceUiData,
    installedAppInfo: AppVersionInfo,
    updateResult: UpdateCheckResult?,
    isCheckingUpdates: Boolean,
    onOpenUpdateDialog: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onPinWidgetFeedback: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, dept: String, weeklyTarget: Double, pushEnabled: Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val palette = MaterialTheme.cadenceColors
    var name by remember { mutableStateOf(data.profile.displayName) }
    var dept by remember { mutableStateOf(data.profile.department) }
    var targetText by remember { mutableStateOf(data.profile.weeklyHoursTarget.toInt().toString()) }
    var pushEnabled by remember { mutableStateOf(data.profile.pushNotificationsEnabled) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showSeasonalDialog by remember { mutableStateOf(false) }

    val roleLabel = if (data.isManager) {
        stringResource(R.string.role_manager)
    } else {
        stringResource(R.string.role_staff)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = palette.surface,
        title = {
            Text(
                stringResource(R.string.profile_settings),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.infoBg.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, palette.hairline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val initial = data.profile.displayName.trim().firstOrNull()?.uppercase() ?: "C"
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(HeroMidnightStart, Blue700))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = data.profile.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = data.profile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill(
                            label = roleLabel,
                            tone = if (data.isManager) BadgeTone.INFO else BadgeTone.NEUTRAL
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.display_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dept,
                    onValueChange = { dept = it },
                    label = { Text(stringResource(R.string.department_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.weekly_hours_target_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.enable_push_alerts),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Switch(checked = pushEnabled, onCheckedChange = { pushEnabled = it })
                }

                ThemeSettingsRow(onClick = { showThemeDialog = true })
                LanguageSettingsRow(onClick = { showLanguageDialog = true })
                SeasonalSettingsRow(onClick = { showSeasonalDialog = true })

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceSubtle,
                    border = BorderStroke(1.dp, palette.borderStrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.widget_pin_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.widget_pin_section_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        OutlinedButton(
                            onClick = {
                                val loc = LocaleHelper.localizedContext(context)
                                val pinned = WidgetPinHelper.requestPin(context)
                                onPinWidgetFeedback(
                                    loc.getString(
                                        if (pinned) R.string.widget_pin_requested_banner
                                        else R.string.widget_pin_manual_banner
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_home_widget_button")
                        ) {
                            Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(R.string.widget_pin_button))
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceSubtle,
                    border = BorderStroke(1.dp, palette.borderStrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.app_version_format,
                                installedAppInfo.versionName,
                                installedAppInfo.versionCode,
                                stringResource(installedAppInfo.installSource.labelRes)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        if (updateResult?.updateAvailable == true) {
                            Button(
                                onClick = onOpenUpdateDialog,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_update_now_button")
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.update_available_version_format, updateResult.latest.versionName))
                            }
                        } else {
                            OutlinedButton(
                                onClick = onCheckForUpdates,
                                enabled = !isCheckingUpdates,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("check_updates_button")
                            ) {
                                if (isCheckingUpdates) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(stringResource(R.string.checking_for_updates))
                                } else {
                                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(stringResource(R.string.check_for_updates))
                                }
                            }
                        }
                    }
                }

                PlatformLinksCard(compact = true)

                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose600),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.sign_out))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = (targetText.toDoubleOrNull() ?: 40.0).coerceIn(1.0, 80.0)
                    onSave(name, dept, target, pushEnabled)
                },
                enabled = name.isNotBlank() && dept.isNotBlank()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )

    if (showThemeDialog) {
        ThemePickerDialog(
            onDismiss = { showThemeDialog = false },
            onThemeSelected = { mode ->
                showThemeDialog = false
                ThemeHelper.setThemeMode(context, mode)
            }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            onDismiss = { showLanguageDialog = false },
            onLanguageSelected = { option ->
                showLanguageDialog = false
                onDismiss()
                LocaleHelper.setAppLanguage(context, option.tag)
            }
        )
    }

    if (showSeasonalDialog) {
        SeasonalPickerDialog(
            onDismiss = { showSeasonalDialog = false },
            onModeSelected = { mode ->
                showSeasonalDialog = false
                SeasonalHelper.setMode(context, mode)
            }
        )
    }
}
