package com.cadence.shifts.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class CadenceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CadenceWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val appContext = context.applicationContext
        val user = Firebase.auth.currentUser
        if (user != null && user.isEmailVerified) {
            WidgetSyncScheduler.schedulePeriodicRefresh(appContext)
            WidgetSyncScheduler.enqueueImmediateRefresh(appContext)
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetSyncScheduler.cancelPeriodicRefresh(context.applicationContext)
    }
}
