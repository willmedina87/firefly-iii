package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.authStateFlow
import com.example.data.cloud.signOutFromGoogle
import com.example.notifications.BillReminderWorker
import com.example.ui.FireflyApp
import com.example.ui.FireflyViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.FireflyBrasilTheme
import com.example.ui.theme.shouldUseDarkTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : FragmentActivity() {

    private var pendingShortcutAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingShortcutAction = intent?.getStringExtra(BillReminderWorker.EXTRA_SHORTCUT_ACTION)

        val app = application as FireflyApplication
        val appPreferences = app.appPreferences

        setContent {
            val appSettings by appPreferences.settings.collectAsStateWithLifecycle()
            val darkTheme = shouldUseDarkTheme(appSettings.themeMode)

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            LaunchedEffect(appSettings.billRemindersEnabled) {
                BillReminderWorker.syncSchedule(this@MainActivity, appSettings.billRemindersEnabled)
            }

            FireflyBrasilTheme(
                themeMode = appSettings.themeMode,
                hideAmounts = appSettings.hideAmounts
            ) {
                var isUnlocked by remember { mutableStateOf(!appSettings.biometricLockEnabled) }
                var biometricError by remember { mutableStateOf<String?>(null) }

                fun triggerBiometricUnlock() {
                    val bm = BiometricManager.from(this@MainActivity)
                    val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    if (bm.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
                        isUnlocked = true
                        return
                    }
                    val prompt = BiometricPrompt(
                        this@MainActivity,
                        ContextCompat.getMainExecutor(this@MainActivity),
                        object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                biometricError = null
                                isUnlocked = true
                            }

                            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                biometricError = errString.toString()
                            }
                        }
                    )
                    val promptInfo = BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Desbloquear Julius")
                        .setSubtitle("Confirme sua identidade para acessar suas finanças")
                        .setAllowedAuthenticators(authenticators)
                        .build()
                    prompt.authenticate(promptInfo)
                }

                LaunchedEffect(appSettings.biometricLockEnabled) {
                    if (appSettings.biometricLockEnabled && !isUnlocked) {
                        triggerBiometricUnlock()
                    } else if (!appSettings.biometricLockEnabled) {
                        isUnlocked = true
                    }
                }

                if (appSettings.biometricLockEnabled && !isUnlocked) {
                    BiometricLockScreen(
                        errorMessage = biometricError,
                        onRetry = { triggerBiometricUnlock() }
                    )
                } else {
                    val authFlow = remember { Firebase.auth.authStateFlow() }
                    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
                    val credentialManager = remember { CredentialManager.create(this@MainActivity) }
                    val authScope = rememberCoroutineScope()

                    val user = currentUser
                    if (user == null && !appSettings.offlineOnlyMode) {
                        AuthScreen(
                            onAuthSuccess = { appPreferences.setOfflineOnlyMode(false) },
                            onContinueOffline = { appPreferences.setOfflineOnlyMode(true) }
                        )
                    } else {
                        val activeUserId = user?.uid ?: FireflyViewModel.OFFLINE_USER_ID
                        val isOffline = user == null
                        key(activeUserId) {
                            val vm: FireflyViewModel = viewModel(
                                key = activeUserId,
                                factory = FireflyViewModel.Factory(app.repository, activeUserId)
                            )
                            FireflyApp(
                                viewModel = vm,
                                appSettings = appSettings,
                                isOfflineMode = isOffline,
                                initialShortcutAction = pendingShortcutAction,
                                onConsumeShortcutAction = { pendingShortcutAction = null },
                                onSelectThemeMode = { appPreferences.setThemeMode(it) },
                                onToggleHideAmounts = { appPreferences.setHideAmounts(it) },
                                onToggleBiometricLock = { enabled ->
                                    appPreferences.setBiometricLockEnabled(enabled)
                                    if (!enabled) isUnlocked = true
                                },
                                onToggleBillReminders = { enabled ->
                                    appPreferences.setBillRemindersEnabled(enabled)
                                },
                                onSaveReportCardsOrder = { order ->
                                    appPreferences.setReportCardsOrder(order)
                                },
                                onResetReportCardsOrder = {
                                    appPreferences.resetReportCardsOrder()
                                },
                                onCompleteOnboardingTour = {
                                    appPreferences.setOnboardingTourCompleted(true)
                                },
                                onResetOnboardingTour = {
                                    appPreferences.setOnboardingTourCompleted(false)
                                },
                                onSelectAiMode = { mode ->
                                    appPreferences.setAiAnalysisMode(mode)
                                },
                                onSelectAiPrivacyLevel = { level ->
                                    appPreferences.setAiPrivacyLevel(level)
                                },
                                onSaveAiApiConfig = { provider, apiKey, model, baseUrl ->
                                    appPreferences.saveAiApiConfig(provider, apiKey, model, baseUrl)
                                },
                                onClearAiApiKey = {
                                    appPreferences.clearAiApiKey()
                                },
                                onReadAiApiKey = {
                                    appPreferences.getAiApiKey()
                                },
                                onConnectGoogleAccount = {
                                    appPreferences.setOfflineOnlyMode(false)
                                },
                                onSignOut = {
                                    appPreferences.setOfflineOnlyMode(false)
                                    if (!isOffline) {
                                        signOutFromGoogle(
                                            credentialManager = credentialManager,
                                            scope = authScope,
                                            onBeforeSignOut = { vm.prepareSignOut() }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(BillReminderWorker.EXTRA_SHORTCUT_ACTION)?.let {
            pendingShortcutAction = it
        }
    }
}

@Composable
private fun BiometricLockScreen(
    errorMessage: String?,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Text(
                    text = "Julius Protegido",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = errorMessage ?: "Use sua biometria ou senha do aparelho para continuar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onRetry) {
                    Text("Desbloquear")
                }
            }
        }
    }
}
