package com.example.ui.auth

import android.app.Activity
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

private const val AUTH_TAG = "GoogleAuthentication"

data class AuthenticatedUser(
    val uid: String,
    val email: String?
)

enum class AuthIssue {
    CONFIGURATION,
    PLAY_SERVICES,
    MISSING_ID_TOKEN,
    INVALID_CREDENTIAL,
    NETWORK,
    FIREBASE,
    UNKNOWN
}

sealed interface GoogleAuthResult {
    data class Success(val user: AuthenticatedUser) : GoogleAuthResult
    data object Cancelled : GoogleAuthResult
    data class Failure(val issue: AuthIssue) : GoogleAuthResult
}

interface GoogleAuthGateway {
    val currentUser: AuthenticatedUser?

    fun observeAuthState(listener: (AuthenticatedUser?) -> Unit): AutoCloseable

    suspend fun signIn(activity: Activity): GoogleAuthResult

    fun signOut()
}

class FirebaseGoogleAuthGateway(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : GoogleAuthGateway {
    override val currentUser: AuthenticatedUser?
        get() = auth.currentUser?.let { AuthenticatedUser(it.uid, it.email) }

    override fun observeAuthState(listener: (AuthenticatedUser?) -> Unit): AutoCloseable {
        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            listener(firebaseAuth.currentUser?.let { AuthenticatedUser(it.uid, it.email) })
        }
        auth.addAuthStateListener(authListener)
        listener(currentUser)
        return AutoCloseable { auth.removeAuthStateListener(authListener) }
    }

    override suspend fun signIn(activity: Activity): GoogleAuthResult {
        val webClientId = try {
            activity.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            Log.e(AUTH_TAG, "OAuth configuration failed: default_web_client_id is unavailable")
            return GoogleAuthResult.Failure(AuthIssue.CONFIGURATION)
        }
        if (!webClientId.endsWith(".apps.googleusercontent.com")) {
            Log.e(AUTH_TAG, "OAuth configuration failed: web client ID has an invalid format")
            return GoogleAuthResult.Failure(AuthIssue.CONFIGURATION)
        }

        val credential = try {
            val option = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val result = CredentialManager.create(activity).getCredential(activity, request)
            val googleCredential = result.credential
            if (googleCredential !is CustomCredential ||
                googleCredential.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                Log.e(AUTH_TAG, "Google account selection returned an unsupported credential type")
                return GoogleAuthResult.Failure(AuthIssue.INVALID_CREDENTIAL)
            }
            val idToken = try {
                GoogleIdTokenCredential.createFrom(googleCredential.data).idToken
            } catch (_: Exception) {
                ""
            }
            if (idToken.isBlank()) {
                Log.e(AUTH_TAG, "Google credential did not contain an ID token")
                return GoogleAuthResult.Failure(AuthIssue.MISSING_ID_TOKEN)
            }
            idToken
        } catch (_: GetCredentialCancellationException) {
            Log.i(AUTH_TAG, "Google account selection was cancelled")
            return GoogleAuthResult.Cancelled
        } catch (e: GetCredentialException) {
            Log.e(AUTH_TAG, "Google credential retrieval failed; type=${e.javaClass.simpleName}")
            val issue = when {
                e.javaClass.simpleName.contains("network", ignoreCase = true) -> AuthIssue.NETWORK
                e.javaClass.simpleName.contains("playservices", ignoreCase = true) ||
                    e.javaClass.simpleName.contains("providerconfiguration", ignoreCase = true) ->
                    AuthIssue.PLAY_SERVICES
                else -> AuthIssue.CONFIGURATION
            }
            return GoogleAuthResult.Failure(issue)
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google credential retrieval failed; type=${e.javaClass.simpleName}")
            return GoogleAuthResult.Failure(AuthIssue.UNKNOWN)
        }

        return try {
            val firebaseCredential = GoogleAuthProvider.getCredential(credential, null)
            val result = auth.signInWithCredential(firebaseCredential).await()
            val user = result.user
            val authenticatedUser = user?.let { AuthenticatedUser(it.uid, it.email) }
            if (authenticatedUser == null || auth.currentUser?.uid != authenticatedUser.uid) {
                Log.e(AUTH_TAG, "Firebase credential exchange completed without an authenticated user")
                GoogleAuthResult.Failure(AuthIssue.INVALID_CREDENTIAL)
            } else {
                Log.i(AUTH_TAG, "Firebase authentication succeeded")
                GoogleAuthResult.Success(authenticatedUser)
            }
        } catch (e: FirebaseNetworkException) {
            Log.e(AUTH_TAG, "Firebase credential exchange failed; code=NETWORK")
            GoogleAuthResult.Failure(AuthIssue.NETWORK)
        } catch (e: FirebaseAuthException) {
            val code = e.errorCode
            Log.e(AUTH_TAG, "Firebase credential exchange failed; code=$code")
            val issue = when {
                code.contains("NETWORK", ignoreCase = true) -> AuthIssue.NETWORK
                code.contains("CREDENTIAL", ignoreCase = true) ||
                    code.contains("IDP", ignoreCase = true) -> AuthIssue.INVALID_CREDENTIAL
                code.contains("CONFIGURATION", ignoreCase = true) ||
                    code.contains("APP_NOT_AUTHORIZED", ignoreCase = true) -> AuthIssue.CONFIGURATION
                else -> AuthIssue.FIREBASE
            }
            GoogleAuthResult.Failure(issue)
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Firebase credential exchange failed; type=${e.javaClass.simpleName}")
            GoogleAuthResult.Failure(AuthIssue.FIREBASE)
        }
    }

    override fun signOut() {
        auth.signOut()
    }
}
