package com.example.data.firebase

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

data class AppCheckDiagnostics(
    val buildMode: String = if (BuildConfig.DEBUG) "DEBUG" else "RELEASE",
    val providerName: String = "Not Installed",
    val tokenSource: String = "Unavailable",
    val debugToken: String? = null,
    val lastProbeStatus: String = "UNTESTED",
    val lastProbeMessage: String? = null
)

@Volatile
private var installedProviderName: String = "Not Installed"

@Volatile
private var tokenFromIntentExtra: Boolean = false

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is required so DebugAppCheckProviderFactory sees the token immediately.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                tokenFromIntentExtra = true
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                tokenFromIntentExtra = false
                Log.w(TAG, "No debug token found in Intent extra; using device-persisted debug secret.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            installedProviderName = "DebugAppCheckProvider"
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            tokenFromIntentExtra = false
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    installedProviderName = "RecaptchaEnterprise"
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    installedProviderName = "Not Installed (blank site key)"
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                installedProviderName = "Not Installed (missing site key)"
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        installedProviderName = "Init Failed"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

fun readAppCheckDiagnostics(
    context: Context,
    lastProbeStatus: String = "UNTESTED",
    lastProbeMessage: String? = null
): AppCheckDiagnostics {
    val debugToken = if (BuildConfig.DEBUG) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to read local App Check debug secret", e)
            null
        }
    } else {
        null
    }

    val tokenSource = when {
        !BuildConfig.DEBUG -> "Release reCAPTCHA Enterprise"
        tokenFromIntentExtra -> "Intent Extra (AI Studio)"
        !debugToken.isNullOrBlank() -> "Device Generated (Register in Firebase)"
        else -> "Pending First Request"
    }

    return AppCheckDiagnostics(
        buildMode = if (BuildConfig.DEBUG) "DEBUG" else "RELEASE",
        providerName = installedProviderName,
        tokenSource = tokenSource,
        debugToken = debugToken,
        lastProbeStatus = lastProbeStatus,
        lastProbeMessage = lastProbeMessage
    )
}

fun probeAppCheckToken(context: Context, onResult: (AppCheckDiagnostics) -> Unit) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        FirebaseAppCheck.getInstance()
            .getAppCheckToken(true)
            .addOnSuccessListener { tokenResult ->
                val hasToken = tokenResult.token.isNotBlank()
                onResult(
                    readAppCheckDiagnostics(
                        context = context,
                        lastProbeStatus = if (hasToken) "VALID" else "INVALID",
                        lastProbeMessage = if (hasToken) {
                            "App Check token acquired successfully."
                        } else {
                            "Received an empty App Check token."
                        }
                    )
                )
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "App Check token probe failed", e)
                onResult(
                    readAppCheckDiagnostics(
                        context = context,
                        lastProbeStatus = "INVALID",
                        lastProbeMessage = e.localizedMessage ?: "App Check token request failed."
                    )
                )
            }
    } catch (e: Exception) {
        Log.e(TAG, "App Check token probe threw exception", e)
        onResult(
            readAppCheckDiagnostics(
                context = context,
                lastProbeStatus = "INVALID",
                lastProbeMessage = e.localizedMessage ?: "Failed to probe App Check token."
            )
        )
    }
}
