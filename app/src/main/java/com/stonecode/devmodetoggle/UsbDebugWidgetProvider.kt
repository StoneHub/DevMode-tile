package com.stonecode.devmodetoggle

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import android.util.Log

class UsbDebugWidgetProvider : AppWidgetProvider() {

    companion object {
        private const val TAG = "UsbDebugWidget"
        const val ACTION_TOGGLE_USB = "com.example.developermodetoggle.action.TOGGLE_USB_DEBUG"
        const val ACTION_REFRESH_USB_WIDGET = "com.example.developermodetoggle.action.REFRESH_USB_WIDGET"

        fun requestRefresh(context: Context) {
            context.sendBroadcast(Intent(ACTION_REFRESH_USB_WIDGET))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_USB -> {
                Log.d(TAG, "Widget toggle clicked")
                if (hasPermission(context)) {
                    toggleUsb(context)
                    updateAll(context)
                } else {
                    // Launch app to show instructions
                    val i = Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                    context.startActivity(i)
                }
            }
            ACTION_REFRESH_USB_WIDGET, AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
                Log.d(TAG, "Widget refresh action: ${intent.action}")
                updateAll(context)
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
        val enabled = if (hasPerm) isUsbEnabled(context) else false

        val statusText = when {
            !hasPerm -> context.getString(R.string.widget_usb_debug_no_permission)
            enabled -> context.getString(R.string.widget_usb_debug_on)
            else -> context.getString(R.string.widget_usb_debug_off)
        }
        views.setTextViewText(R.id.widget_status_text, statusText)
        views.setViewVisibility(R.id.widget_progress, View.GONE)

        // PendingIntent for toggle
        val toggleIntent = Intent(context, UsbDebugWidgetProvider::class.java).apply { action = ACTION_TOGGLE_USB }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pi = PendingIntent.getBroadcast(context, 0, toggleIntent, flags)
        views.setOnClickPendingIntent(R.id.widget_root, pi)

        manager.updateAppWidget(id, views)
    }

    private fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    private fun isUsbEnabled(context: Context): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1

    private fun toggleUsb(context: Context) {
        val current = isUsbEnabled(context)
        val newValue = if (current) 0 else 1
        Settings.Global.putInt(context.contentResolver, Settings.Global.ADB_ENABLED, newValue)
        if (newValue == 1) {
            Settings.Global.putInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 1)
        }
        Log.d(TAG, "Widget toggled USB debugging: $current -> ${!current}")
    }
}
