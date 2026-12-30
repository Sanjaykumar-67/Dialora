package com.example.ui

import android.Manifest
import android.os.Build

enum class DialerScreen {
    Onboarding,
    Keypad
}

enum class PermissionGrantStatus {
    Granted,
    NotRequested,
    Denied,
    PermanentlyDenied,
    LockedRequiresRole
}

data class PermissionItemState(
    val permission: String,
    val status: PermissionGrantStatus
)

data class DialerUiState(
    val isLoading: Boolean = true,
    val currentScreen: DialerScreen = DialerScreen.Onboarding,
    val onboardingStep: Int = 0,
    val isDefaultDialer: Boolean = false,
    val isRoleAvailable: Boolean = true,
    val airplaneModeOn: Boolean = false,
    val hasSimCard: Boolean = true,
    val countryIso: String = "IN",
    val rawInput: String = "",
    val formattedNumber: String = "",
    val isEmergencyNumber: Boolean = false,
    val dtmfTonesEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val lastDialedNumber: String = "",
    val showSetupSheet: Boolean = false,
    val callPhoneState: PermissionItemState = PermissionItemState(
        Manifest.permission.CALL_PHONE,
        PermissionGrantStatus.NotRequested
    ),
    val readPhoneState: PermissionItemState = PermissionItemState(
        Manifest.permission.READ_PHONE_STATE,
        PermissionGrantStatus.NotRequested
    ),
    val postNotificationsState: PermissionItemState = PermissionItemState(
        Manifest.permission.POST_NOTIFICATIONS,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionGrantStatus.NotRequested
        } else {
            PermissionGrantStatus.Granted
        }
    ),
    val readCallLogState: PermissionItemState = PermissionItemState(
        Manifest.permission.READ_CALL_LOG,
        PermissionGrantStatus.LockedRequiresRole
    )
)

sealed interface DialerMessageEvent {
    data class TextRes(val resId: Int) : DialerMessageEvent
    data class Raw(val text: String) : DialerMessageEvent
}
