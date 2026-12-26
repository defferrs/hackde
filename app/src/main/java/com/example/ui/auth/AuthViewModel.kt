package com.example.ui.auth

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val AUTH_VIEW_MODEL_TAG = "AuthenticationState"

sealed interface AuthenticationState {
    data object Checking : AuthenticationState
    data object Unauthenticated : AuthenticationState
    data object Authenticating : AuthenticationState
    data class Authenticated(val user: AuthenticatedUser) : AuthenticationState
    data class AuthenticationError(val issue: AuthIssue) : AuthenticationState
}

class AuthViewModel(
    private val gateway: GoogleAuthGateway = FirebaseGoogleAuthGateway()
) : ViewModel() {
    private val mutableState = MutableStateFlow<AuthenticationState>(AuthenticationState.Checking)
    val state: StateFlow<AuthenticationState> = mutableState.asStateFlow()
    private val authStateRegistration = gateway.observeAuthState { user ->
        when {
            user != null -> mutableState.value = AuthenticationState.Authenticated(user)
            mutableState.value != AuthenticationState.Authenticating &&
                mutableState.value !is AuthenticationState.AuthenticationError ->
                mutableState.value = AuthenticationState.Unauthenticated
        }
    }

    fun signIn(activity: Activity?) {
        if (mutableState.value == AuthenticationState.Authenticating) return
        if (activity == null) {
            mutableState.value =
                AuthenticationState.AuthenticationError(AuthIssue.CONFIGURATION)
            return
        }
        mutableState.value = AuthenticationState.Authenticating
        viewModelScope.launch {
            try {
                when (val result = gateway.signIn(activity)) {
                    is GoogleAuthResult.Success -> {
                        if (gateway.currentUser?.uid == result.user.uid) {
                            mutableState.value = AuthenticationState.Authenticated(result.user)
                        } else {
                            Log.e(AUTH_VIEW_MODEL_TAG, "Firebase did not retain the authenticated user")
                            mutableState.value =
                                AuthenticationState.AuthenticationError(AuthIssue.INVALID_CREDENTIAL)
                        }
                    }
                    GoogleAuthResult.Cancelled ->
                        mutableState.value = gateway.currentUser?.let {
                            AuthenticationState.Authenticated(it)
                        } ?: AuthenticationState.Unauthenticated
                    is GoogleAuthResult.Failure ->
                        mutableState.value = AuthenticationState.AuthenticationError(result.issue)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AUTH_VIEW_MODEL_TAG, "Authentication flow failed; type=${e.javaClass.simpleName}")
                mutableState.value =
                    AuthenticationState.AuthenticationError(AuthIssue.UNKNOWN)
            }
        }
    }

    fun signOut() {
        gateway.signOut()
        mutableState.value = AuthenticationState.Unauthenticated
    }

    override fun onCleared() {
        authStateRegistration.close()
    }
}
