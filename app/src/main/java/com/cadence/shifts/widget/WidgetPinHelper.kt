package com.cadence.shifts.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build

object WidgetPinHelper {
    fun canRequestPin(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
        return runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)
    }

    fun requestPin(context: Context): Boolean {
        if (!canRequestPin(context)) return false
        val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
        val provider = ComponentName(context, CadenceWidgetReceiver::class.java)
        return runCatching {
            manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }
}
