package com.example

import android.Manifest
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.DialerMessageEvent
import com.example.ui.DialerScreen
import com.example.ui.DialerViewModel
import com.example.ui.components.SetupStatusSheet
import com.example.ui.screens.KeypadScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.IndigoBg
import com.example.ui.theme.IndigoSurfaceHigh
import com.example.ui.theme.SkDialerTheme
import com.example.ui.theme.TextPrimaryDark

class MainActivity : ComponentActivity() {

    private val viewModel: DialerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        viewModel.handleIncomingDialIntent(intent)

        setContent {
            SkDialerTheme(darkTheme = true) {
                SkDialerRoot(
                    viewModel = viewModel,
                    shouldShowRationale = { permission ->
                        ActivityCompat.shouldShowRequestPermissionRationale(this, permission)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingDialIntent(intent)
    }
}

@Composable
private fun SkDialerRoot(
    viewModel: DialerViewModel,
    shouldShowRationale: (String) -> Boolean
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingPermission by remember { mutableStateOf<String?>(null) }

    // Re-check default dialer role & permissions on every resume (handles revoked role immediately).
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshEnvironment(shouldShowRationale)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onRoleRequestFinished(shouldShowRationale)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val perm = pendingPermission
        pendingPermission = null
        if (perm != null) {
            viewModel.onPermissionResult(perm, shouldShowRationale)
        } else {
            viewModel.refreshEnvironment(shouldShowRationale)
        }
    }

    val requestDialerRole: () -> Unit = {
        val intent = viewModel.telecomRepository.createRequestDialerRoleIntent()
        if (intent != null) {
            try {
                roleLauncher.launch(intent)
            } catch (_: Throwable) {
                viewModel.emitMessage(DialerMessageEvent.TextRes(R.string.msg_role_unavailable))
            }
        } else {
            viewModel.emitMessage(DialerMessageEvent.TextRes(R.string.msg_role_unavailable))
        }
    }

    val requestPermissionSafe: (String) -> Unit = { permission ->
        // Hard guard: never request call log permission unless SK Dialer actively holds ROLE_DIALER.
        if (permission == Manifest.permission.READ_CALL_LOG && !viewModel.telecomRepository.isDefaultDialer()) {
            viewModel.emitMessage(DialerMessageEvent.TextRes(R.string.perm_call_log_locked))
        } else {
            pendingPermission = permission
            try {
                permissionLauncher.launch(permission)
            } catch (_: Throwable) {
                pendingPermission = null
                viewModel.emitMessage(DialerMessageEvent.TextRes(R.string.msg_open_settings_hint))
            }
        }
    }

    val openAppSettings: () -> Unit = {
        try {
            context.startActivity(viewModel.telecomRepository.createAppSettingsIntent())
        } catch (_: Throwable) {
            viewModel.emitMessage(DialerMessageEvent.TextRes(R.string.msg_open_settings_hint))
        }
    }

    val readClipboardAndPaste: () -> Unit = {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val clipText = try {
            clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
        } catch (_: Throwable) {
            null
        }
        viewModel.onPaste(clipText)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { event ->
            val text = when (event) {
                is DialerMessageEvent.TextRes -> context.getString(event.resId)
                is DialerMessageEvent.Raw -> event.text
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = text,
                duration = SnackbarDuration.Short
            )
        }
    }

    if (uiState.currentScreen == DialerScreen.Onboarding && uiState.onboardingStep > 0) {
        BackHandler {
            viewModel.setOnboardingStep(uiState.onboardingStep - 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IndigoBg)
    ) {
        if (!uiState.isLoading) {
            AnimatedContent(
                targetState = uiState.currentScreen,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "root_screen_transition"
            ) { screen ->
                when (screen) {
                    DialerScreen.Onboarding -> OnboardingScreen(
                        uiState = uiState,
                        onRequestDialerRole = requestDialerRole,
                        onRequestPermission = requestPermissionSafe,
                        onOpenAppSettings = openAppSettings,
                        onStepChange = viewModel::setOnboardingStep,
                        onFinish = viewModel::completeOnboarding
                    )

                    DialerScreen.Keypad -> KeypadScreen(
                        uiState = uiState,
                        onKeyPress = viewModel::onKeyPressed,
                        onKeyLongPress = viewModel::onKeyLongPressed,
                        onBackspace = viewModel::onBackspace,
                        onClearAll = viewModel::onClearInput,
                        onPaste = readClipboardAndPaste,
                        onCall = viewModel::onCallPressed,
                        onToggleDtmf = viewModel::toggleDtmfTones,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onOpenSetupSheet = { viewModel.setShowSetupSheet(true) }
                    )
                }
            }
        }

        if (uiState.showSetupSheet) {
            SetupStatusSheet(
                uiState = uiState,
                onDismiss = { viewModel.setShowSetupSheet(false) },
                onRequestDialerRole = requestDialerRole,
                onRequestPermission = requestPermissionSafe,
                onOpenAppSettings = openAppSettings,
                onReopenOnboarding = viewModel::reopenOnboarding
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(16.dp),
                containerColor = IndigoSurfaceHigh,
                contentColor = TextPrimaryDark
            )
        }
    }
}
