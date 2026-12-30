package com.example.telecom

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.util.Locale

data class DeviceTelecomStatus(
    val isDefaultDialer: Boolean,
    val isRoleAvailable: Boolean,
    val airplaneModeOn: Boolean,
    val hasSimCard: Boolean,
    val countryIso: String,
    val isEmergencyNumber: Boolean = false
)

sealed interface CallDispatchResult {
    data class PlacedDirectly(val number: String) : CallDispatchResult
    data class OpenedSystemDialer(val number: String, val isUssdNote: Boolean = false) : CallDispatchResult
    data object EmptyNumber : CallDispatchResult
    data object AirplaneModeBlocked : CallDispatchResult
    data object NoDialerAvailable : CallDispatchResult
    data class Failed(val reason: String?) : CallDispatchResult
}

class TelecomRepository(private val context: Context) {

    private val roleManager: RoleManager? = context.getSystemService(RoleManager::class.java)
    private val telecomManager: TelecomManager? = context.getSystemService(TelecomManager::class.java)
    private val telephonyManager: TelephonyManager? = context.getSystemService(TelephonyManager::class.java)

    fun isDefaultDialer(): Boolean {
        return try {
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } catch (_: Throwable) {
            false
        }
    }

    fun isDialerRoleAvailable(): Boolean {
        return try {
            roleManager?.isRoleAvailable(RoleManager.ROLE_DIALER) == true
        } catch (_: Throwable) {
            false
        }
    }

    fun createRequestDialerRoleIntent(): Intent? {
        return try {
            if (isDialerRoleAvailable()) {
                roleManager?.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun hasPermission(permission: String): Boolean {
        if (permission == Manifest.permission.POST_NOTIFICATIONS && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun isAirplaneModeOn(): Boolean {
        return try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        } catch (_: Throwable) {
            false
        }
    }

    fun hasSimCard(): Boolean {
        return try {
            val tm = telephonyManager ?: return false
            when (tm.simState) {
                TelephonyManager.SIM_STATE_READY,
                TelephonyManager.SIM_STATE_NETWORK_LOCKED,
                TelephonyManager.SIM_STATE_PIN_REQUIRED,
                TelephonyManager.SIM_STATE_PUK_REQUIRED -> true
                TelephonyManager.SIM_STATE_ABSENT,
                TelephonyManager.SIM_STATE_UNKNOWN -> false
                else -> true
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun getDeviceCountryIso(): String {
        val tm = telephonyManager
        val networkIso = try {
            tm?.networkCountryIso.orEmpty()
        } catch (_: Throwable) {
            ""
        }
        val simIso = try {
            tm?.simCountryIso.orEmpty()
        } catch (_: Throwable) {
            ""
        }
        val localeIso = Locale.getDefault().country.orEmpty()
        val chosen = when {
            networkIso.length == 2 -> networkIso
            simIso.length == 2 -> simIso
            localeIso.length == 2 -> localeIso
            else -> "IN"
        }
        return chosen.uppercase(Locale.US)
    }

    fun isEmergencyNumber(rawNumber: String): Boolean {
        if (rawNumber.isBlank()) return false
        return try {
            telephonyManager?.isEmergencyNumber(rawNumber) == true
        } catch (_: Throwable) {
            false
        }
    }

    fun readStatus(currentInput: String): DeviceTelecomStatus {
        return DeviceTelecomStatus(
            isDefaultDialer = isDefaultDialer(),
            isRoleAvailable = isDialerRoleAvailable(),
            airplaneModeOn = isAirplaneModeOn(),
            hasSimCard = hasSimCard(),
            countryIso = getDeviceCountryIso(),
            isEmergencyNumber = isEmergencyNumber(currentInput)
        )
    }

    @SuppressLint("MissingPermission")
    fun getVoiceMailNumber(): String? {
        if (!hasPermission(Manifest.permission.READ_PHONE_STATE)) return null
        return try {
            val tm = telephonyManager ?: return null
            val vm = tm.voiceMailNumber
            if (!vm.isNullOrBlank()) vm else null
        } catch (_: Throwable) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun placeCall(rawInput: String): CallDispatchResult {
        val sanitized = PhoneNumberFormatter.sanitizeDialableInput(rawInput)
        if (sanitized.isEmpty()) {
            return CallDispatchResult.EmptyNumber
        }

        val isEmergency = isEmergencyNumber(sanitized)
        val isUssd = PhoneNumberFormatter.isUssdOrMmiCode(sanitized)

        // Never block, delay, or confirm emergency numbers.
        if (!isEmergency && isAirplaneModeOn()) {
            return CallDispatchResult.AirplaneModeBlocked
        }

        val uri = PhoneNumberFormatter.toTelUri(sanitized)
        val defaultDialer = isDefaultDialer()
        val canPlaceDirectly = defaultDialer && hasPermission(Manifest.permission.CALL_PHONE)

        if (canPlaceDirectly && telecomManager != null) {
            return try {
                val extras = Bundle().apply {
                    putBoolean(TelecomManager.EXTRA_START_CALL_WITH_SPEAKERPHONE, false)
                }
                telecomManager.placeCall(uri, extras)
                CallDispatchResult.PlacedDirectly(sanitized)
            } catch (_: SecurityException) {
                openSystemDialerFallback(uri, sanitized, isUssdNote = isUssd)
            } catch (throwable: Throwable) {
                if (isUssd) {
                    openSystemDialerFallback(uri, sanitized, isUssdNote = true)
                } else {
                    CallDispatchResult.Failed(throwable.localizedMessage)
                }
            }
        }

        return openSystemDialerFallback(uri, sanitized, isUssdNote = isUssd)
    }

    fun openSystemDialerFallback(uri: Uri, sanitized: String, isUssdNote: Boolean = false): CallDispatchResult {
        val baseIntent = Intent(Intent.ACTION_DIAL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            val pm = context.packageManager
            val otherHandlers = pm.queryIntentActivities(baseIntent, PackageManager.MATCH_DEFAULT_ONLY)
                .filter { it.activityInfo.packageName != context.packageName }

            val targetIntent = if (otherHandlers.isNotEmpty()) {
                val chosen = otherHandlers.firstOrNull {
                    (it.activityInfo.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                } ?: otherHandlers.first()
                Intent(baseIntent).apply {
                    setClassName(chosen.activityInfo.packageName, chosen.activityInfo.name)
                }
            } else {
                baseIntent
            }

            if (otherHandlers.isEmpty()) {
                return CallDispatchResult.NoDialerAvailable
            }

            context.startActivity(targetIntent)
            CallDispatchResult.OpenedSystemDialer(sanitized, isUssdNote)
        } catch (_: ActivityNotFoundException) {
            CallDispatchResult.NoDialerAvailable
        } catch (throwable: Throwable) {
            CallDispatchResult.Failed(throwable.localizedMessage)
        }
    }

    fun createAppSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
