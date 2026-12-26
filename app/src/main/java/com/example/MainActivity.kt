package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.firebase.configureAppCheck
import com.example.data.model.AppPreferences
import com.example.data.model.UserSettings
import com.example.localization.LocalAppStrings
import com.example.localization.stringsFor
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.AuthenticationState
import com.example.ui.navigation.MainAppShell
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.EthicalSecurityTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // REQUIRED: Configure App Check with launch intent before setContent, ViewModels, or any Firebase call.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        val preferences = AppPreferences(applicationContext)

        setContent {
            EthicalSecurityApp(preferences = preferences)
        }
    }
}

@Composable
private fun EthicalSecurityApp(preferences: AppPreferences) {
    val scope = rememberCoroutineScope()
    val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
    val strings = remember(settings.language) { stringsFor(settings.language) }
    val authViewModel: AuthViewModel = viewModel()
    val authState by authViewModel.state.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalAppStrings provides strings) {
        EthicalSecurityTheme(darkTheme = true) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = AbyssNavy
            ) {
                when (val auth = authState) {
                    AuthenticationState.Checking -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                    is AuthenticationState.Authenticated -> key(auth.user.uid) {
                        MainAppShell(
                            currentUserId = auth.user.uid,
                            preferences = preferences,
                            onSignOut = authViewModel::signOut
                        )
                    }
                    else -> AuthScreen(
                        currentLanguage = settings.language,
                        authState = auth,
                        onLanguageSelected = { lang ->
                            scope.launch { preferences.setLanguage(lang) }
                        },
                        onGoogleSignIn = authViewModel::signIn
                    )
                }
            }
        }
    }
}
