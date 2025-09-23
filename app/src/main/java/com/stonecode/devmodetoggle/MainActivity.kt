package com.stonecode.devmodetoggle

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import android.service.quicksettings.TileService
import com.stonecode.devmodetoggle.databinding.ActivityMainBinding

class MainActivity : ComponentActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setListeners()
    }

    override fun onResume() {
        super.onResume()
        updateUi()
    }

    private fun setListeners() = with(binding) {
        buttonCopyCommand.setOnClickListener { copyAdbCommand() }
        buttonRefreshStatus.setOnClickListener { refreshStatus() }
        buttonOpenDevOptions.setOnClickListener { openDeveloperOptions() }
        buttonToggleDevMode.setOnClickListener { toggleDeveloperMode() }
    }

    private fun refreshStatus() {
        updateUi()
        Toast.makeText(this, getString(R.string.toast_refreshed), Toast.LENGTH_SHORT).show()
    }

    private fun updateUi() = with(binding) {
        if (!hasSecureSettingsPermission()) {
            textStatus.setText(R.string.status_permission_denied)
            layoutInstructions.visibility = View.VISIBLE
            buttonOpenDevOptions.visibility = View.GONE
            buttonToggleDevMode.visibility = View.GONE
            textRawValue.visibility = View.GONE
            return
        }
        layoutInstructions.visibility = View.GONE
        buttonOpenDevOptions.visibility = View.VISIBLE
        buttonToggleDevMode.visibility = View.VISIBLE
        textRawValue.visibility = View.VISIBLE

        val enabled = isDeveloperEnabled()
        textStatus.setText(if (enabled) R.string.status_dev_mode_on else R.string.status_dev_mode_off)
        buttonToggleDevMode.setText(if (enabled) R.string.btn_toggle_dev_mode_on else R.string.btn_toggle_dev_mode_off)
        val raw = getRawDevSetting()
        textRawValue.text = getString(R.string.raw_value_template, raw)
        requestTileRefresh()
    }

    private fun hasSecureSettingsPermission(): Boolean =
        checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    private fun isDeveloperEnabled(): Boolean = getRawDevSetting() == 1

    private fun getRawDevSetting(): Int =
        Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0)

    private fun toggleDeveloperMode() {
        if (!hasSecureSettingsPermission()) {
            Toast.makeText(this, R.string.toast_toggle_failed, Toast.LENGTH_SHORT).show()
            return
        }
        val newValue = if (isDeveloperEnabled()) 0 else 1
        val success = Settings.Global.putInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, newValue)
        if (!success) Toast.makeText(this, R.string.toast_toggle_failed, Toast.LENGTH_SHORT).show()
        updateUi()
        requestTileRefresh()
    }

    private fun copyAdbCommand() {
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("ADB", binding.textAdbCommand.text))
        Toast.makeText(this, getString(R.string.toast_copied), Toast.LENGTH_SHORT).show()
    }

    private fun openDeveloperOptions() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.toast_open_dev_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestTileRefresh() {
        TileService.requestListeningState(
            this,
            ComponentName(this, DeveloperModeTileService::class.java)
        )
    }
}
