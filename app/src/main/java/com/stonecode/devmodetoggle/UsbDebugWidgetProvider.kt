package com.stonecode.devmodetoggle

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import android.util.Log
import androidx.annotation.ColorInt

class UsbDebugWidgetProvider : AppWidgetProvider() {

    companion object {
        private const val TAG = "UsbDebugWidget"
        const val ACTION_TOGGLE_USB = "com.example.developermodetoggle.action.TOGGLE_USB_DEBUG"

        fun requestRefresh(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, UsbDebugWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(context, UsbDebugWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_USB -> {
                Log.d(TAG, "Widget toggle clicked")
                if (hasPermission(context)) {
                    toggleUsb(context)
                    requestRefresh(context)
                } else {
                    val i = Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                    context.startActivity(i)
                }
            }
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
                Log.d(TAG, "Widget update action")
                val ids = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                if (ids != null) {
                    val mgr = AppWidgetManager.getInstance(context)
                    ids.forEach { updateWidget(context, mgr, it) }
                } else updateAll(context)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        Log.d(TAG, "onUpdate ids=${appWidgetIds.contentToString()}")
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    private fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, UsbDebugWidgetProvider::class.java))
        ids.forEach { updateWidget(context, manager, it) }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_usb_debug)
        val hasPerm = hasPermission(context)
        val enabled = hasPerm && isUsbEnabled(context)
        val statusText: String
        @ColorInt val color: Int
        when {
            !hasPerm -> {
                statusText = context.getString(R.string.widget_usb_debug_no_permission)
                color = 0xFFB00020.toInt() // red
            }
            enabled -> {
                statusText = context.getString(R.string.widget_usb_debug_on)
                color = 0xFF2E7D32.toInt() // green
            }
            else -> {
                statusText = context.getString(R.string.widget_usb_debug_off)
                color = 0xFF555555.toInt() // gray
            }
        }
        views.setTextViewText(R.id.widget_status_text, statusText)
        views.setInt(R.id.widget_status_text, "setTextColor", color)
        views.setViewVisibility(R.id.widget_progress, View.GONE)

        val toggleIntent = Intent(context, UsbDebugWidgetProvider::class.java).apply { action = ACTION_TOGGLE_USB }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pi = PendingIntent.getBroadcast(context, 0, toggleIntent, flags)
        views.setOnClickPendingIntent(R.id.widget_root, pi)

        manager.updateAppWidget(id, views)
    }

    private fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun isUsbEnabled(context: Context): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1

    private fun toggleUsb(context: Context) {
        val current = isUsbEnabled(context)
        val newValue = if (current) 0 else 1
        val put = Settings.Global.putInt(context.contentResolver, Settings.Global.ADB_ENABLED, newValue)
        if (newValue == 1) Settings.Global.putInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 1)
        Log.d(TAG, "Widget toggled USB debugging: $current -> ${!current} (put=$put)")
    }
}
