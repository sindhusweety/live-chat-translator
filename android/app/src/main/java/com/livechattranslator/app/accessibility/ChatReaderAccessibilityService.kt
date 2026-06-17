package com.livechattranslator.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.livechattranslator.app.overlay.OverlayService

/**
 * Reads on-screen text from whatever app is currently in the foreground.
 *
 * This is the component that makes "works inside any app the user
 * allows" possible. It is only active once the user has explicitly
 * enabled it under Settings > Accessibility > Live Chat Translator,
 * and the user can disable it at any time from that same screen.
 *
 * Design notes:
 * - We do NOT send screen text anywhere over the network. Translation
 *   happens fully on-device via the embedded Python engine (Chaquopy).
 * - We deliberately keep this service "dumb": it extracts text nodes
 *   and hands them to OverlayService, which owns all translation and
 *   UI logic. Keeping responsibilities separated makes both easier to
 *   reason about and test.
 * - For a real release, restrict accessibility_service_config.xml's
 *   packageNames to an explicit allow-list of supported chat apps
 *   rather than running system-wide, both for user trust and to
 *   reduce noisy/irrelevant events from unrelated apps.
 */
class ChatReaderAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "ChatReaderService"

        // Apps we currently know how to target. As more apps are
        // verified to expose readable text nodes correctly, add their
        // package name here AND to accessibility_service_config.xml.
        val SUPPORTED_PACKAGES = setOf(
            "com.whatsapp",
            "com.snapchat.android",
            "com.facebook.orca", // Messenger
            "org.telegram.messenger",
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "Accessibility service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val packageName = event.packageName?.toString() ?: return

        if (packageName !in SUPPORTED_PACKAGES) {
            return
        }

        val rootNode = rootInActiveWindow ?: return
        try {
            val extractedTexts = mutableListOf<String>()
            collectTextNodes(rootNode, extractedTexts)

            if (extractedTexts.isNotEmpty()) {
                forwardToOverlay(packageName, extractedTexts)
            }
        } finally {
            rootNode.recycle()
        }
    }

    /**
     * Walks the accessibility node tree collecting visible text.
     * This is a depth-first traversal; chat apps generally expose
     * message text as TextView-backed nodes, so this catches most
     * real message bubbles. Some apps (custom-rendered UI, heavily
     * obfuscated view hierarchies) may not expose clean text nodes --
     * that's a known limitation of the accessibility-tree approach
     * versus pixel-level OCR, and worth flagging to users per-app.
     */
    private fun collectTextNodes(node: AccessibilityNodeInfo, out: MutableList<String>) {
        val text = node.text?.toString()
        if (!text.isNullOrBlank()) {
            out.add(text)
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            try {
                collectTextNodes(child, out)
            } finally {
                child.recycle()
            }
        }
    }

    private fun forwardToOverlay(packageName: String, texts: List<String>) {
        val intent = Intent(this, OverlayService::class.java).apply {
            action = OverlayService.ACTION_NEW_TEXT_BATCH
            putExtra(OverlayService.EXTRA_SOURCE_PACKAGE, packageName)
            putStringArrayListExtra(OverlayService.EXTRA_TEXT_BATCH, ArrayList(texts))
        }
        startService(intent)
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility service interrupted")
    }
}
