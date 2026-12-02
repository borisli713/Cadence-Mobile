package com.cadence.shifts.widget

import android.content.Context
import android.util.Log
import com.cadence.shifts.R
import com.cadence.shifts.data.firebase.toPushNotification
import com.cadence.shifts.data.firebase.toScheduleChangeRequest
import com.cadence.shifts.data.firebase.toShift
import com.cadence.shifts.data.firebase.toStaffDirectoryEntry
import com.cadence.shifts.data.firebase.toTimeOffRequest
import com.cadence.shifts.data.firebase.toUserProfile
import com.cadence.shifts.data.model.ApprovalStatus
import com.cadence.shifts.data.model.PushNotificationRecord
import com.cadence.shifts.data.model.Shift
import com.cadence.shifts.data.model.ShiftStatus
import com.cadence.shifts.data.model.UserRole
import com.cadence.shifts.data.repository.CadenceRepository
import com.cadence.shifts.ui.viewmodel.WorkspaceUiData
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class WidgetShiftItem(
    val id: String,
    val title: String,
    val department: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val durationHours: Double,
    val statusRaw: String
)

data class WidgetAlertItem(
    val id: String,
    val title: String,
    val message: String,
    val isRead: Boolean,
    val categoryRaw: String
)

data class CadenceWidgetSnapshot(
    val isSignedIn: Boolean = false,
    val uid: String = "",
    val displayName: String = "",
    val roleRaw: String = UserRole.STAFF.value,
    val department: String = "",
    val loggedHours: Double = 0.0,
    val scheduledHours: Double = 0.0,
    val weeklyTarget: Double = 40.0,
    val unreadAlertsCount: Int = 0,
    val pendingApprovalsCount: Int = 0,
    val pendingTimeOffCount: Int = 0,
    val conflictCount: Int = 0,
    val openShiftsCount: Int = 0,
    val upcomingShifts: List<WidgetShiftItem> = emptyList(),
    val openShifts: List<WidgetShiftItem> = emptyList(),
    val recentAlerts: List<WidgetAlertItem> = emptyList(),
    val latestAlertTitle: String = "",
    val latestAlertMessage: String = "",
    val updatedAtMillis: Long = 0L
) {
    val isManager: Boolean get() = roleRaw == UserRole.MANAGER.value
    val totalActiveHours: Double get() = loggedHours + scheduledHours

    fun contentFingerprint(): String = buildString {
        append(isSignedIn).append('|')
        append(uid).append('|')
        append(displayName).append('|')
        append(roleRaw).append('|')
        append(department).append('|')
        append(loggedHours).append('|')
        append(scheduledHours).append('|')
        append(weeklyTarget).append('|')
        append(unreadAlertsCount).append('|')
        append(pendingApprovalsCount).append('|')
        append(pendingTimeOffCount).append('|')
        append(conflictCount).append('|')
        append(openShiftsCount).append('|')
        append(latestAlertTitle).append('|')
        append(latestAlertMessage).append('|')
        upcomingShifts.forEach { s ->
            append(s.id).append(':')
                .append(s.title).append(':')
                .append(s.date).append(':')
                .append(s.startTime).append('-')
                .append(s.endTime).append(':')
                .append(s.statusRaw).append(';')
        }
        append('|')
        openShifts.forEach { s ->
            append(s.id).append(':')
                .append(s.title).append(':')
                .append(s.date).append(':')
                .append(s.startTime).append('-')
                .append(s.endTime).append(';')
        }
        append('|')
        recentAlerts.forEach { a ->
            append(a.id).append(':')
                .append(a.isRead).append(':')
                .append(a.title).append(';')
        }
    }
}

object WidgetSnapshotStore {
    private const val TAG = "WidgetSnapshotStore"
    private const val PREFS_NAME = "cadence_widget_snapshot_prefs"
    private const val KEY_SNAPSHOT_JSON = "snapshot_json"
    private const val KEY_FINGERPRINT = "snapshot_fingerprint"
    private const val MAX_STORED_SHIFTS = 30
    private const val MAX_OPEN_SHIFTS = 100
    private const val MAX_RECENT_ALERTS = 30

    fun loadSnapshot(context: Context): CadenceWidgetSnapshot {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SNAPSHOT_JSON, null)
            ?: return CadenceWidgetSnapshot()

        return runCatching {
            val obj = JSONObject(raw)
            val shifts = parseShiftArray(obj.optJSONArray("upcomingShifts"))
            val openShifts = parseShiftArray(obj.optJSONArray("openShifts"))
            val recentAlerts = parseAlertArray(obj.optJSONArray("recentAlerts"))

            CadenceWidgetSnapshot(
                isSignedIn = obj.optBoolean("isSignedIn", false),
                uid = obj.optString("uid"),
                displayName = obj.optString("displayName"),
                roleRaw = obj.optString("roleRaw", UserRole.STAFF.value),
                department = obj.optString("department"),
                loggedHours = obj.optDouble("loggedHours", 0.0),
                scheduledHours = obj.optDouble("scheduledHours", 0.0),
                weeklyTarget = obj.optDouble("weeklyTarget", 40.0),
                unreadAlertsCount = obj.optInt("unreadAlertsCount", 0),
                pendingApprovalsCount = obj.optInt("pendingApprovalsCount", 0),
                pendingTimeOffCount = obj.optInt("pendingTimeOffCount", 0),
                conflictCount = obj.optInt("conflictCount", 0),
                openShiftsCount = obj.optInt("openShiftsCount", openShifts.size),
                upcomingShifts = shifts,
                openShifts = openShifts,
                recentAlerts = recentAlerts,
                latestAlertTitle = obj.optString("latestAlertTitle"),
                latestAlertMessage = obj.optString("latestAlertMessage"),
                updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
            )
        }.getOrDefault(CadenceWidgetSnapshot())
    }

    private fun parseShiftArray(arr: JSONArray?): List<WidgetShiftItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optJSONObject(i) ?: continue
                add(
                    WidgetShiftItem(
                        id = s.optString("id"),
                        title = s.optString("title"),
                        department = s.optString("department"),
                        date = s.optString("date"),
                        startTime = s.optString("startTime"),
                        endTime = s.optString("endTime"),
                        durationHours = s.optDouble("durationHours", 0.0),
                        statusRaw = s.optString("statusRaw", ShiftStatus.SCHEDULED.value)
                    )
                )
            }
        }
    }

    private fun parseAlertArray(arr: JSONArray?): List<WidgetAlertItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val a = arr.optJSONObject(i) ?: continue
                add(
                    WidgetAlertItem(
                        id = a.optString("id"),
                        title = a.optString("title"),
                        message = a.optString("message"),
                        isRead = a.optBoolean("isRead", false),
                        categoryRaw = a.optString("categoryRaw")
                    )
                )
            }
        }
    }

    fun saveFromWorkspaceData(context: Context, data: WorkspaceUiData): Boolean {
        val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val myStaffEntry = data.staffDirectory.firstOrNull { it.uid == data.profile.uid }
        val loggedHours = myStaffEntry?.totalHoursWorked ?: 0.0
        val scheduledHours = data.myAssignedShifts.sumOf { it.durationHours }

        val upcoming = selectUpcomingShifts(data.myAssignedShifts, todayIso)
        val allOpen = data.shifts.filter { it.status == ShiftStatus.OPEN }
        val openPreview = selectOpenShifts(allOpen, todayIso)
        val recentAlerts = selectRecentAlerts(data.notifications)
        val latestUnread = data.notifications.firstOrNull { !it.isRead } ?: data.notifications.firstOrNull()

        val snapshot = CadenceWidgetSnapshot(
            isSignedIn = true,
            uid = data.profile.uid,
            displayName = data.profile.displayName,
            roleRaw = data.profile.role.value,
            department = data.profile.department,
            loggedHours = loggedHours,
            scheduledHours = scheduledHours,
            weeklyTarget = data.profile.weeklyHoursTarget,
            unreadAlertsCount = data.unreadNotificationsCount,
            pendingApprovalsCount = data.pendingApprovalsCount,
            pendingTimeOffCount = data.pendingTimeOffCount,
            conflictCount = data.conflictShiftsCount,
            openShiftsCount = allOpen.size,
            upcomingShifts = upcoming,
            openShifts = openPreview,
            recentAlerts = recentAlerts,
            latestAlertTitle = latestUnread?.title.orEmpty(),
            latestAlertMessage = latestUnread?.message.orEmpty(),
            updatedAtMillis = System.currentTimeMillis()
        )
        return saveSnapshot(context, snapshot)
    }

    fun saveSignedOut(context: Context): Boolean = saveSnapshot(context, CadenceWidgetSnapshot())

    fun saveSnapshot(context: Context, snapshot: CadenceWidgetSnapshot, forceTimestampUpdate: Boolean = false): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previousFp = prefs.getString(KEY_FINGERPRINT, null)
        val nextFp = snapshot.contentFingerprint()
        if (!forceTimestampUpdate && previousFp == nextFp) {
            return false
        }

        val json = JSONObject().apply {
            put("isSignedIn", snapshot.isSignedIn)
            put("uid", snapshot.uid)
            put("displayName", snapshot.displayName)
            put("roleRaw", snapshot.roleRaw)
            put("department", snapshot.department)
            put("loggedHours", snapshot.loggedHours)
            put("scheduledHours", snapshot.scheduledHours)
            put("weeklyTarget", snapshot.weeklyTarget)
            put("unreadAlertsCount", snapshot.unreadAlertsCount)
            put("pendingApprovalsCount", snapshot.pendingApprovalsCount)
            put("pendingTimeOffCount", snapshot.pendingTimeOffCount)
            put("conflictCount", snapshot.conflictCount)
            put("openShiftsCount", snapshot.openShiftsCount)
            put("latestAlertTitle", snapshot.latestAlertTitle)
            put("latestAlertMessage", snapshot.latestAlertMessage)
            put("updatedAtMillis", snapshot.updatedAtMillis)
            put("upcomingShifts", encodeShiftArray(snapshot.upcomingShifts))
            put("openShifts", encodeShiftArray(snapshot.openShifts))
            put(
                "recentAlerts",
                JSONArray().apply {
                    snapshot.recentAlerts.forEach { alert ->
                        put(
                            JSONObject().apply {
                                put("id", alert.id)
                                put("title", alert.title)
                                put("message", alert.message)
                                put("isRead", alert.isRead)
                                put("categoryRaw", alert.categoryRaw)
                            }
                        )
                    }
                }
            )
        }

        prefs.edit()
            .putString(KEY_SNAPSHOT_JSON, json.toString())
            .putString(KEY_FINGERPRINT, nextFp)
            .apply()
        return true
    }

    private fun encodeShiftArray(items: List<WidgetShiftItem>): JSONArray {
        return JSONArray().apply {
            items.forEach { shift ->
                put(
                    JSONObject().apply {
                        put("id", shift.id)
                        put("title", shift.title)
                        put("department", shift.department)
                        put("date", shift.date)
                        put("startTime", shift.startTime)
                        put("endTime", shift.endTime)
                        put("durationHours", shift.durationHours)
                        put("statusRaw", shift.statusRaw)
                    }
                )
            }
        }
    }

    suspend fun refreshFromFirestore(context: Context, forceUpdateTimestamp: Boolean = false): Boolean = coroutineScope {
        val appContext = context.applicationContext
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) {
            return@coroutineScope saveSignedOut(appContext)
        }

        runCatching { user.getIdToken(false).await() }

        val uid = user.uid
        val email = user.email.orEmpty()
        val isBootstrapAdmin = email.trim().equals(CadenceRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        val databaseId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)

        try {
            val profileDef = async { getDocServerOrCache(db.collection("users").document(uid)) }
            val managerDef = async { runCatching { getDocServerOrCache(db.collection("managers").document(uid)) }.getOrNull() }
            val staffDef = async { runCatching { getDocServerOrCache(db.collection("staffDirectory").document(uid)) }.getOrNull() }
            val assignedShiftsDef = async {
                queryServerOrCache(db.collection("shifts").whereEqualTo("assignedUid", uid))
            }
            val teamShiftsDef = async {
                queryServerOrCache(db.collection("shifts").whereEqualTo("visibility", "team"))
            }
            val alertsDef = async {
                queryServerOrCache(db.collection("notifications").whereEqualTo("recipientUid", uid))
            }

            val profile = profileDef.await().toUserProfile()
            val managerExists = managerDef.await()?.exists() == true
            val isManager = isBootstrapAdmin || managerExists || profile?.role == UserRole.MANAGER
            val staffEntry = staffDef.await()?.toStaffDirectoryEntry()

            val changesDef = async {
                val query = if (isManager) {
                    db.collection("scheduleChanges").whereEqualTo("status", ApprovalStatus.PENDING.value)
                } else {
                    db.collection("scheduleChanges").whereEqualTo("requesterUid", uid)
                }
                queryServerOrCache(query)
            }

            val timeOffDef = async {
                val query = if (isManager) {
                    db.collection("timeOffRequests").whereEqualTo("status", ApprovalStatus.PENDING.value)
                } else {
                    db.collection("timeOffRequests").whereEqualTo("staffUid", uid)
                }
                runCatching { queryServerOrCache(query) }.getOrNull()
            }

            val assignedShifts = assignedShiftsDef.await().documents
                .mapNotNull { it.toShift() }
                .filter { it.status != ShiftStatus.OPEN }
                .sortedWith(compareBy<Shift> { it.date }.thenBy { it.startTime })

            val byId = LinkedHashMap<String, Shift>()
            teamShiftsDef.await().documents.mapNotNull { it.toShift() }.forEach { byId[it.id] = it }
            assignedShifts.forEach { byId[it.id] = it }
            val conflictCount = byId.values.count {
                it.status == ShiftStatus.CONFLICT || it.candidateUids.size > 1
            }
            val allOpenShifts = byId.values.filter { it.status == ShiftStatus.OPEN }

            val notifications = alertsDef.await().documents
                .mapNotNull { it.toPushNotification() }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            val unreadCount = notifications.count { !it.isRead }
            val latestAlert = notifications.firstOrNull { !it.isRead } ?: notifications.firstOrNull()

            val pendingCount = changesDef.await().documents
                .mapNotNull { it.toScheduleChangeRequest() }
                .count { it.status == ApprovalStatus.PENDING }

            val pendingTimeOffCount = timeOffDef.await()?.documents
                ?.mapNotNull { it.toTimeOffRequest() }
                ?.count { it.status == ApprovalStatus.PENDING } ?: 0

            val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val snapshot = CadenceWidgetSnapshot(
                isSignedIn = true,
                uid = uid,
                displayName = profile?.displayName?.ifBlank { user.displayName.orEmpty() }
                    ?: user.displayName.orEmpty().ifBlank { email.substringBefore("@") },
                roleRaw = if (isManager) UserRole.MANAGER.value else UserRole.STAFF.value,
                department = profile?.department ?: staffEntry?.department ?: "",
                loggedHours = staffEntry?.totalHoursWorked ?: 0.0,
                scheduledHours = assignedShifts.sumOf { it.durationHours },
                weeklyTarget = profile?.weeklyHoursTarget ?: staffEntry?.weeklyHoursTarget ?: 40.0,
                unreadAlertsCount = unreadCount,
                pendingApprovalsCount = pendingCount,
                pendingTimeOffCount = pendingTimeOffCount,
                conflictCount = conflictCount,
                openShiftsCount = allOpenShifts.size,
                upcomingShifts = selectUpcomingShifts(assignedShifts, todayIso),
                openShifts = selectOpenShifts(allOpenShifts, todayIso),
                recentAlerts = selectRecentAlerts(notifications),
                latestAlertTitle = latestAlert?.title.orEmpty(),
                latestAlertMessage = latestAlert?.message.orEmpty(),
                updatedAtMillis = System.currentTimeMillis()
            )
            saveSnapshot(appContext, snapshot, forceTimestampUpdate = forceUpdateTimestamp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to refresh widget snapshot from Firestore: ${e.message}")
            false
        }
    }

    private fun selectUpcomingShifts(assignedShifts: List<Shift>, todayIso: String): List<WidgetShiftItem> {
        val upcoming = assignedShifts
            .filter { it.date >= todayIso && it.status != ShiftStatus.COMPLETED }
            .sortedWith(compareBy<Shift> { it.date }.thenBy { it.startTime })
        val chosen = upcoming.ifEmpty {
            assignedShifts.sortedWith(compareByDescending<Shift> { it.date }.thenBy { it.startTime })
        }
        return chosen.take(MAX_STORED_SHIFTS).map { it.toWidgetItem() }
    }

    private fun selectOpenShifts(openShifts: List<Shift>, todayIso: String): List<WidgetShiftItem> {
        val upcomingOpen = openShifts
            .filter { it.date >= todayIso }
            .sortedWith(compareBy<Shift> { it.date }.thenBy { it.startTime })
        val pastOpen = openShifts
            .filter { it.date < todayIso }
            .sortedWith(compareByDescending<Shift> { it.date }.thenBy { it.startTime })
        return (upcomingOpen + pastOpen).take(MAX_OPEN_SHIFTS).map { it.toWidgetItem() }
    }

    private fun selectRecentAlerts(notifications: List<PushNotificationRecord>): List<WidgetAlertItem> {
        return notifications
            .sortedWith(
                compareBy<PushNotificationRecord> { it.isRead }
                    .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
            .take(MAX_RECENT_ALERTS)
            .map { n ->
                WidgetAlertItem(
                    id = n.id,
                    title = n.title,
                    message = n.message,
                    isRead = n.isRead,
                    categoryRaw = n.category.value
                )
            }
    }

    private fun Shift.toWidgetItem(): WidgetShiftItem = WidgetShiftItem(
        id = id,
        title = title,
        department = department,
        date = date,
        startTime = startTime,
        endTime = endTime,
        durationHours = durationHours,
        statusRaw = status.value
    )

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
