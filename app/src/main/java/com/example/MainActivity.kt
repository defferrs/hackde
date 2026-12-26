package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.configureAppCheck
import com.example.data.model.AppPreferences
import com.example.data.model.UserSettings
import com.example.localization.LocalAppStrings
import com.example.localization.stringsFor
import com.example.ui.auth.AuthScreen
import com.example.ui.navigation.MainAppShell
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.EthicalSecurityTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        EthicalSecurityTheme(darkTheme = true) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = AbyssNavy
            ) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        currentLanguage = settings.language,
                        onLanguageSelected = { lang ->
                            scope.launch { preferences.setLanguage(lang) }
                        },
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                } else {
                    key(user.uid) {
                        MainAppShell(
                            currentUserId = user.uid,
                            preferences = preferences
                        )
                    }
                }
            }
        }
    }
}
