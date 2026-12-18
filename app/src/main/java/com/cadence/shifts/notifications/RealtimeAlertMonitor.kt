package com.cadence.shifts.notifications

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import com.cadence.shifts.R
import com.cadence.shifts.data.firebase.toPushNotification
import com.cadence.shifts.data.firebase.toScheduleChangeRequest
import com.cadence.shifts.data.firebase.toShiftReport
import com.cadence.shifts.data.firebase.toTimeOffRequest
import com.cadence.shifts.data.firebase.toUserProfile
import com.cadence.shifts.data.model.PushNotificationRecord
import com.cadence.shifts.data.model.UserRole
import com.cadence.shifts.data.repository.CadenceRepository
import com.cadence.shifts.util.NotificationHelper
import com.cadence.shifts.util.PendingAlertPayload
import com.cadence.shifts.widget.CadenceWidgetUpdater
import com.cadence.shifts.widget.WidgetSnapshotStore
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Coordinates foreground real-time Firestore listeners and battery-friendly closed-app alert
 * checks without holding persistent gRPC sockets open in the background.
 *
 * Live `.snapshots()` streams stay active only while the app UI is in the foreground. When the
 * app is closed or backgrounded, streams are closed immediately and WorkManager / Doze-coalesced
 * background checks invoke [pollServerOnce] under [syncMutex] so alerts stay reliable on
 * "Optimised" battery mode without draining battery.
 */
@OptIn(ExperimentalCoroutinesApi::class)
object RealtimeAlertMonitor {

    private sealed interface StreamEvent {
        data object PushDisabled : StreamEvent
        data class PersonalAlerts(val records: List<PushNotificationRecord>) : StreamEvent
        data class ManagerWork(val payloads: List<PendingAlertPayload>) : StreamEvent
    }

    private const val TAG = "RealtimeAlertMonitor"
    private const val INITIAL_RETRY_BACKOFF_MS = 2_000L
    private const val MAX_RETRY_BACKOFF_MS = 30_000L
    private const val FOREGROUND_NETWORK_DEBOUNCE_MS = 2_500L
    private const val BACKGROUND_NETWORK_DEBOUNCE_MS = 3 * 60 * 1000L
    private const val MIN_POLL_COOLDOWN_MS = 45_000L
    private const val QUIET_WIDGET_REFRESH_INTERVAL_MS = 30 * 60 * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val stateLock = Any()
    private val isAppInForeground = AtomicBoolean(false)

    private val _incomingBannerEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val incomingBannerEvents: SharedFlow<String> = _incomingBannerEvents.asSharedFlow()

    private var monitorJob: Job? = null
    private var activeUid: String? = null
    private var appContextRef: Context? = null
    private var networkRegistered = false

    @Volatile
    private var lastNetworkPollMs: Long = 0L

    @Volatile
    private var lastPollCompletedWallMs: Long = 0L

    @Volatile
    private var lastWidgetRefreshWallMs: Long = 0L

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val ctx = appContextRef ?: return
            val inForeground = isAppInForeground.get()
            val minGap = if (inForeground) FOREGROUND_NETWORK_DEBOUNCE_MS else BACKGROUND_NETWORK_DEBOUNCE_MS
            val now = System.currentTimeMillis()
            if (now - lastNetworkPollMs < minGap) return
            lastNetworkPollMs = now
            scope.launch {
                delay(800L)
                if (isAppInForeground.get()) {
                    startOrUpdate(ctx)
                } else {
                    pollServerOnce(ctx)
                }
            }
        }
    }

    fun isForeground(): Boolean = isAppInForeground.get()

    fun onAppForegrounded(context: Context) {
        isAppInForeground.set(true)
        startOrUpdate(context)
    }

    fun onAppBackgrounded() {
        isAppInForeground.set(false)
        stop()
    }

    fun startOrUpdate(context: Context) {
        val appContext = context.applicationContext
        if (!isAppInForeground.get()) {
            stop()
            return
        }
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) {
            stop()
            return
        }

        val uid = user.uid
        val email = user.email.orEmpty()

        synchronized(stateLock) {
            appContextRef = appContext
            ensureNetworkCallbackRegistered(appContext)
            if (activeUid == uid && monitorJob?.isActive == true) {
                return
            }
            monitorJob?.cancel()
            activeUid = uid
            monitorJob = scope.launch {
                runRealtimeLoop(appContext, uid, email)
            }
        }
    }

    fun stop() {
        synchronized(stateLock) {
            monitorJob?.cancel()
            monitorJob = null
            activeUid = null
        }
    }

    private fun ensureNetworkCallbackRegistered(appContext: Context) {
        if (networkRegistered) return
        runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            cm.registerDefaultNetworkCallback(networkCallback)
            networkRegistered = true
        }.onFailure { error ->
            Log.d(TAG, "Network callback unavailable: ${error.message}")
        }
    }

    private fun isNetworkConnected(appContext: Context): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } else {
            @Suppress("DEPRECATION")
            cm.activeNetworkInfo?.isConnected == true
        }
    }

    private suspend fun runRealtimeLoop(appContext: Context, uid: String, email: String) {
        val databaseId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        val isBootstrapAdmin = email.trim().equals(CadenceRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)

        var backoffMs = INITIAL_RETRY_BACKOFF_MS
        while (currentCoroutineContext().isActive && isAppInForeground.get()) {
            val currentUser = Firebase.auth.currentUser
            if (currentUser == null || !currentUser.isEmailVerified || currentUser.uid != uid) {
                stop()
                return
            }

            try {
                val profileFlow = db.collection("users").document(uid).snapshots()
                val managerDocFlow = db.collection("managers").document(uid).snapshots()

                val roleAndPushFlow = combine(profileFlow, managerDocFlow) { profileSnap, managerSnap ->
                    val profile = profileSnap.toUserProfile()
                    val pushEnabled = profile?.pushNotificationsEnabled ?: true
                    val isManager = isBootstrapAdmin || managerSnap.exists() || profile?.role == UserRole.MANAGER
                    pushEnabled to isManager
                }.distinctUntilChanged()

                val eventFlow = roleAndPushFlow.flatMapLatest { (pushEnabled, isManager) ->
                    if (!pushEnabled) {
                        return@flatMapLatest flowOf(StreamEvent.PushDisabled)
                    }

                    val personalFlow = db.collection("notifications")
                        .whereEqualTo("recipientUid", uid)
                        .snapshots()
                        .map { snap ->
                            val records = snap.documents
                                .mapNotNull { it.toPushNotification() }
                                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                            StreamEvent.PersonalAlerts(records) as StreamEvent
                        }

                    if (!isManager) {
                        personalFlow
                    } else {
                        val changesFlow = db.collection("scheduleChanges")
                            .whereEqualTo("status", "pending")
                            .snapshots()
                        val timeOffFlow = db.collection("timeOffRequests")
                            .whereEqualTo("status", "pending")
                            .snapshots()
                        val reportsFlow = db.collection("shiftReports")
                            .whereEqualTo("status", "submitted")
                            .snapshots()

                        val managerWorkFlow = combine(
                            changesFlow,
                            timeOffFlow,
                            reportsFlow
                        ) { chgSnap, toSnap, repSnap ->
                            val payloads = NotificationHelper.buildManagerWorkPayloads(
                                context = appContext,
                                managerUid = uid,
                                scheduleChanges = chgSnap.documents.mapNotNull { it.toScheduleChangeRequest() },
                                timeOffRequests = toSnap.documents.mapNotNull { it.toTimeOffRequest() },
                                shiftReports = repSnap.documents.mapNotNull { it.toShiftReport() }
                            )
                            StreamEvent.ManagerWork(payloads) as StreamEvent
                        }

                        merge(personalFlow, managerWorkFlow)
                    }
                }

                eventFlow.collect { event ->
                    backoffMs = INITIAL_RETRY_BACKOFF_MS
                    if (!isAppInForeground.get() || Firebase.auth.currentUser?.uid != uid) {
                        stop()
                        return@collect
                    }
                    when (event) {
                        StreamEvent.PushDisabled -> {
                            processPersonalAlerts(appContext, uid, emptyList(), pushEnabled = false)
                        }
                        is StreamEvent.PersonalAlerts -> {
                            processPersonalAlerts(appContext, uid, event.records, pushEnabled = true)
                        }
                        is StreamEvent.ManagerWork -> {
                            processManagerWork(appContext, uid, event.payloads, pushEnabled = true)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "Realtime listener interrupted; retrying in ${backoffMs}ms: ${e.message}")
            }

            if (!isAppInForeground.get()) break
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(MAX_RETRY_BACKOFF_MS)
        }
    }

    /**
     * One-shot Firestore check for unread alerts and pending manager work items, used by
     * WorkManager and Doze-safe background checks without keeping background listeners open.
     */
    suspend fun pollServerOnce(
        context: Context,
        force: Boolean = false
    ): Boolean = coroutineScope {
        val appContext = context.applicationContext
        val currentUser = Firebase.auth.currentUser ?: return@coroutineScope true
        if (!currentUser.isEmailVerified) {
            return@coroutineScope true
        }
        if (!isNetworkConnected(appContext)) {
            return@coroutineScope true
        }

        val now = System.currentTimeMillis()
        if (!force && (now - lastPollCompletedWallMs) < MIN_POLL_COOLDOWN_MS) {
            return@coroutineScope true
        }

        // Ensure fresh Firebase Auth token on cold background wakeups
        runCatching { currentUser.getIdToken(false).await() }

        val uid = currentUser.uid
        val email = currentUser.email.orEmpty()
        val isBootstrapAdmin = email.trim().equals(CadenceRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)

        val databaseId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)

        val profileDeferred = async {
            getDocServerOrCache(db.collection("users").document(uid))
        }
        val managerDeferred = async {
            runCatching { getDocServerOrCache(db.collection("managers").document(uid)) }.getOrNull()
        }
        val alertsDeferred = async {
            runCatching {
                queryServerOrCache(
                    db.collection("notifications")
                        .whereEqualTo("recipientUid", uid)
                        .whereEqualTo("isRead", false)
                )
            }.getOrElse {
                queryServerOrCache(db.collection("notifications").whereEqualTo("recipientUid", uid))
            }
        }

        val profileSnap = profileDeferred.await()
        val profile = profileSnap.toUserProfile()
        val pushEnabled = profile?.pushNotificationsEnabled ?: true
        if (!pushEnabled) {
            BackgroundSyncScheduler.stopBackgroundSync(appContext)
            stop()
            return@coroutineScope false
        }

        val alertsSnap = alertsDeferred.await()
        val records = alertsSnap.documents
            .mapNotNull { it.toPushNotification() }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        var hadNewDeliveries = processPersonalAlerts(appContext, uid, records, pushEnabled = true)

        val managerSnap = managerDeferred.await()
        val isManager = isBootstrapAdmin || managerSnap?.exists() == true || profile?.role == UserRole.MANAGER
        if (isManager) {
            val chgDeferred = async {
                queryServerOrCache(db.collection("scheduleChanges").whereEqualTo("status", "pending"))
            }
            val toDeferred = async {
                queryServerOrCache(db.collection("timeOffRequests").whereEqualTo("status", "pending"))
            }
            val repDeferred = async {
                queryServerOrCache(db.collection("shiftReports").whereEqualTo("status", "submitted"))
            }
            val payloads = NotificationHelper.buildManagerWorkPayloads(
                context = appContext,
                managerUid = uid,
                scheduleChanges = chgDeferred.await().documents.mapNotNull { it.toScheduleChangeRequest() },
                timeOffRequests = toDeferred.await().documents.mapNotNull { it.toTimeOffRequest() },
                shiftReports = repDeferred.await().documents.mapNotNull { it.toShiftReport() }
            )
            if (processManagerWork(appContext, uid, payloads, pushEnabled = true)) {
                hadNewDeliveries = true
            }
        }

        val completedWallMs = System.currentTimeMillis()
        lastPollCompletedWallMs = completedWallMs

        if (!hadNewDeliveries &&
            (isAppInForeground.get() || completedWallMs - lastWidgetRefreshWallMs >= QUIET_WIDGET_REFRESH_INTERVAL_MS)
        ) {
            if (WidgetSnapshotStore.refreshFromFirestore(appContext)) {
                CadenceWidgetUpdater.updateAll(appContext)
            }
            lastWidgetRefreshWallMs = System.currentTimeMillis()
        }

        if (isAppInForeground.get()) {
            startOrUpdate(appContext)
        }
        true
    }

    private suspend fun processPersonalAlerts(
        appContext: Context,
        uid: String,
        records: List<PushNotificationRecord>,
        pushEnabled: Boolean
    ): Boolean {
        val newAlerts = syncMutex.withLock {
            NotificationHelper.filterUnnotifiedAlerts(
                context = appContext,
                uid = uid,
                notifications = records,
                pushEnabled = pushEnabled
            )
        }
        if (newAlerts.isNotEmpty()) {
            NotificationHelper.dispatchNotificationsSequentially(appContext, newAlerts)
            val latest = newAlerts.first()
            _incomingBannerEvents.tryEmit("${latest.title}: ${latest.message}")
            if (WidgetSnapshotStore.refreshFromFirestore(appContext)) {
                CadenceWidgetUpdater.updateAll(appContext)
            }
            lastWidgetRefreshWallMs = System.currentTimeMillis()
            return true
        }
        return false
    }

    private suspend fun processManagerWork(
        appContext: Context,
        uid: String,
        payloads: List<PendingAlertPayload>,
        pushEnabled: Boolean
    ): Boolean {
        val newItems = syncMutex.withLock {
            NotificationHelper.filterNewManagerWorkAlerts(
                context = appContext,
                uid = uid,
                items = payloads,
                pushEnabled = pushEnabled
            )
        }
        if (newItems.isNotEmpty()) {
            NotificationHelper.dispatchManagerPayloadsSequentially(appContext, newItems)
            val latest = newItems.first()
            _incomingBannerEvents.tryEmit("${latest.title}: ${latest.message}")
            if (WidgetSnapshotStore.refreshFromFirestore(appContext)) {
                CadenceWidgetUpdater.updateAll(appContext)
            }
            lastWidgetRefreshWallMs = System.currentTimeMillis()
            return true
        }
        return false
    }

    private suspend fun getDocServerOrCache(ref: DocumentReference): DocumentSnapshot {
        return try {
            ref.get(Source.SERVER).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ref.get().await()
        }
    }

    private suspend fun queryServerOrCache(query: Query): QuerySnapshot {
        return try {
            query.get(Source.SERVER).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            query.get().await()
        }
    }
}
