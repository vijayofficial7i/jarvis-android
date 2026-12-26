package com.jarvis.assistant.core.security

import android.util.Log
import com.jarvis.assistant.core.domain.interfaces.JarvisLogger
import com.jarvis.assistant.core.domain.validation.InputSanitizer

class RedactingLogger : JarvisLogger {
    override fun info(tag: String, message: String) {
        Log.i(tag, InputSanitizer.redactSecrets(message))
    }

    override fun warn(tag: String, message: String) {
        Log.w(tag, InputSanitizer.redactSecrets(message))
    }

    override fun error(tag: String, message: String, throwable: Throwable?) {
        val safeMsg = InputSanitizer.redactSecrets(message)
        if (throwable != null) {
            Log.e(tag, "$safeMsg (${throwable.javaClass.simpleName})")
        } else {
            Log.e(tag, safeMsg)
        }
    }
}
