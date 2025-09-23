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

class DeveloperModeTileService : TileService() {

    companion object {
        private const val TAG = "DevModeTile"
        const val ACTION_REFRESH_TILE = "com.example.developermodetoggle.ACTION_REFRESH_TILE"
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
        Log.d(TAG, "onStartListening (permission=${hasSecureSettingsPermission()} devEnabled=${isDeveloperEnabled()})")
        updateTileState()
    }

    override fun onStopListening() {
        super.onStopListening()
        Log.d(TAG, "onStopListening")
    }

    override fun onClick() {
        super.onClick()
        val hadPermission = hasSecureSettingsPermission()
        Log.d(TAG, "onClick (permission=$hadPermission devEnabledBefore=${isDeveloperEnabled()})")
        if (!hadPermission) {
            Log.w(TAG, "No WRITE_SECURE_SETTINGS permission; ignoring click")
            qsTile?.apply {
                state = Tile.STATE_UNAVAILABLE
                label = getString(R.string.tile_label_dev_mode)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) subtitle = "No permission"
                updateTile()
            }
            return
        }
        try {
            toggleDeveloperOption()
        } catch (t: Throwable) {
            Log.e(TAG, "Toggle failed", t)
        }
        val after = isDeveloperEnabled()
        Log.d(TAG, "onClick complete (devEnabledAfter=$after)")
        updateTileState()
    }

    private fun toggleDeveloperOption() {
        val enabled = isDeveloperEnabled()
        val newValue = if (enabled) 0 else 1
        val success = Settings.Global.putInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, newValue)
        Log.d(TAG, "Toggling dev mode: $enabled -> ${!enabled} (put success=$success)")
    }

    private fun isDeveloperEnabled(): Boolean =
        Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1

    private fun hasSecureSettingsPermission(): Boolean =
        checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    private fun updateTileState() {
        val tile = qsTile ?: return.also { Log.w(TAG, "qsTile null; cannot update") }
        val permission = hasSecureSettingsPermission()
        val enabled = isDeveloperEnabled()
        Log.d(TAG, "updateTileState(permission=$permission enabled=$enabled)")
        if (!permission) {
            tile.state = Tile.STATE_UNAVAILABLE
            tile.label = getString(R.string.tile_label_dev_mode)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = "No permission"
            tile.icon = Icon.createWithResource(this, R.drawable.ic_dev_mode)
            tile.updateTile()
            return
        }
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.label = getString(R.string.tile_label_dev_mode)
            tile.subtitle = if (enabled) "On" else "Off"
        } else {
            tile.label = if (enabled) "Dev Mode (On)" else "Dev Mode (Off)"
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_dev_mode)
        tile.updateTile()
        Log.d(TAG, "Tile updated: enabled=$enabled state=${tile.state}")
    }
}
