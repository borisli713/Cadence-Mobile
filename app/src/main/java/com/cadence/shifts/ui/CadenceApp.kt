package com.cadence.shifts.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.cadence.shifts.ui.components.CadenceCard
import com.cadence.shifts.ui.components.LanguagePickerDialog
import com.cadence.shifts.ui.components.LanguageSettingsRow
import com.cadence.shifts.ui.components.PlatformLinksCard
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
import com.cadence.shifts.ui.theme.Blue50
import com.cadence.shifts.ui.theme.Blue600
import com.cadence.shifts.ui.theme.Blue700
import com.cadence.shifts.ui.theme.PureWhite
import com.cadence.shifts.ui.theme.Rose600
import com.cadence.shifts.ui.theme.Slate200
import com.cadence.shifts.ui.theme.Slate50
import com.cadence.shifts.ui.theme.Slate600
import com.cadence.shifts.ui.theme.Slate900
import com.cadence.shifts.ui.viewmodel.CadenceViewModel
import com.cadence.shifts.ui.viewmodel.ProfileUiState
import com.cadence.shifts.ui.viewmodel.WorkspaceUiData
import com.cadence.shifts.util.AppUpdateChecker
import com.cadence.shifts.util.AppVersionInfo
import com.cadence.shifts.util.BatteryOptimizationHelper
import com.cadence.shifts.util.GoogleAuthHelper
import com.cadence.shifts.util.InstallSource
import com.cadence.shifts.util.LocaleHelper
import com.cadence.shifts.util.NotificationHelper
import com.cadence.shifts.util.UpdateCheckResult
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

    LaunchedEffect(user, isVerified) {
        if (user == null || !isVerified) {
            BackgroundSyncScheduler.stopBackgroundSync(context)
            if (WidgetSnapshotStore.saveSignedOut(context)) {
                CadenceWidgetUpdater.updateAllAsync(context)
            }
        } else {
            RealtimeAlertMonitor.startOrUpdate(context)
        }
    }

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

    val activeUpdate = updateResult
    if (showUpdateDialog && activeUpdate != null && activeUpdate.updateAvailable) {
        AppUpdateDialog(
            result = activeUpdate,
            onOpenUrl = { url ->
                showUpdateDialog = false
                AppUpdateChecker.openUrl(context, url)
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
    var isUnrestrictedBattery by remember {
        mutableStateOf(BatteryOptimizationHelper.isUnrestrictedBattery(context))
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
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOsNotifPermission = NotificationHelper.hasNotificationPermission(context)
                isUnrestrictedBattery = BatteryOptimizationHelper.isUnrestrictedBattery(context)
                val ready = profileState as? ProfileUiState.Ready
                if (ready != null) {
                    BackgroundSyncScheduler.ensureBackgroundSync(context, ready.profile.pushNotificationsEnabled)
                }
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

    LaunchedEffect(profileState, hasOsNotifPermission, isUnrestrictedBattery, isUpdateDialogShowing) {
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
            !isUnrestrictedBattery &&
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

    when (val pState = profileState) {
        ProfileUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.loading_workspace),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate600
                    )
                }
            }
        }

        is ProfileUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CadenceCard(modifier = Modifier.widthIn(max = 460.dp)) {
                    Text(stringResource(R.string.workspace_load_error), style = MaterialTheme.typography.titleLarge, color = Slate900)
                    Text(pState.message, style = MaterialTheme.typography.bodySmall, color = Slate600)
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
                    containerColor = Slate50,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = PureWhite,
                                titleContentColor = Slate900
                            ),
                            title = {
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = stringResource(activeTab.labelRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate600
                                    )
                                }
                            },
                            actions = {
                                if (!useRail) {
                                    IconButton(
                                        onClick = { activeTab = CadenceTab.HISTORY },
                                        modifier = Modifier.testTag("top_history_button")
                                    ) {
                                        Icon(Icons.Rounded.History, contentDescription = stringResource(R.string.nav_history))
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
                                            Icon(Icons.Rounded.EventBusy, contentDescription = stringResource(R.string.cd_time_off_requests))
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
                                            Icon(Icons.Rounded.Notifications, contentDescription = stringResource(R.string.cd_notifications))
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { showProfileDialog = true },
                                    modifier = Modifier.testTag("top_profile_button")
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.profile_settings))
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = PureWhite,
                                modifier = Modifier.navigationBarsPadding()
                            ) {
                                bottomBarTabs.forEach { tab ->
                                    val selected = activeTab == tab
                                    val tabLabel = stringResource(tab.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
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
                                        label = { Text(tabLabel) },
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = PureWhite,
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
                                when (activeTab) {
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
                                        isUnrestrictedBattery = isUnrestrictedBattery,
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
    AlertDialog(
        onDismissRequest = onDismiss,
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
                color = Slate900
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.battery_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600
                )
                Text(
                    text = stringResource(R.string.battery_dialog_steps),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate900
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
    onDismiss: () -> Unit
) {
    val source = result.installed.installSource
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = Blue600
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_dialog_title),
                color = Slate900
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Blue50,
                    border = BorderStroke(1.dp, Slate200)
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
                            color = Blue700
                        )
                        Text(
                            text = stringResource(R.string.source_format, stringResource(source.labelRes)),
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate600
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.update_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600
                )

                if (result.latest.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Slate50,
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Text(
                            text = result.latest.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate900,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }

                if (source == InstallSource.DIRECT_OR_UNKNOWN) {
                    OutlinedButton(
                        onClick = { onOpenUrl(AppUpdateChecker.FDROID_REPO_PAGE_URL) },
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
            val primaryUrl = when (source) {
                InstallSource.FDROID -> AppUpdateChecker.FDROID_REPO_PAGE_URL
                InstallSource.GITHUB -> result.latest.downloadPageUrl
                InstallSource.DIRECT_OR_UNKNOWN -> result.latest.downloadPageUrl
            }
            Button(
                onClick = { onOpenUrl(primaryUrl) },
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
    var name by remember { mutableStateOf(data.profile.displayName) }
    var dept by remember { mutableStateOf(data.profile.department) }
    var targetText by remember { mutableStateOf(data.profile.weeklyHoursTarget.toInt().toString()) }
    var pushEnabled by remember { mutableStateOf(data.profile.pushNotificationsEnabled) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val roleLabel = if (data.isManager) {
        stringResource(R.string.role_manager)
    } else {
        stringResource(R.string.role_staff)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_settings)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.email_role_format, data.profile.email, roleLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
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
                    Text(stringResource(R.string.enable_push_alerts), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = pushEnabled, onCheckedChange = { pushEnabled = it })
                }

                LanguageSettingsRow(onClick = { showLanguageDialog = true })

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate50,
                    border = BorderStroke(1.dp, Slate200)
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
                            color = Slate900
                        )
                        Text(
                            text = stringResource(R.string.widget_pin_section_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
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
                    color = Slate50,
                    border = BorderStroke(1.dp, Slate200)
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
                            color = Slate600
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
}
