package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DialerUiState
import com.example.ui.theme.CallGreen
import com.example.ui.theme.IndigoBgDeep
import com.example.ui.theme.IndigoOutlineSubtle
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.OnCallGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupStatusSheet(
    uiState: DialerUiState,
    onDismiss: () -> Unit,
    onRequestDialerRole: () -> Unit,
    onRequestPermission: (String) -> Unit,
    onOpenAppSettings: () -> Unit,
    onReopenOnboarding: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = IndigoBgDeep,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Default phone role card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = IndigoSurface,
                border = BorderStroke(
                    1.dp,
                    if (uiState.isDefaultDialer) CallGreen.copy(alpha = 0.5f) else WarningAmber.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isDefaultDialer) Icons.Outlined.CheckCircle else Icons.Outlined.Security,
                        contentDescription = null,
                        tint = if (uiState.isDefaultDialer) CallGreen else WarningAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (uiState.isDefaultDialer) R.string.onboarding_role_active else R.string.role_badge_limited
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                if (uiState.isDefaultDialer) R.string.msg_role_granted else R.string.banner_limited_mode
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!uiState.isDefaultDialer) {
                        Button(
                            onClick = onRequestDialerRole,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CallGreen,
                                contentColor = OnCallGreen
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sheet_set_default_button")
                        ) {
                            Text(
                                text = stringResource(R.string.perm_status_allow),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            PermissionStatusCard(
                icon = Icons.Outlined.Call,
                title = stringResource(R.string.perm_call_phone_title),
                reason = stringResource(R.string.perm_call_phone_reason),
                status = uiState.callPhoneState.status,
                onRequest = { onRequestPermission(Manifest.permission.CALL_PHONE) },
                onOpenSettings = onOpenAppSettings,
                testTag = "sheet_perm_call_phone"
            )

            PermissionStatusCard(
                icon = Icons.Outlined.SimCard,
                title = stringResource(R.string.perm_phone_state_title),
                reason = stringResource(R.string.perm_phone_state_reason),
                status = uiState.readPhoneState.status,
                onRequest = { onRequestPermission(Manifest.permission.READ_PHONE_STATE) },
                onOpenSettings = onOpenAppSettings,
                testTag = "sheet_perm_phone_state"
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionStatusCard(
                    icon = Icons.Outlined.Notifications,
                    title = stringResource(R.string.perm_notifications_title),
                    reason = stringResource(R.string.perm_notifications_reason),
                    status = uiState.postNotificationsState.status,
                    onRequest = { onRequestPermission(Manifest.permission.POST_NOTIFICATIONS) },
                    onOpenSettings = onOpenAppSettings,
                    testTag = "sheet_perm_notifications"
                )
            }

            PermissionStatusCard(
                icon = Icons.Outlined.History,
                title = stringResource(R.string.perm_call_log_title),
                reason = stringResource(R.string.perm_call_log_reason),
                status = uiState.readCallLogState.status,
                onRequest = { onRequestPermission(Manifest.permission.READ_CALL_LOG) },
                onOpenSettings = onOpenAppSettings,
                testTag = "sheet_perm_call_log"
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenAppSettings,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, IndigoOutlineSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sheet_open_settings_button")
                ) {
                    Text(
                        text = stringResource(R.string.sheet_open_app_settings),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                TextButton(
                    onClick = onReopenOnboarding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sheet_reopen_onboarding_button")
                ) {
                    Text(
                        text = stringResource(R.string.sheet_reopen_onboarding),
                        style = MaterialTheme.typography.labelLarge,
                        color = CallGreen
                    )
                }
            }
        }
    }
}
