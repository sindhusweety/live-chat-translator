package com.livechattranslator.app.translation

import android.content.Context
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

/**
 * Thin Kotlin bridge into the shared Python translation core
 * (core/translator_core/engine.py), embedded on-device via Chaquopy.
 *
 * This means translation logic itself is NOT duplicated between
 * Android, desktop, and (eventually) iOS -- this class just calls
 * into the same Python TranslatorEngine that the desktop app and
 * FastAPI server use directly.
 *
 * All calls here are local/in-process; no network request is made
 * for translation itself (only for one-time language pack downloads
 * via ensureLanguagePair).
 */
object TranslationBridge {

    private lateinit var engine: PyObject
    private var initialized = false

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return

        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(context))
        }

        val py = Python.getInstance()
        val module = py.getModule("translator_core")
        engine = module.callAttr("TranslatorEngine")
        initialized = true
    }

    /**
     * Translates text from one language to another using the shared
     * Python engine. Returns null if the language pair isn't installed
     * yet -- callers should prompt the user to download it via
     * ensureLanguagePair() during onboarding/settings rather than
     * triggering a download mid-translation.
     */
    fun translate(text: String, fromCode: String, toCode: String): String? {
        check(initialized) { "TranslationBridge.initialize() must be called first" }

        val isInstalled = engine
            .callAttr("is_pair_installed", fromCode, toCode)
            .toBoolean()

        if (!isInstalled) {
            return null
        }

        return engine.callAttr("translate", text, fromCode, toCode).toString()
    }

    fun isPairInstalled(fromCode: String, toCode: String): Boolean {
        check(initialized) { "TranslationBridge.initialize() must be called first" }
        return engine.callAttr("is_pair_installed", fromCode, toCode).toBoolean()
    }

    /**
     * Downloads and installs a language pair. This DOES require
     * network access and may take a few seconds depending on model
     * size -- call from a background thread/coroutine, never on the
     * main thread, and show progress UI since this is a multi-second
     * blocking operation.
     */
    fun ensureLanguagePair(fromCode: String, toCode: String) {
        check(initialized) { "TranslationBridge.initialize() must be called first" }
        engine.callAttr("ensure_language_pair", fromCode, toCode)
    }
}
