package com.stonecode.devmodetoggle

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.provider.Settings
import android.content.pm.PackageManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.stonecode.devmodetoggle.UsbDebugWidgetProvider.Companion.requestRefresh

class DeveloperModeTileService : TileService() { // Keeping class name to avoid manifest change

    companion object {
        private const val TAG = "UsbDebugTile"
        const val ACTION_REFRESH_TILE = "com.example.developermodetoggle.ACTION_REFRESH_TILE"
        private const val KEY_ADB = Settings.Global.ADB_ENABLED // adb (USB debugging) global key
    }

    private val refreshReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d(TAG, "Received refresh broadcast: ${intent?.action}")
            updateTileState()
        }
    }

    override fun onCreate() {
        super.onCreate()
        registerReceiver(refreshReceiver, IntentFilter(ACTION_REFRESH_TILE))
        Log.d(TAG, "onCreate registered receiver for $ACTION_REFRESH_TILE")
    }

    override fun onDestroy() {
        unregisterReceiver(refreshReceiver)
        Log.d(TAG, "onDestroy unregistered receiver")
        super.onDestroy()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        Log.d(TAG, "Tile added")
        updateTileState()
    }

    override fun onStartListening() {
        super.onStartListening()
        Log.d(TAG, "onStartListening (permission=${hasSecureSettingsPermission()} usbEnabled=${isUsbDebuggingEnabled()})")
        updateTileState()
    }

    override fun onStopListening() {
        super.onStopListening()
        Log.d(TAG, "onStopListening")
    }

    override fun onClick() {
        super.onClick()
        val hadPermission = hasSecureSettingsPermission()
        Log.d(TAG, "onClick (permission=$hadPermission usbBefore=${isUsbDebuggingEnabled()})")
        if (!hadPermission) {
            Log.w(TAG, "No WRITE_SECURE_SETTINGS permission; ignoring click")
            qsTile?.apply {
                state = Tile.STATE_UNAVAILABLE
                label = getString(R.string.tile_label_usb_debug)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) subtitle = "No permission"
                updateTile()
            }
            return
        }
        try {
            toggleUsbDebugging()
        } catch (t: Throwable) {
            Log.e(TAG, "Toggle failed", t)
        }
        val after = isUsbDebuggingEnabled()
        Log.d(TAG, "onClick complete (usbAfter=$after)")
        updateTileState()
    }

    private fun toggleUsbDebugging() {
        val enabled = isUsbDebuggingEnabled()
        val newValue = if (enabled) 0 else 1
        val success = Settings.Global.putInt(contentResolver, KEY_ADB, newValue)
        ensureDeveloperOptionsEnabled()
        Log.d(TAG, "Toggling USB debugging: $enabled -> ${!enabled} (put success=$success)")
        // Refresh home screen widget
        requestRefresh(applicationContext)
    }

    private fun ensureDeveloperOptionsEnabled() {
        val devSetSuccess = Settings.Global.putInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 1)
        Log.d(TAG, "ensureDeveloperOptionsEnabled() forced DEVELOPMENT_SETTINGS_ENABLED=1 (success=$devSetSuccess)")
    }

    private fun isUsbDebuggingEnabled(): Boolean =
        Settings.Global.getInt(contentResolver, KEY_ADB, 0) == 1

    private fun hasSecureSettingsPermission(): Boolean =
        checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    private fun updateTileState() {
        val tile = qsTile ?: return.also { Log.w(TAG, "qsTile null; cannot update") }
        val permission = hasSecureSettingsPermission()
        val enabled = isUsbDebuggingEnabled()
        Log.d(TAG, "updateTileState(permission=$permission enabled=$enabled)")
        // Ensure widget reflects any passive changes
        requestRefresh(applicationContext)
        if (!permission) {
            tile.state = Tile.STATE_UNAVAILABLE
            tile.label = getString(R.string.tile_label_usb_debug)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = "No permission"
            tile.icon = Icon.createWithResource(this, R.drawable.ic_dev_mode)
            tile.updateTile()
            return
        }
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.label = getString(R.string.tile_label_usb_debug)
            tile.subtitle = if (enabled) "On" else "Off"
        } else {
            tile.label = if (enabled) "USB Debug (On)" else "USB Debug (Off)"
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_dev_mode)
        tile.updateTile()
        Log.d(TAG, "Tile updated: enabled=$enabled state=${tile.state}")
    }
}
