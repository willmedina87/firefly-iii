package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.authStateFlow
import com.example.data.cloud.signOutFromGoogle
import com.example.ui.FireflyApp
import com.example.ui.FireflyViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.FireflyBrasilTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        val app = application as FireflyApplication

        setContent {
            FireflyBrasilTheme {
                val authFlow = remember { Firebase.auth.authStateFlow() }
                val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
                val credentialManager = remember { CredentialManager.create(this) }
                val authScope = rememberCoroutineScope()

                val user = currentUser
                if (user == null) {
                    AuthScreen(onAuthSuccess = {})
                } else {
                    key(user.uid) {
                        val vm: FireflyViewModel = viewModel(
                            key = user.uid,
                            factory = FireflyViewModel.Factory(app.repository, user.uid)
                        )
                        FireflyApp(
                            viewModel = vm,
                            onSignOut = {
                                signOutFromGoogle(
                                    credentialManager = credentialManager,
                                    scope = authScope,
                                    onBeforeSignOut = { vm.prepareSignOut() }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
