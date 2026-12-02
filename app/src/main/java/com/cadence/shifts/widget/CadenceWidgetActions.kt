package com.cadence.shifts.widget

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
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
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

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
