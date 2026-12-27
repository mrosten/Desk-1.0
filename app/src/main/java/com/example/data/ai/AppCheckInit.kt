package com.example.data.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
private var isProviderInstalled = false
@Volatile
private var lastDebugToken: String? = null

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()?.trim('"')
            val hasNewToken = !debugToken.isNullOrEmpty() && debugToken != lastDebugToken
            if (hasNewToken) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val debugPrefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE,
                )
                // Synchronous commit() is required before DebugAppCheckProviderFactory initializes.
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                // Clear any cached App Check token so Firebase exchanges the new debug secret immediately.
                context.getSharedPreferences(
                    "com.google.firebase.appcheck.store.$persistenceKey",
                    Context.MODE_PRIVATE,
                ).edit().clear().commit()
                lastDebugToken = debugToken
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else if (lastDebugToken == null) {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            if (!isProviderInstalled || hasNewToken) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
                isProviderInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }
        } else if (!isProviderInstalled) {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName,
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey),
                    )
                    isProviderInstalled = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

fun readDebugAppCheckToken(context: Context): String? {
    if (!BuildConfig.DEBUG) return null
    return runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE,
        )
        debugPrefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
            ?: lastDebugToken
    }.getOrNull()
}

fun appCheckDiagnosticHint(): String = if (BuildConfig.DEBUG) {
    if (lastDebugToken.isNullOrEmpty()) {
        "Build: DEBUG (no debug token in launch intent)."
    } else {
        "Build: DEBUG (debug token present, ${lastDebugToken!!.length} chars)."
    }
} else {
    if (isProviderInstalled) {
        "Build: RELEASE (reCAPTCHA provider installed)."
    } else {
        "Build: RELEASE (reCAPTCHA provider NOT installed)."
    }
}
