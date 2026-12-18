package com.cadence.shifts.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cadence.shifts.data.model.NotificationCategory
import com.cadence.shifts.data.model.PushNotificationRecord
import com.cadence.shifts.notifications.BackgroundSyncScheduler
import com.cadence.shifts.notifications.RealtimeAlertMonitor
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import java.util.Date

@RunWith(AndroidJUnit4::class)
class BackgroundNotificationPolicyTest {

    @Test
    fun batteryMode_distinguishesOptimisedAndUnrestrictedWithoutAggressivePolling() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val shadowPowerManager = Shadows.shadowOf(powerManager)

        shadowPowerManager.setIgnoringBatteryOptimizations(context.packageName, false)
        assertFalse(BatteryOptimizationHelper.isUnrestrictedBattery(context))
        assertEquals(BatteryMode.OPTIMISED, BatteryOptimizationHelper.getBatteryMode(context))

        shadowPowerManager.setIgnoringBatteryOptimizations(context.packageName, true)
        assertTrue(BatteryOptimizationHelper.isUnrestrictedBattery(context))
        assertEquals(BatteryMode.UNRESTRICTED, BatteryOptimizationHelper.getBatteryMode(context))
    }

    @Test
    fun backgroundPollInterval_avoidsFrequentWakeupsAndThrottlesInPowerSaveMode() {
        val normalInterval = BackgroundSyncScheduler.computeBackgroundPollIntervalMs(isPowerSaveMode = false)
        val powerSaveInterval = BackgroundSyncScheduler.computeBackgroundPollIntervalMs(isPowerSaveMode = true)

        assertTrue(normalInterval >= 5 * 60 * 1000L)
        assertTrue(powerSaveInterval >= 15 * 60 * 1000L)
        assertTrue(powerSaveInterval > normalInterval)

        RealtimeAlertMonitor.onAppBackgrounded()
        assertFalse(RealtimeAlertMonitor.isForeground())
    }

    @Test
    fun filterUnnotifiedAlerts_surfacesNewUnreadAlertsOnceAcrossBackgroundChecks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uid = "user_bg_test_${System.currentTimeMillis()}"
        val now = Timestamp(Date())

        val firstLaunchAlert = PushNotificationRecord(
            id = "notif_1",
            recipientUid = uid,
            title = "Shift Approved",
            message = "Your shift change was approved.",
            category = NotificationCategory.SHIFT_APPROVED,
            isRead = false,
            createdAt = now
        )

        val firstBatch = NotificationHelper.filterUnnotifiedAlerts(
            context = context,
            uid = uid,
            notifications = listOf(firstLaunchAlert),
            pushEnabled = true
        )
        assertEquals(listOf("notif_1"), firstBatch.map { it.id })

        // Re-running background check with the same alert does not re-notify
        val repeatBatch = NotificationHelper.filterUnnotifiedAlerts(
            context = context,
            uid = uid,
            notifications = listOf(firstLaunchAlert),
            pushEnabled = true
        )
        assertTrue(repeatBatch.isEmpty())

        // A newly created alert arriving later from Web App triggers once
        val newBackgroundAlert = firstLaunchAlert.copy(
            id = "notif_2",
            title = "New Shift Assigned",
            message = "Assigned on Web App."
        )
        val secondBatch = NotificationHelper.filterUnnotifiedAlerts(
            context = context,
            uid = uid,
            notifications = listOf(firstLaunchAlert, newBackgroundAlert),
            pushEnabled = true
        )
        assertEquals(listOf("notif_2"), secondBatch.map { it.id })
    }

    @Test
    fun filterUnnotifiedAlerts_preservesAllAlertsInLargeBatchAnd24HourWindow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uid = "user_batch_test_${System.currentTimeMillis()}"
        val twoHoursAgo = Timestamp(Date(System.currentTimeMillis() - 2 * 60 * 60 * 1000L))

        val sixAlerts = (1..6).map { index ->
            PushNotificationRecord(
                id = "batch_notif_$index",
                recipientUid = uid,
                title = "Shift Update $index",
                message = "Shift update message $index",
                category = NotificationCategory.SHIFT_ASSIGNED,
                isRead = false,
                createdAt = twoHoursAgo
            )
        }

        val firstPass = NotificationHelper.filterUnnotifiedAlerts(
            context = context,
            uid = uid,
            notifications = sixAlerts,
            pushEnabled = true
        )
        assertEquals(6, firstPass.size)
        assertEquals(sixAlerts.map { it.id }, firstPass.map { it.id })

        // Re-evaluating with same list should not duplicate any of the 6 alerts
        val secondPass = NotificationHelper.filterUnnotifiedAlerts(
            context = context,
            uid = uid,
            notifications = sixAlerts,
            pushEnabled = true
        )
        assertTrue(secondPass.isEmpty())
    }

    @Test
    fun filterNewManagerWorkAlerts_seedsBacklogFirstAndAlertsOnNewRequests() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mgrUid = "mgr_bg_test_${System.currentTimeMillis()}"

        val existingItem = PendingAlertPayload(
            id = "mgr_chg_existing",
            title = "New Shift Request",
            message = "Existing pending item",
            targetTabRoute = NotificationHelper.TAB_APPROVALS
        )

        // First launch seeds existing backlog without spamming
        val initial = NotificationHelper.filterNewManagerWorkAlerts(
            context = context,
            uid = mgrUid,
            items = listOf(existingItem),
            pushEnabled = true
        )
        assertTrue(initial.isEmpty())

        // Newly arriving pending request triggers once
        val newItem = PendingAlertPayload(
            id = "mgr_to_new1",
            title = "New Time-Off Request",
            message = "Alex requested time off",
            targetTabRoute = NotificationHelper.TAB_TIME_OFF
        )
        val afterNew = NotificationHelper.filterNewManagerWorkAlerts(
            context = context,
            uid = mgrUid,
            items = listOf(existingItem, newItem),
            pushEnabled = true
        )
        assertEquals(listOf("mgr_to_new1"), afterNew.map { it.id })

        // Repeat poll does not duplicate
        val repeat = NotificationHelper.filterNewManagerWorkAlerts(
            context = context,
            uid = mgrUid,
            items = listOf(existingItem, newItem),
            pushEnabled = true
        )
        assertTrue(repeat.isEmpty())
    }

    @Test
    fun ensureChannel_removesLegacyPersistentSyncChannelAndKeepsAlertChannel() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("cadence_bg_sync", "Background Shift Sync", NotificationManager.IMPORTANCE_MIN)
            )
            assertTrue(manager.getNotificationChannel("cadence_bg_sync") != null)
        }

        NotificationHelper.ensureChannel(context)
        NotificationHelper.clearPersistentSyncNotification(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertTrue(manager.getNotificationChannel("cadence_bg_sync") == null)
            assertTrue(manager.getNotificationChannel("cadence_shift_alerts") != null)
        }
    }
}
