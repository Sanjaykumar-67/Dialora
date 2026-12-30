package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.DialerSettings
import com.example.data.SettingsRepository
import com.example.telecom.CallDispatchResult
import com.example.telecom.DialerFeedback
import com.example.telecom.PhoneNumberFormatter
import com.example.telecom.TelecomRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DialerViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    val telecomRepository = TelecomRepository(application)
    private val feedback = DialerFeedback(application)

    private val _uiState = MutableStateFlow(DialerUiState())
    val uiState: StateFlow<DialerUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<DialerMessageEvent>(extraBufferCapacity = 8)
    val messages: SharedFlow<DialerMessageEvent> = _messages.asSharedFlow()

    private var latestSettings = DialerSettings()
    private var lastKnownDefaultDialer: Boolean? = null
    private var pendingDialUriNumber: String? = null
    private var initialSettingsLoaded = false

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                latestSettings = settings
                _uiState.update { state ->
                    val targetScreen = if (!initialSettingsLoaded) {
                        if (settings.onboardingCompleted || pendingDialUriNumber != null) {
                            DialerScreen.Keypad
                        } else {
                            DialerScreen.Onboarding
                        }
                    } else {
                        state.currentScreen
                    }
                    initialSettingsLoaded = true
                    state.copy(
                        isLoading = false,
                        currentScreen = targetScreen,
                        dtmfTonesEnabled = settings.dtmfTonesEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        lastDialedNumber = settings.lastDialedNumber
                    )
                }
                refreshEnvironment()
            }
        }
    }

    fun handleIncomingDialIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_DIAL) return
        val extracted = PhoneNumberFormatter.extractFromDialUri(intent.data)
        if (extracted.isNotEmpty()) {
            pendingDialUriNumber = extracted
            _uiState.update { state ->
                val formatted = PhoneNumberFormatter.formatForDisplay(extracted, state.countryIso)
                state.copy(
                    currentScreen = DialerScreen.Keypad,
                    rawInput = extracted,
                    formattedNumber = formatted,
                    isEmergencyNumber = telecomRepository.isEmergencyNumber(extracted)
                )
            }
        } else if (initialSettingsLoaded) {
            _uiState.update { it.copy(currentScreen = DialerScreen.Keypad) }
        }
    }

    fun refreshEnvironment(rationaleLookup: ((String) -> Boolean)? = null) {
        val currentRaw = _uiState.value.rawInput
        val status = telecomRepository.readStatus(currentRaw)

        val previousRole = lastKnownDefaultDialer
        lastKnownDefaultDialer = status.isDefaultDialer
        if (previousRole == true && !status.isDefaultDialer) {
            // Immediately alert and lock call-log access when default phone role is lost.
            emitMessage(DialerMessageEvent.TextRes(R.string.msg_role_lost))
        }

        val callPhone = resolvePermissionState(
            permission = Manifest.permission.CALL_PHONE,
            isDefaultDialer = status.isDefaultDialer,
            requiresRole = false,
            rationaleLookup = rationaleLookup
        )
        val phoneState = resolvePermissionState(
            permission = Manifest.permission.READ_PHONE_STATE,
            isDefaultDialer = status.isDefaultDialer,
            requiresRole = false,
            rationaleLookup = rationaleLookup
        )
        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            resolvePermissionState(
                permission = Manifest.permission.POST_NOTIFICATIONS,
                isDefaultDialer = status.isDefaultDialer,
                requiresRole = false,
                rationaleLookup = rationaleLookup
            )
        } else {
            PermissionItemState(Manifest.permission.POST_NOTIFICATIONS, PermissionGrantStatus.Granted)
        }
        val callLog = resolvePermissionState(
            permission = Manifest.permission.READ_CALL_LOG,
            isDefaultDialer = status.isDefaultDialer,
            requiresRole = true,
            rationaleLookup = rationaleLookup
        )

        _uiState.update { state ->
            state.copy(
                isDefaultDialer = status.isDefaultDialer,
                isRoleAvailable = status.isRoleAvailable,
                airplaneModeOn = status.airplaneModeOn,
                hasSimCard = status.hasSimCard,
                countryIso = status.countryIso,
                formattedNumber = PhoneNumberFormatter.formatForDisplay(state.rawInput, status.countryIso),
                isEmergencyNumber = status.isEmergencyNumber,
                callPhoneState = callPhone,
                readPhoneState = phoneState,
                postNotificationsState = notifications,
                readCallLogState = callLog
            )
        }
    }

    private fun resolvePermissionState(
        permission: String,
        isDefaultDialer: Boolean,
        requiresRole: Boolean,
        rationaleLookup: ((String) -> Boolean)?
    ): PermissionItemState {
        if (requiresRole && !isDefaultDialer) {
            return PermissionItemState(permission, PermissionGrantStatus.LockedRequiresRole)
        }
        if (telecomRepository.hasPermission(permission)) {
            return PermissionItemState(permission, PermissionGrantStatus.Granted)
        }
        val wasRequested = permission in latestSettings.previouslyRequestedPermissions
        val shouldShowRationale = rationaleLookup?.invoke(permission) ?: true
        val status = when {
            !wasRequested -> PermissionGrantStatus.NotRequested
            shouldShowRationale -> PermissionGrantStatus.Denied
            else -> PermissionGrantStatus.PermanentlyDenied
        }
        return PermissionItemState(permission, status)
    }

    fun onPermissionResult(permission: String, rationaleLookup: (String) -> Boolean) {
        viewModelScope.launch {
            settingsRepository.markPermissionRequested(permission)
            latestSettings = latestSettings.copy(
                previouslyRequestedPermissions = latestSettings.previouslyRequestedPermissions + permission
            )
            refreshEnvironment(rationaleLookup)
        }
    }

    fun onRoleRequestFinished(rationaleLookup: (String) -> Boolean) {
        val wasDefault = lastKnownDefaultDialer == true
        refreshEnvironment(rationaleLookup)
        val nowDefault = telecomRepository.isDefaultDialer()
        if (!wasDefault && nowDefault) {
            emitMessage(DialerMessageEvent.TextRes(R.string.msg_role_granted))
        }
    }

    fun setOnboardingStep(step: Int) {
        _uiState.update { it.copy(onboardingStep = step.coerceIn(0, 2)) }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
        }
        _uiState.update {
            it.copy(
                currentScreen = DialerScreen.Keypad,
                onboardingStep = 0
            )
        }
    }

    fun reopenOnboarding() {
        _uiState.update {
            it.copy(
                showSetupSheet = false,
                currentScreen = DialerScreen.Onboarding,
                onboardingStep = 0
            )
        }
    }

    fun setShowSetupSheet(show: Boolean) {
        if (show) {
            refreshEnvironment()
        }
        _uiState.update { it.copy(showSetupSheet = show) }
    }

    fun toggleDtmfTones() {
        val next = !_uiState.value.dtmfTonesEnabled
        viewModelScope.launch { settingsRepository.setDtmfTonesEnabled(next) }
        _uiState.update { it.copy(dtmfTonesEnabled = next) }
        emitMessage(DialerMessageEvent.TextRes(if (next) R.string.msg_dtmf_on else R.string.msg_dtmf_off))
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        viewModelScope.launch { settingsRepository.setHapticsEnabled(next) }
        _uiState.update { it.copy(hapticsEnabled = next) }
        emitMessage(DialerMessageEvent.TextRes(if (next) R.string.msg_haptics_on else R.string.msg_haptics_off))
    }

    fun onKeyPressed(key: String) {
        val state = _uiState.value
        feedback.playKeyFeedback(
            key = key,
            playTone = state.dtmfTonesEnabled,
            playHaptics = state.hapticsEnabled
        )
        appendRaw(key)
    }

    fun onKeyLongPressed(key: String) {
        val state = _uiState.value
        feedback.playLongPressFeedback(playHaptics = state.hapticsEnabled)
        when (key) {
            "0" -> appendRaw("+")
            "1" -> dialVoicemail()
            "*" -> appendRaw(",")
            "#" -> appendRaw(";")
        }
    }

    private fun appendRaw(addition: String) {
        _uiState.update { state ->
            val combined = PhoneNumberFormatter.sanitizeDialableInput(state.rawInput + addition)
            if (combined == state.rawInput && addition != "+") return@update state
            state.copy(
                rawInput = combined,
                formattedNumber = PhoneNumberFormatter.formatForDisplay(combined, state.countryIso),
                isEmergencyNumber = telecomRepository.isEmergencyNumber(combined)
            )
        }
    }

    fun onBackspace() {
        val state = _uiState.value
        if (state.rawInput.isEmpty()) return
        if (state.hapticsEnabled) {
            feedback.playKeyFeedback("", playTone = false, playHaptics = true)
        }
        val updated = state.rawInput.dropLast(1)
        _uiState.update {
            it.copy(
                rawInput = updated,
                formattedNumber = PhoneNumberFormatter.formatForDisplay(updated, it.countryIso),
                isEmergencyNumber = telecomRepository.isEmergencyNumber(updated)
            )
        }
    }

    fun onClearInput() {
        val state = _uiState.value
        if (state.rawInput.isEmpty()) return
        feedback.playLongPressFeedback(playHaptics = state.hapticsEnabled)
        _uiState.update {
            it.copy(
                rawInput = "",
                formattedNumber = "",
                isEmergencyNumber = false
            )
        }
    }

    fun onPaste(clipboardText: String?) {
        val sanitized = PhoneNumberFormatter.sanitizeDialableInput(clipboardText.orEmpty())
        if (sanitized.isEmpty()) {
            emitMessage(DialerMessageEvent.TextRes(R.string.msg_clipboard_empty))
            return
        }
        _uiState.update { state ->
            state.copy(
                rawInput = sanitized,
                formattedNumber = PhoneNumberFormatter.formatForDisplay(sanitized, state.countryIso),
                isEmergencyNumber = telecomRepository.isEmergencyNumber(sanitized)
            )
        }
        emitMessage(DialerMessageEvent.TextRes(R.string.msg_pasted))
    }

    private fun dialVoicemail() {
        val vm = telecomRepository.getVoiceMailNumber()
        if (vm.isNullOrBlank()) {
            emitMessage(DialerMessageEvent.TextRes(R.string.msg_voicemail_unavailable))
            return
        }
        _uiState.update { state ->
            state.copy(
                rawInput = vm,
                formattedNumber = PhoneNumberFormatter.formatForDisplay(vm, state.countryIso),
                isEmergencyNumber = false
            )
        }
        dispatchCall(vm)
    }

    fun onCallPressed() {
        val state = _uiState.value
        if (state.rawInput.isEmpty()) {
            if (state.lastDialedNumber.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        rawInput = state.lastDialedNumber,
                        formattedNumber = PhoneNumberFormatter.formatForDisplay(
                            state.lastDialedNumber,
                            it.countryIso
                        ),
                        isEmergencyNumber = telecomRepository.isEmergencyNumber(state.lastDialedNumber)
                    )
                }
                emitMessage(DialerMessageEvent.TextRes(R.string.msg_last_number_recalled))
            } else {
                emitMessage(DialerMessageEvent.TextRes(R.string.msg_no_last_number))
            }
            return
        }
        dispatchCall(state.rawInput)
    }

    private fun dispatchCall(number: String) {
        val isEmergency = telecomRepository.isEmergencyNumber(number)
        if (!isEmergency) {
            viewModelScope.launch {
                settingsRepository.setLastDialedNumber(number)
            }
        }
        when (val result = telecomRepository.placeCall(number)) {
            is CallDispatchResult.PlacedDirectly -> {
                // System Telecom UI or device fallback handles the active call in Phase 1.
            }
            is CallDispatchResult.OpenedSystemDialer -> {
                val res = if (result.isUssdNote) R.string.msg_ussd_fallback else R.string.msg_opened_system_dialer
                emitMessage(DialerMessageEvent.TextRes(res))
            }
            CallDispatchResult.EmptyNumber -> {
                emitMessage(DialerMessageEvent.TextRes(R.string.msg_no_last_number))
            }
            CallDispatchResult.AirplaneModeBlocked -> {
                emitMessage(DialerMessageEvent.TextRes(R.string.msg_airplane_blocked))
            }
            CallDispatchResult.NoDialerAvailable -> {
                emitMessage(DialerMessageEvent.TextRes(R.string.msg_no_dialer_app))
            }
            is CallDispatchResult.Failed -> {
                if (!result.reason.isNullOrBlank()) {
                    emitMessage(DialerMessageEvent.Raw(result.reason))
                } else {
                    emitMessage(DialerMessageEvent.TextRes(R.string.msg_call_failed))
                }
            }
        }
    }

    fun emitMessage(event: DialerMessageEvent) {
        _messages.tryEmit(event)
    }

    override fun onCleared() {
        feedback.release()
        super.onCleared()
    }
}
