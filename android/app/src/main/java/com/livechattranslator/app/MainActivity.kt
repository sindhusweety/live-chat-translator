package com.livechattranslator.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.appcompat.app.AppCompatActivity
import com.livechattranslator.app.databinding.ActivityMainBinding

/**
 * Entry point and permission onboarding screen.
 *
 * This is the most important screen for user trust: it must clearly
 * explain what the Accessibility Service and overlay permission do
 * and why, BEFORE sending the user to system settings to grant them.
 * Vague or missing disclosure here is both bad practice and a likely
 * Play Store rejection reason for apps requesting Accessibility access.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnEnableAccessibility.setOnClickListener {
            openAccessibilitySettings()
        }

        binding.btnEnableOverlay.setOnClickListener {
            requestOverlayPermission()
        }

        updatePermissionStatusUi()
    }

    override fun onResume() {
        super.onResume()
        // Permissions are granted in system settings outside this
        // activity's lifecycle, so re-check every time we come back
        // to the foreground.
        updatePermissionStatusUi()
    }

    private fun updatePermissionStatusUi() {
        val accessibilityEnabled = isAccessibilityServiceEnabled()
        val overlayEnabled = Settings.canDrawOverlays(this)

        binding.tvAccessibilityStatus.text = if (accessibilityEnabled) {
            getString(R.string.status_enabled)
        } else {
            getString(R.string.status_disabled)
        }

        binding.tvOverlayStatus.text = if (overlayEnabled) {
            getString(R.string.status_enabled)
        } else {
            getString(R.string.status_disabled)
        }

        binding.btnEnableAccessibility.isEnabled = !accessibilityEnabled
        binding.btnEnableOverlay.isEnabled = !overlayEnabled
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName =
            "$packageName/.accessibility.ChatReaderAccessibilityService"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        for (component in splitter) {
            if (component.equals(expectedComponentName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }
}
