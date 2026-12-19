package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.data.local.AppDatabase
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthState
import com.example.data.repository.DocumentStorageManager
import com.example.data.repository.GuestLifecycleManager
import com.example.data.repository.UserSessionManager
import com.example.pipeline.*
import com.example.sample.SampleScenario
import com.example.ui.screens.*
import com.example.ui.theme.TrustVerifyTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.VerificationViewModel
import kotlinx.coroutines.launch

enum class Screen {
    AUTH,
    HOME,
    UPLOAD,
    QUALITY_FEEDBACK,
    SELFIE,
    PROCESSING,
    RESULT,
    HISTORY,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    private lateinit var database: AppDatabase
    private lateinit var sessionManager: UserSessionManager
    private lateinit var storageManager: DocumentStorageManager
    private lateinit var authRepository: AuthRepository
    private lateinit var guestLifecycleManager: GuestLifecycleManager
    private lateinit var coordinator: VerificationCoordinator

    private lateinit var authViewModel: AuthViewModel
    private lateinit var verificationViewModel: VerificationViewModel
    private lateinit var historyViewModel: HistoryViewModel
    private lateinit var settingsViewModel: SettingsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        database = AppDatabase.getDatabase(this)
        sessionManager = UserSessionManager(this)
        storageManager = DocumentStorageManager(this)
        authRepository = AuthRepository(database, sessionManager)
        guestLifecycleManager = GuestLifecycleManager(database, storageManager)
        coordinator = VerificationCoordinator(this, database, storageManager)

        authViewModel = AuthViewModel(authRepository)
        verificationViewModel = VerificationViewModel(coordinator)
        historyViewModel = HistoryViewModel(database, storageManager)
        settingsViewModel = SettingsViewModel(database, authRepository, guestLifecycleManager)

        // Lifecycle guest cleanup and restore persistent session
        lifecycleScope.launch {
            guestLifecycleManager.purgeExpiredGuestSessions()
            authRepository.checkInitialSession()
        }

        setContent {
            TrustVerifyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val authUiState by authViewModel.uiState.collectAsState()
                    val verificationUiState by verificationViewModel.uiState.collectAsState()

                    var currentScreen by remember { mutableStateOf(Screen.AUTH) }
                    var selectedSampleScenario by remember { mutableStateOf<SampleScenario?>(null) }

                    // Persistent session recovery: immediately navigate to Home if session is restored
                    LaunchedEffect(authUiState.authState) {
                        if (authUiState.authState !is AuthState.Unauthenticated && currentScreen == Screen.AUTH) {
                            currentScreen = Screen.HOME
                        }
                    }

                    when (currentScreen) {
                        Screen.AUTH -> {
                            AuthScreen(
                                authViewModel = authViewModel,
                                onAuthSuccess = { currentScreen = Screen.HOME }
                            )
                        }

                        Screen.HOME -> {
                            HomeScreen(
                                authState = authUiState.authState,
                                guestLifecycleManager = guestLifecycleManager,
                                onStartVerification = {
                                    selectedSampleScenario = null
                                    currentScreen = Screen.UPLOAD
                                },
                                onSelectSampleScenario = { scenario ->
                                    selectedSampleScenario = scenario
                                    currentScreen = Screen.UPLOAD
                                },
                                onViewHistory = { currentScreen = Screen.HISTORY },
                                onOpenSettings = { currentScreen = Screen.SETTINGS }
                            )
                        }

                        Screen.UPLOAD -> {
                            BackHandler { currentScreen = Screen.HOME }
                            UploadScreen(
                                storageManager = storageManager,
                                initialSampleScenario = selectedSampleScenario,
                                onBack = { currentScreen = Screen.HOME },
                                onProceedToQuality = { bmp, file, type, name, dobYear, isSample, isAltered, textList ->
                                    verificationViewModel.setDocument(
                                        bitmap = bmp,
                                        file = file,
                                        docType = type,
                                        fullName = name,
                                        dobYear = dobYear,
                                        isSample = isSample,
                                        isAltered = isAltered,
                                        textList = textList
                                    )
                                    currentScreen = Screen.QUALITY_FEEDBACK
                                }
                            )
                        }

                        Screen.QUALITY_FEEDBACK -> {
                            BackHandler { currentScreen = Screen.UPLOAD }
                            val bmp = verificationUiState.selectedBitmap
                            if (bmp != null) {
                                QualityFeedbackScreen(
                                    bitmap = bmp,
                                    onBack = { currentScreen = Screen.UPLOAD },
                                    onRecapture = { currentScreen = Screen.UPLOAD },
                                    onContinuePipeline = {
                                        currentScreen = Screen.SELFIE
                                    }
                                )
                            } else {
                                currentScreen = Screen.UPLOAD
                            }
                        }

                        Screen.SELFIE -> {
                            BackHandler { currentScreen = Screen.QUALITY_FEEDBACK }
                            val bmp = verificationUiState.selectedBitmap
                            if (bmp != null) {
                                SelfieScreen(
                                    documentBitmap = bmp,
                                    onBack = { currentScreen = Screen.QUALITY_FEEDBACK },
                                    onProceedWithSelfie = { selfie ->
                                        verificationViewModel.setSelfie(selfie)
                                        currentScreen = Screen.PROCESSING

                                        val userId = (authUiState.authState as? AuthState.AuthenticatedUser)?.user?.id
                                        val guestId = (authUiState.authState as? AuthState.GuestUser)?.guestSession?.id

                                        verificationViewModel.runVerification(
                                            userId = userId,
                                            guestId = guestId,
                                            onSuccess = {
                                                currentScreen = Screen.RESULT
                                            },
                                            onError = {
                                                currentScreen = Screen.HOME
                                            }
                                        )
                                    }
                                )
                            } else {
                                currentScreen = Screen.HOME
                            }
                        }

                        Screen.PROCESSING -> {
                            ProcessingScreen(progress = verificationUiState.pipelineProgress)
                        }

                        Screen.RESULT -> {
                            BackHandler { currentScreen = Screen.HOME }
                            val res = verificationUiState.verificationResult
                            if (res != null) {
                                ResultScreen(
                                    result = res,
                                    onDone = {
                                        verificationViewModel.reset()
                                        currentScreen = Screen.HOME
                                    }
                                )
                            } else {
                                currentScreen = Screen.HOME
                            }
                        }

                        Screen.HISTORY -> {
                            BackHandler { currentScreen = Screen.HOME }
                            HistoryScreen(
                                historyViewModel = historyViewModel,
                                authState = authUiState.authState,
                                onBack = { currentScreen = Screen.HOME }
                            )
                        }

                        Screen.SETTINGS -> {
                            BackHandler { currentScreen = Screen.HOME }
                            SettingsScreen(
                                settingsViewModel = settingsViewModel,
                                authViewModel = authViewModel,
                                authState = authUiState.authState,
                                onBack = { currentScreen = Screen.HOME },
                                onLoggedOut = { currentScreen = Screen.AUTH }
                            )
                        }
                    }
                }
            }
        }
    }
}
