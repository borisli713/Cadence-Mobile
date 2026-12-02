package com.cadence.shifts.widget

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cadence.shifts.R
import com.cadence.shifts.data.firebase.toPushNotification
import com.cadence.shifts.data.firebase.toScheduleChangeRequest
import com.cadence.shifts.data.firebase.toShift
import com.cadence.shifts.data.firebase.toUserProfile
import com.cadence.shifts.data.model.ApprovalStatus
import com.cadence.shifts.data.model.ScheduleChangeType
import com.cadence.shifts.data.model.ShiftStatus
import com.cadence.shifts.data.model.UserRole
import com.cadence.shifts.data.repository.CadenceRepository
import com.cadence.shifts.util.LocaleHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

object WidgetActionKeys {
    val TARGET_MODE = ActionParameters.Key<Int>("target_widget_mode")
    val OPEN_SHIFT_ID = ActionParameters.Key<String>("open_shift_id")
}

class RefreshCadenceWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WidgetSyncScheduler.enqueueImmediateRefresh(context)
        WidgetSnapshotStore.refreshFromFirestore(context, forceUpdateTimestamp = true)
        CadenceWidgetUpdater.updateAll(context)
    }
}

class SwitchWidgetModeAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val targetMode = (parameters[WidgetActionKeys.TARGET_MODE] ?: CadenceWidget.MODE_SHIFTS)
            .coerceIn(CadenceWidget.MODE_SHIFTS, CadenceWidget.MODE_OPEN)
        val appContext = context.applicationContext
        updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs[CadenceWidget.KEY_WIDGET_MODE] = targetMode
            prefs[CadenceWidget.KEY_REVISION] = (prefs[CadenceWidget.KEY_REVISION] ?: 0) + 1
            prefs[CadenceWidget.KEY_LANGUAGE_TAG] = LocaleHelper.currentLocale(appContext).toLanguageTag()
        }
        CadenceWidget().update(appContext, glanceId)
    }
}

class MarkAllReadWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext
        val auth = Firebase.auth
        val user = auth.currentUser
        if (user != null && user.isEmailVerified) {
            runCatching {
                user.getIdToken(false).await()
                val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
                val docs = db.collection("notifications")
                    .whereEqualTo("recipientUid", user.uid)
                    .get()
                    .await()
                val unread = docs.documents
                    .mapNotNull { it.toPushNotification() }
                    .filter { !it.isRead }
                if (unread.isNotEmpty()) {
                    CadenceRepository(db, auth).markAllNotificationsRead(unread)
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Log.w("WidgetAction", "Failed to mark notifications read from widget: ${e.message}")
            }
        }
        WidgetSnapshotStore.refreshFromFirestore(appContext, forceUpdateTimestamp = true)
        CadenceWidgetUpdater.updateAll(appContext)
    }
}

class AcceptAllApprovalsWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext
        val auth = Firebase.auth
        val user = auth.currentUser
        if (user != null && user.isEmailVerified) {
            runCatching {
                user.getIdToken(false).await()
                val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
                val profile = runCatching {
                    db.collection("users").document(user.uid).get().await().toUserProfile()
                }.getOrNull()
                val managerDocExists = runCatching {
                    db.collection("managers").document(user.uid).get().await().exists()
                }.getOrDefault(false)
                val isBootstrapAdmin = user.email.orEmpty().trim()
                    .equals(CadenceRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
                val isManager = isBootstrapAdmin || managerDocExists || profile?.role == UserRole.MANAGER
                if (!isManager) return@runCatching

                val pending = db.collection("scheduleChanges")
                    .whereEqualTo("status", ApprovalStatus.PENDING.value)
                    .get()
                    .await()
                    .documents
                    .mapNotNull { it.toScheduleChangeRequest() }
                    .filter { it.status == ApprovalStatus.PENDING }

                if (pending.isNotEmpty()) {
                    val shifts = db.collection("shifts")
                        .whereEqualTo("visibility", "team")
                        .get()
                        .await()
                        .documents
                        .mapNotNull { it.toShift() }
                    val reviewerName = profile?.displayName?.ifBlank { user.displayName.orEmpty() }
                        ?: user.displayName.orEmpty().ifBlank { user.email.orEmpty().substringBefore("@") }
                    CadenceRepository(db, auth).acceptAllPendingChanges(
                        pendingRequests = pending,
                        shifts = shifts,
                        reviewerUid = user.uid,
                        reviewerName = reviewerName
                    )
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Log.w("WidgetAction", "Failed Accept All from widget: ${e.message}")
            }
        }
        WidgetSnapshotStore.refreshFromFirestore(appContext, forceUpdateTimestamp = true)
        CadenceWidgetUpdater.updateAll(appContext)
    }
}

class ClaimOpenShiftWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val shiftId = parameters[WidgetActionKeys.OPEN_SHIFT_ID].orEmpty()
        if (shiftId.isBlank()) return
        val appContext = context.applicationContext
        val auth = Firebase.auth
        val user = auth.currentUser
        if (user != null && user.isEmailVerified) {
            runCatching {
                user.getIdToken(false).await()
                val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
                val shift = db.collection("shifts").document(shiftId).get().await().toShift()
                    ?: return@runCatching
                if (shift.status != ShiftStatus.OPEN || shift.assignedUid.isNotBlank()) {
                    return@runCatching
                }
                val profile = runCatching {
                    db.collection("users").document(user.uid).get().await().toUserProfile()
                }.getOrNull()
                val requesterName = profile?.displayName?.ifBlank { user.displayName.orEmpty() }
                    ?: user.displayName.orEmpty().ifBlank {
                        user.email.orEmpty().substringBefore("@").ifBlank { "Staff" }
                    }
                val loc = LocaleHelper.localizedContext(appContext)
                CadenceRepository(db, auth).submitScheduleChangeRequest(
                    shift = shift,
                    requesterUid = user.uid,
                    requesterName = requesterName,
                    type = ScheduleChangeType.CLAIM,
                    proposedDate = shift.date,
                    proposedStartTime = shift.startTime,
                    proposedEndTime = shift.endTime,
                    proposedAssigneeUid = user.uid,
                    proposedAssigneeName = requesterName,
                    reason = loc.getString(R.string.widget_claim_reason)
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Log.w("WidgetAction", "Failed to claim open shift from widget: ${e.message}")
            }
        }
        WidgetSnapshotStore.refreshFromFirestore(appContext, forceUpdateTimestamp = true)
        CadenceWidgetUpdater.updateAll(appContext)
    }
}

class WidgetSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            WidgetSnapshotStore.refreshFromFirestore(applicationContext)
            CadenceWidgetUpdater.updateAll(applicationContext)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Widget sync worker failed: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "WidgetSyncWorker"
    }
}

object WidgetSyncScheduler {
    private const val PERIODIC_WIDGET_WORK = "cadence_widget_periodic_sync"
    private const val IMMEDIATE_WIDGET_WORK = "cadence_widget_immediate_sync"

    fun schedulePeriodicRefresh(context: Context) {
        val appContext = context.applicationContext
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<WidgetSyncWorker>(30, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        runCatching {
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                PERIODIC_WIDGET_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    fun enqueueImmediateRefresh(context: Context) {
        val appContext = context.applicationContext
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val builder = OneTimeWorkRequestBuilder<WidgetSyncWorker>()
            .setConstraints(constraints)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        }
        runCatching {
            WorkManager.getInstance(appContext).enqueueUniqueWork(
                IMMEDIATE_WIDGET_WORK,
                ExistingWorkPolicy.REPLACE,
                builder.build()
            )
        }
    }

    fun cancelPeriodicRefresh(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            WorkManager.getInstance(appContext).cancelUniqueWork(PERIODIC_WIDGET_WORK)
            WorkManager.getInstance(appContext).cancelUniqueWork(IMMEDIATE_WIDGET_WORK)
        }
    }
}
