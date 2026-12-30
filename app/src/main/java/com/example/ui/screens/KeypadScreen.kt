package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.MobileOff
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SimCardAlert
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.DialerUiState
import com.example.ui.theme.CallGreen
import com.example.ui.theme.CallGreenDark
import com.example.ui.theme.CallGreenGlow
import com.example.ui.theme.DeclineRed
import com.example.ui.theme.DeclineRedSoft
import com.example.ui.theme.IndigoBg
import com.example.ui.theme.IndigoBgDeep
import com.example.ui.theme.IndigoOutlineSubtle
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.IndigoSurfaceHigh
import com.example.ui.theme.TextMutedDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

private data class DialKeySpec(
    val digit: String,
    val subText: String = "",
    val talkBackDesc: String
)

private val KEYPAD_ROWS = listOf(
    listOf(
        DialKeySpec("1", "VM", "1, long press for voicemail"),
        DialKeySpec("2", "ABC", "2 A B C"),
        DialKeySpec("3", "DEF", "3 D E F")
    ),
    listOf(
        DialKeySpec("4", "GHI", "4 G H I"),
        DialKeySpec("5", "JKL", "5 J K L"),
        DialKeySpec("6", "MNO", "6 M N O")
    ),
    listOf(
        DialKeySpec("7", "PQRS", "7 P Q R S"),
        DialKeySpec("8", "TUV", "8 T U V"),
        DialKeySpec("9", "WXYZ", "9 W X Y Z")
    ),
    listOf(
        DialKeySpec("*", ",", "Star, long press for pause"),
        DialKeySpec("0", "+", "0, long press for plus"),
        DialKeySpec("#", ";", "Hash, long press for wait")
    )
)

@Composable
fun KeypadScreen(
    uiState: DialerUiState,
    onKeyPress: (String) -> Unit,
    onKeyLongPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onPaste: () -> Unit,
    onCall: () -> Unit,
    onToggleDtmf: () -> Unit,
    onToggleHaptics: () -> Unit,
    onOpenSetupSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = Brush.verticalGradient(colors = listOf(IndigoBg, IndigoBgDeep))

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
                .widthIn(max = 460.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Role status pill + working quick toggles
            TopStatusRow(
                isDefaultDialer = uiState.isDefaultDialer,
                dtmfEnabled = uiState.dtmfTonesEnabled,
                hapticsEnabled = uiState.hapticsEnabled,
                onOpenSetupSheet = onOpenSetupSheet,
                onToggleDtmf = onToggleDtmf,
                onToggleHaptics = onToggleHaptics
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Contextual real-time status banners (emergency, airplane mode, no SIM, limited mode)
            StatusBannerSection(uiState = uiState, onOpenSetupSheet = onOpenSetupSheet)

            // Flexible upper space to push display + keypad gracefully toward thumb reach
            Spacer(modifier = Modifier.weight(1f))

            // Dialed number display row
            NumberDisplayBar(
                formattedNumber = uiState.formattedNumber,
                isEmergency = uiState.isEmergencyNumber,
                onPaste = onPaste,
                onBackspace = onBackspace,
                onClearAll = onClearAll
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Subtle divider line
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(1.dp)
                    .background(IndigoOutlineSubtle.copy(alpha = 0.25f))
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 3x4 Circular tactile keypad grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                KEYPAD_ROWS.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            DialKeyButton(
                                spec = key,
                                onPress = { onKeyPress(key.digit) },
                                onLongPress = { onKeyLongPress(key.digit) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.keypad_long_press_hint),
                style = MaterialTheme.typography.labelMedium,
                color = TextMutedDark,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Glowing emerald Call button
            GlowingCallButton(
                isEmergency = uiState.isEmergencyNumber,
                onClick = onCall
            )

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun TopStatusRow(
    isDefaultDialer: Boolean,
    dtmfEnabled: Boolean,
    hapticsEnabled: Boolean,
    onOpenSetupSheet: () -> Unit,
    onToggleDtmf: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    val badgeCd = stringResource(R.string.role_badge_cd)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onOpenSetupSheet,
            shape = RoundedCornerShape(24.dp),
            color = IndigoSurface,
            border = BorderStroke(
                1.dp,
                if (isDefaultDialer) CallGreen.copy(alpha = 0.45f) else WarningAmber.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .semantics { contentDescription = badgeCd }
                .testTag("role_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isDefaultDialer) CallGreen else WarningAmber)
                )
                Text(
                    text = stringResource(
                        if (isDefaultDialer) R.string.role_badge_default else R.string.role_badge_limited
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleDtmf,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if (dtmfEnabled) CallGreen else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("toggle_dtmf_button")
            ) {
                Icon(
                    imageVector = if (dtmfEnabled) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                    contentDescription = stringResource(R.string.toggle_dtmf_cd),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onToggleHaptics,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if (hapticsEnabled) CallGreen else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("toggle_haptics_button")
            ) {
                Icon(
                    imageVector = if (hapticsEnabled) Icons.Outlined.Vibration else Icons.Outlined.MobileOff,
                    contentDescription = stringResource(R.string.toggle_haptics_cd),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onOpenSetupSheet,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.testTag("open_setup_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = stringResource(R.string.action_setup_cd),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusBannerSection(
    uiState: DialerUiState,
    onOpenSetupSheet: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = uiState.isEmergencyNumber,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            StatusBanner(
                icon = Icons.Outlined.WarningAmber,
                text = stringResource(R.string.banner_emergency_detected),
                bgColor = DeclineRedSoft,
                accentColor = DeclineRed,
                onClick = null
            )
        }

        AnimatedVisibility(
            visible = uiState.airplaneModeOn && !uiState.isEmergencyNumber,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            StatusBanner(
                icon = Icons.Outlined.AirplanemodeActive,
                text = stringResource(R.string.banner_airplane_mode),
                bgColor = WarningAmberSoft,
                accentColor = WarningAmber,
                onClick = null
            )
        }

        AnimatedVisibility(
            visible = !uiState.airplaneModeOn && !uiState.hasSimCard && !uiState.isEmergencyNumber,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            StatusBanner(
                icon = Icons.Outlined.SimCardAlert,
                text = stringResource(R.string.banner_no_sim),
                bgColor = WarningAmberSoft,
                accentColor = WarningAmber,
                onClick = null
            )
        }

        AnimatedVisibility(
            visible = !uiState.isDefaultDialer && !uiState.airplaneModeOn && !uiState.isEmergencyNumber,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            StatusBanner(
                icon = Icons.Outlined.Security,
                text = stringResource(R.string.banner_limited_mode),
                bgColor = IndigoSurface,
                accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onOpenSetupSheet
            )
        }
    }
}

@Composable
private fun StatusBanner(
    icon: ImageVector,
    text: String,
    bgColor: Color,
    accentColor: Color,
    onClick: (() -> Unit)?
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
        ) { content() }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
        ) { content() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumberDisplayBar(
    formattedNumber: String,
    isEmergency: Boolean,
    onPaste: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(formattedNumber) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPaste,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.testTag("paste_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentPaste,
                contentDescription = stringResource(R.string.action_paste_cd),
                modifier = Modifier.size(22.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val fontSize = when {
                formattedNumber.length > 16 -> 26.sp
                formattedNumber.length > 12 -> 31.sp
                else -> 36.sp
            }
            Text(
                text = formattedNumber.ifEmpty { stringResource(R.string.keypad_hint_enter_number) },
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.15f,
                    fontFeatureSettings = "tnum"
                ),
                color = when {
                    formattedNumber.isEmpty() -> TextMutedDark
                    isEmergency -> DeclineRed
                    else -> MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("number_display_text")
            )
        }

        val backspaceCd = stringResource(R.string.action_backspace_cd)
        val backspaceInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .combinedClickable(
                    interactionSource = backspaceInteraction,
                    indication = ripple(bounded = true, radius = 24.dp),
                    enabled = formattedNumber.isNotEmpty(),
                    onClick = onBackspace,
                    onLongClick = onClearAll
                )
                .semantics {
                    contentDescription = backspaceCd
                    role = Role.Button
                }
                .testTag("backspace_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = null,
                tint = if (formattedNumber.isNotEmpty()) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    TextMutedDark.copy(alpha = 0.45f)
                },
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialKeyButton(
    spec: DialKeySpec,
    onPress: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "key_scale_${spec.digit}"
    )

    Box(
        modifier = Modifier
            .size(76.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (pressed) IndigoSurfaceHigh else IndigoSurface)
            .border(
                width = 1.dp,
                color = if (pressed) CallGreen.copy(alpha = 0.4f) else IndigoOutlineSubtle.copy(alpha = 0.45f),
                shape = CircleShape
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = CallGreen.copy(alpha = 0.25f)),
                onClick = onPress,
                onLongClick = onLongPress
            )
            .semantics {
                contentDescription = spec.talkBackDesc
                role = Role.Button
            }
            .testTag("keypad_key_${spec.digit}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = spec.digit,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = if (spec.digit == "*") 36.sp else 30.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (spec.subText.isNotEmpty()) {
                Text(
                    text = spec.subText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GlowingCallButton(
    isEmergency: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "call_btn_scale"
    )
    val mainColor = if (isEmergency) DeclineRed else CallGreen
    val glowColor = if (isEmergency) DeclineRedSoft else CallGreenGlow
    val callCd = stringResource(R.string.action_call_cd)

    Box(
        modifier = Modifier
            .size(104.dp)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = if (pressed) 0.72f else 0.48f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension * 0.56f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = CircleShape,
            color = if (pressed && !isEmergency) CallGreenDark else mainColor,
            shadowElevation = 10.dp,
            modifier = Modifier
                .size(74.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .semantics {
                    contentDescription = callCd
                    role = Role.Button
                }
                .testTag("call_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}
