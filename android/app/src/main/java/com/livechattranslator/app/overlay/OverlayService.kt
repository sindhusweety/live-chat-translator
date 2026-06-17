package com.livechattranslator.app.overlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.livechattranslator.app.translation.TranslationBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Draws a small translated-text overlay on top of whatever app is in
 * the foreground (WhatsApp, Snapchat, etc), positioned via
 * TYPE_APPLICATION_OVERLAY.
 *
 * Requires the user to have granted the "Display over other apps"
 * (SYSTEM_ALERT_WINDOW) permission, which is requested explicitly from
 * MainActivity and can be revoked any time in system settings.
 *
 * This service receives raw text batches from ChatReaderAccessibilityService,
 * runs them through TranslationBridge (on-device, no network call per
 * message), and updates the overlay view with the result.
 */
class OverlayService : Service() {

    companion object {
        const val ACTION_NEW_TEXT_BATCH = "com.livechattranslator.app.ACTION_NEW_TEXT_BATCH"
        const val EXTRA_SOURCE_PACKAGE = "extra_source_package"
        const val EXTRA_TEXT_BATCH = "extra_text_batch"
        private const val TAG = "OverlayService"
    }

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var windowManager: WindowManager? = null
    private var overlayView: TextView? = null

    // TODO: surface these in a real settings screen rather than hardcoding.
    private var targetLanguageCode = "es"
    private var sourceLanguageCode = "en"

    override fun onCreate() {
        super.onCreate()
        TranslationBridge.initialize(applicationContext)
        windowManager = ContextCompat.getSystemService(this, WindowManager::class.java)
        createOverlayView()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_NEW_TEXT_BATCH) {
            val texts = intent.getStringArrayListExtra(EXTRA_TEXT_BATCH).orEmpty()
            val lastMessage = texts.lastOrNull()
            if (!lastMessage.isNullOrBlank()) {
                handleNewText(lastMessage)
            }
        }
        return START_NOT_STICKY
    }

    private fun handleNewText(text: String) {
        serviceScope.launch {
            val translated = withContext(Dispatchers.Default) {
                try {
                    TranslationBridge.translate(text, sourceLanguageCode, targetLanguageCode)
                } catch (e: Exception) {
                    Log.e(TAG, "Translation failed", e)
                    null
                }
            }

            if (translated != null) {
                updateOverlayText(translated)
            } else {
                updateOverlayText("[Language pair not installed -- open app settings]")
            }
        }
    }

    private fun createOverlayView() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 200
        }

        val view = TextView(this).apply {
            text = "Live Chat Translator ready"
            setBackgroundColor(Color.parseColor("#CC222222"))
            setTextColor(Color.WHITE)
            setPadding(24, 16, 24, 16)
            textSize = 14f
        }

        try {
            windowManager?.addView(view, params)
            overlayView = view
        } catch (e: Exception) {
            // Most commonly thrown if SYSTEM_ALERT_WINDOW permission was
            // revoked after this service started -- fail gracefully.
            Log.e(TAG, "Failed to add overlay view, permission may be missing", e)
        }
    }

    private fun updateOverlayText(text: String) {
        overlayView?.text = text
    }

    override fun onDestroy() {
        super.onDestroy()
        overlayView?.let { windowManager?.removeView(it) }
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
