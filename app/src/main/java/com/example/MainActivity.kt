package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LegalFrameworkContent
import com.example.data.preferences.LegalConsentState
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferencesStore
import com.example.security.BiometricHelper
import com.example.security.configureAppCheck
import com.example.ui.LexIaMainShell
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.LegalFrameworkDialog
import com.example.ui.components.findFragmentActivity
import com.example.ui.theme.LexIaTheme
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // PASO 1 (OBLIGATORIO): Configurar App Check con launch intent antes de UI o ViewModels
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannel(this)

        enableEdgeToEdge()
        setContent {
            val prefsStore = remember { UserPreferencesStore(applicationContext) }
            val themePref by prefsStore.themePreference.collectAsStateWithLifecycle(
                initialValue = ThemePreference.SYSTEM
            )
            val isDarkMode = when (themePref) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }
            val scope = rememberCoroutineScope()

            LexIaTheme(darkTheme = isDarkMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppContent(
                        isDarkMode = isDarkMode,
                        prefsStore = prefsStore,
                        onToggleTheme = { pref ->
                            scope.launch { prefsStore.setThemePreference(pref) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppContent(
    isDarkMode: Boolean,
    prefsStore: UserPreferencesStore,
    onToggleTheme: (ThemePreference) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val consentState by prefsStore.legalConsentState.collectAsStateWithLifecycle(
        initialValue = LegalConsentState.Loading
    )
    val consentLoaded = consentState is LegalConsentState.Loaded
    val loadedConsent = consentState as? LegalConsentState.Loaded
    val hasLatestLegalConsent = loadedConsent != null &&
        loadedConsent.accepted &&
        loadedConsent.version == LegalFrameworkContent.VERSION_CODE

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            consentStateLoaded = consentLoaded,
            legalConsentSaved = hasLatestLegalConsent,
            onSaveLegalConsent = { accepted ->
                scope.launch {
                    prefsStore.setLegalConsent(
                        accepted = accepted,
                        version = LegalFrameworkContent.VERSION_CODE
                    )
                }
            },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            BiometricGate(prefsStore = prefsStore) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LexIaMainShell(
                        currentUserId = user.uid,
                        isDarkMode = isDarkMode,
                        prefsStore = prefsStore,
                        onToggleTheme = onToggleTheme
                    )

                    // Si un usuario con sesión previa ingresa tras actualizar el Marco Legal, solicita confirmación
                    if (consentLoaded && !hasLatestLegalConsent) {
                        LegalFrameworkDialog(
                            initialTabIndex = 1,
                            showAcceptButton = true,
                            canDismiss = false,
                            onAccept = {
                                scope.launch {
                                    prefsStore.setLegalConsent(
                                        accepted = true,
                                        version = LegalFrameworkContent.VERSION_CODE
                                    )
                                }
                            },
                            onDeclineSignOut = { signOut(credentialManager, scope) },
                            onDismiss = {}
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BiometricGate(
    prefsStore: UserPreferencesStore,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val biometricEnabled by prefsStore.biometricLockLocal.collectAsStateWithLifecycle(initialValue = false)
    var unlocked by remember { mutableStateOf(false) }
    var bioError by remember { mutableStateOf<String?>(null) }

    val activity = remember(context) { context.findFragmentActivity() }
    val canAuth = remember(activity) {
        activity != null && BiometricHelper.isBiometricOrDeviceCredentialAvailable(activity)
    }

    LaunchedEffect(biometricEnabled) {
        if (!biometricEnabled || !canAuth) {
            unlocked = true
        } else if (!unlocked && activity != null) {
            BiometricHelper.authenticate(
                activity = activity,
                onSuccess = { unlocked = true },
                onError = { msg -> bioError = msg }
            )
        }
    }

    if (!biometricEnabled || unlocked || !canAuth) {
        content()
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = "Acceso protegido",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = bioError ?: "Desbloquea con tu huella o PIN del dispositivo para proteger tus expedientes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        bioError = null
                        activity?.let {
                            BiometricHelper.authenticate(
                                activity = it,
                                onSuccess = { unlocked = true },
                                onError = { msg -> bioError = msg }
                            )
                        }
                    }
                ) {
                    Text("Desbloquear ahora")
                }
            }
        }
    }
}
