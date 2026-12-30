package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DialerUiState
import com.example.ui.components.PermissionStatusCard
import com.example.ui.theme.CallGreen
import com.example.ui.theme.CallGreenGlow
import com.example.ui.theme.IndigoBg
import com.example.ui.theme.IndigoBgDeep
import com.example.ui.theme.IndigoOutlineSubtle
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.IndigoSurfaceHigh
import com.example.ui.theme.OnCallGreen

@Composable
fun OnboardingScreen(
    uiState: DialerUiState,
    onRequestDialerRole: () -> Unit,
    onRequestPermission: (String) -> Unit,
    onOpenAppSettings: () -> Unit,
    onStepChange: (Int) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(IndigoBg, IndigoBgDeep)
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // Top bar: app title & step indicator pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CallGreen.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Call,
                            contentDescription = null,
                            tint = CallGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Text(
                    text = stringResource(R.string.onboarding_step_label, uiState.onboardingStep + 1, 3),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            StepProgressRow(currentStep = uiState.onboardingStep, totalSteps = 3)

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedContent(
                targetState = uiState.onboardingStep,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInHorizontally(tween(260)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(220)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(180)))
                },
                modifier = Modifier.weight(1f),
                label = "onboarding_step_transition"
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (step) {
                        0 -> RoleStepContent(
                            isDefaultDialer = uiState.isDefaultDialer,
                            onRequestDialerRole = onRequestDialerRole
                        )
                        1 -> PermissionsStepContent(
                            uiState = uiState,
                            onRequestPermission = onRequestPermission,
                            onOpenAppSettings = onOpenAppSettings
                        )
                        else -> PrivacyReadyStepContent(
                            uiState = uiState,
                            onRequestCallLog = { onRequestPermission(Manifest.permission.READ_CALL_LOG) },
                            onOpenAppSettings = onOpenAppSettings
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer navigation actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.onboardingStep > 0) {
                    TextButton(
                        onClick = { onStepChange(uiState.onboardingStep - 1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.onboarding_back),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    TextButton(
                        onClick = { onStepChange(1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_skip_role_button")
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_skip_for_now),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when (uiState.onboardingStep) {
                    0 -> {
                        if (uiState.isDefaultDialer) {
                            PrimaryGreenButton(
                                text = stringResource(R.string.onboarding_continue),
                                onClick = { onStepChange(1) },
                                testTag = "onboarding_next_button"
                            )
                        } else {
                            PrimaryGreenButton(
                                text = stringResource(R.string.onboarding_role_cta),
                                onClick = onRequestDialerRole,
                                testTag = "onboarding_set_default_button"
                            )
                        }
                    }

                    1 -> {
                        PrimaryGreenButton(
                            text = stringResource(R.string.onboarding_continue),
                            onClick = { onStepChange(2) },
                            testTag = "onboarding_next_button"
                        )
                    }

                    else -> {
                        PrimaryGreenButton(
                            text = stringResource(R.string.onboarding_start_dialing),
                            onClick = onFinish,
                            testTag = "onboarding_finish_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepProgressRow(currentStep: Int, totalSteps: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(totalSteps) { index ->
            val active = index <= currentStep
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (active) CallGreen else IndigoSurfaceHigh
                    )
            )
        }
    }
}

@Composable
private fun RoleStepContent(
    isDefaultDialer: Boolean,
    onRequestDialerRole: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Glowing hero emblem
        Box(
            modifier = Modifier
                .size(116.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(CallGreenGlow, Color.Transparent),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.65f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(84.dp),
                shape = CircleShape,
                color = IndigoSurface,
                border = BorderStroke(1.5.dp, if (isDefaultDialer) CallGreen else IndigoOutlineSubtle)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDefaultDialer) Icons.Outlined.CheckCircle else Icons.Outlined.PhoneInTalk,
                        contentDescription = null,
                        tint = CallGreen,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.onboarding_role_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.onboarding_role_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = IndigoSurface,
            border = BorderStroke(
                1.dp,
                if (isDefaultDialer) CallGreen.copy(alpha = 0.55f) else IndigoOutlineSubtle
            ),
            onClick = { if (!isDefaultDialer) onRequestDialerRole() }
        ) {
            Row(
                modifier = Modifier
                    .padding(18.dp)
                    .semantics {
                        contentDescription = if (isDefaultDialer) {
                            "Default phone role is active"
                        } else {
                            "Tap to set SK Dialer as default phone app"
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isDefaultDialer) CallGreen.copy(alpha = 0.16f) else IndigoSurfaceHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDefaultDialer) Icons.Outlined.VerifiedUser else Icons.Outlined.Security,
                        contentDescription = null,
                        tint = if (isDefaultDialer) CallGreen else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (isDefaultDialer) R.string.onboarding_role_active else R.string.role_badge_limited
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isDefaultDialer) CallGreen else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (isDefaultDialer) R.string.msg_role_granted else R.string.banner_limited_mode
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionsStepContent(
    uiState: DialerUiState,
    onRequestPermission: (String) -> Unit,
    onOpenAppSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.onboarding_permissions_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = stringResource(R.string.onboarding_permissions_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        PermissionStatusCard(
            icon = Icons.Outlined.Call,
            title = stringResource(R.string.perm_call_phone_title),
            reason = stringResource(R.string.perm_call_phone_reason),
            status = uiState.callPhoneState.status,
            onRequest = { onRequestPermission(Manifest.permission.CALL_PHONE) },
            onOpenSettings = onOpenAppSettings,
            testTag = "perm_call_phone"
        )

        PermissionStatusCard(
            icon = Icons.Outlined.SimCard,
            title = stringResource(R.string.perm_phone_state_title),
            reason = stringResource(R.string.perm_phone_state_reason),
            status = uiState.readPhoneState.status,
            onRequest = { onRequestPermission(Manifest.permission.READ_PHONE_STATE) },
            onOpenSettings = onOpenAppSettings,
            testTag = "perm_phone_state"
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionStatusCard(
                icon = Icons.Outlined.Notifications,
                title = stringResource(R.string.perm_notifications_title),
                reason = stringResource(R.string.perm_notifications_reason),
                status = uiState.postNotificationsState.status,
                onRequest = { onRequestPermission(Manifest.permission.POST_NOTIFICATIONS) },
                onOpenSettings = onOpenAppSettings,
                testTag = "perm_notifications"
            )
        }
    }
}

@Composable
private fun PrivacyReadyStepContent(
    uiState: DialerUiState,
    onRequestCallLog: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = stringResource(R.string.onboarding_privacy_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = stringResource(R.string.onboarding_privacy_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = IndigoSurface,
            border = BorderStroke(1.dp, IndigoOutlineSubtle)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrivacyBullet(stringResource(R.string.privacy_point_offline))
                PrivacyBullet(stringResource(R.string.privacy_point_minimal))
                PrivacyBullet(stringResource(R.string.privacy_point_emergency))
            }
        }

        // Call log permission is strictly gated behind holding ROLE_DIALER
        PermissionStatusCard(
            icon = Icons.Outlined.History,
            title = stringResource(R.string.perm_call_log_title),
            reason = stringResource(R.string.perm_call_log_reason),
            status = uiState.readCallLogState.status,
            onRequest = onRequestCallLog,
            onOpenSettings = onOpenAppSettings,
            testTag = "perm_call_log"
        )
    }
}

@Composable
private fun PrivacyBullet(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = CallGreen,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PrimaryGreenButton(
    text: String,
    onClick: () -> Unit,
    testTag: String
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CallGreen,
            contentColor = OnCallGreen
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        modifier = Modifier
            .heightIn(min = 50.dp)
            .testTag(testTag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
