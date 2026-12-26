package com.example

import android.app.Activity
import androidx.activity.ComponentActivity
import com.example.ui.auth.AuthIssue
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.AuthenticatedUser
import com.example.ui.auth.AuthenticationState
import com.example.ui.auth.GoogleAuthGateway
import com.example.ui.auth.GoogleAuthResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [36])
class AuthViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var activity: Activity

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    }

    @After
    fun tearDown() {
        activity.finish()
        Dispatchers.resetMain()
    }

    @Test
    fun successfulFirebaseSignInUpdatesStateOnlyForRetainedUser() {
        val gateway = FakeGoogleAuthGateway()
        val viewModel = AuthViewModel(gateway)

        viewModel.signIn(activity)

        assertEquals(
            AuthenticationState.Authenticated(FakeGoogleAuthGateway.user),
            viewModel.state.value
        )
    }

    @Test
    fun accountSelectionCancellationReturnsToUnauthenticatedState() {
        val viewModel = AuthViewModel(FakeGoogleAuthGateway(result = GoogleAuthResult.Cancelled))

        viewModel.signIn(activity)

        assertEquals(AuthenticationState.Unauthenticated, viewModel.state.value)
    }

    @Test
    fun missingIdTokenAndInvalidCredentialAreVisibleErrors() {
        listOf(AuthIssue.MISSING_ID_TOKEN, AuthIssue.INVALID_CREDENTIAL).forEach { issue ->
            val viewModel = AuthViewModel(FakeGoogleAuthGateway(result = GoogleAuthResult.Failure(issue)))

            viewModel.signIn(activity)

            assertEquals(AuthenticationState.AuthenticationError(issue), viewModel.state.value)
        }
    }

    @Test
    fun firebaseAndNetworkFailuresDoNotAuthenticate() {
        listOf(AuthIssue.FIREBASE, AuthIssue.NETWORK).forEach { issue ->
            val viewModel = AuthViewModel(FakeGoogleAuthGateway(result = GoogleAuthResult.Failure(issue)))

            viewModel.signIn(activity)

            assertEquals(AuthenticationState.AuthenticationError(issue), viewModel.state.value)
        }
    }

    @Test
    fun successWithoutFirebaseCurrentUserDoesNotNavigateAsAuthenticated() {
        val gateway = FakeGoogleAuthGateway(
            result = GoogleAuthResult.Success(FakeGoogleAuthGateway.user),
            retainUser = false
        )
        val viewModel = AuthViewModel(gateway)

        viewModel.signIn(activity)

        assertEquals(
            AuthenticationState.AuthenticationError(AuthIssue.INVALID_CREDENTIAL),
            viewModel.state.value
        )
    }

    @Test
    fun authenticatedSessionIsRestoredAndLogoutAllowsAnotherLogin() {
        val gateway = FakeGoogleAuthGateway(currentUser = FakeGoogleAuthGateway.user)
        val firstViewModel = AuthViewModel(gateway)
        assertEquals(
            AuthenticationState.Authenticated(FakeGoogleAuthGateway.user),
            firstViewModel.state.value
        )
        firstViewModel.signOut()
        assertEquals(AuthenticationState.Unauthenticated, firstViewModel.state.value)

        gateway.result = GoogleAuthResult.Success(FakeGoogleAuthGateway.user)
        val nextViewModel = AuthViewModel(gateway)
        nextViewModel.signIn(activity)

        assertEquals(
            AuthenticationState.Authenticated(FakeGoogleAuthGateway.user),
            nextViewModel.state.value
        )
    }

    @Test
    fun duplicateRequestsAreIgnoredAndFailureCanBeRetried() {
        val deferred = CompletableDeferred<GoogleAuthResult>()
        val gateway = FakeGoogleAuthGateway(pending = deferred)
        val viewModel = AuthViewModel(gateway)

        viewModel.signIn(activity)
        viewModel.signIn(activity)
        assertEquals(1, gateway.signInCalls)
        assertEquals(AuthenticationState.Authenticating, viewModel.state.value)

        deferred.complete(GoogleAuthResult.Failure(AuthIssue.NETWORK))
        assertEquals(
            AuthenticationState.AuthenticationError(AuthIssue.NETWORK),
            viewModel.state.value
        )
        gateway.result = GoogleAuthResult.Success(FakeGoogleAuthGateway.user)
        gateway.pending = null
        viewModel.signIn(activity)
        assertEquals(
            AuthenticationState.Authenticated(FakeGoogleAuthGateway.user),
            viewModel.state.value
        )
    }

    private class FakeGoogleAuthGateway(
        var result: GoogleAuthResult = GoogleAuthResult.Success(user),
        private val retainUser: Boolean = true,
        currentUser: AuthenticatedUser? = null,
        var pending: CompletableDeferred<GoogleAuthResult>? = null
    ) : GoogleAuthGateway {
        private var authenticatedUser = currentUser
        private var authStateListener: ((AuthenticatedUser?) -> Unit)? = null
        var signInCalls = 0
            private set

        override val currentUser: AuthenticatedUser?
            get() = authenticatedUser

        override fun observeAuthState(listener: (AuthenticatedUser?) -> Unit): AutoCloseable {
            authStateListener = listener
            listener(authenticatedUser)
            return AutoCloseable { authStateListener = null }
        }

        override suspend fun signIn(activity: Activity): GoogleAuthResult {
            signInCalls++
            val response = pending?.await() ?: this.result
            if (response is GoogleAuthResult.Success && retainUser) {
                authenticatedUser = response.user
                authStateListener?.invoke(authenticatedUser)
            }
            return response
        }

        override fun signOut() {
            authenticatedUser = null
            authStateListener?.invoke(null)
        }

        companion object {
            val user = AuthenticatedUser(uid = "firebase-user-id", email = "user@example.test")
        }
    }
}
