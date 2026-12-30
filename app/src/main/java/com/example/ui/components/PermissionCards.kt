package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.PermissionGrantStatus
import com.example.ui.theme.CallGreen
import com.example.ui.theme.IndigoOutlineSubtle
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.IndigoSurfaceHigh
import com.example.ui.theme.WarningAmber

@Composable
fun PermissionStatusCard(
    icon: ImageVector,
    title: String,
    reason: String,
    status: PermissionGrantStatus,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isGranted = status == PermissionGrantStatus.Granted
    val isLocked = status == PermissionGrantStatus.LockedRequiresRole
    val borderColor = when {
        isGranted -> CallGreen.copy(alpha = 0.45f)
        status == PermissionGrantStatus.PermanentlyDenied -> WarningAmber.copy(alpha = 0.45f)
        else -> IndigoOutlineSubtle
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = IndigoSurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isGranted -> CallGreen.copy(alpha = 0.16f)
                                isLocked -> IndigoSurfaceHigh
                                else -> IndigoSurfaceHigh
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLocked) Icons.Outlined.Lock else icon,
                        contentDescription = null,
                        tint = when {
                            isGranted -> CallGreen
                            isLocked -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (status) {
                    PermissionGrantStatus.Granted -> {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = stringResource(R.string.perm_status_granted),
                            tint = CallGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.perm_status_granted),
                            style = MaterialTheme.typography.labelLarge,
                            color = CallGreen
                        )
                    }

                    PermissionGrantStatus.LockedRequiresRole -> {
                        Text(
                            text = stringResource(R.string.perm_call_log_locked),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    PermissionGrantStatus.PermanentlyDenied -> {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("${testTag}_settings_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.perm_status_settings),
                                style = MaterialTheme.typography.labelLarge,
                                color = WarningAmber
                            )
                        }
                    }

                    PermissionGrantStatus.NotRequested,
                    PermissionGrantStatus.Denied -> {
                        Button(
                            onClick = onRequest,
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IndigoSurfaceHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("${testTag}_allow_btn")
                        ) {
                            Text(
                                text = stringResource(
                                    if (status == PermissionGrantStatus.Denied) {
                                        R.string.perm_status_allow
                                    } else {
                                        R.string.perm_status_allow
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
