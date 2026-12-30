package com.example.telecom

import android.content.Intent
import android.os.IBinder
import android.telecom.Call
import android.telecom.InCallService

/**
 * Minimal Telecom InCallService required for RoleManager.ROLE_DIALER eligibility in Phase 1.
 * Full incoming/active call UI, CallStyle notifications, and lock-screen handling are added in Phase 2.
 * Ringtone playback is intentionally left to Android Telecom (IN_CALL_SERVICE_RINGING is not set).
 */
class SkInCallService : InCallService() {

    override fun onBind(intent: Intent?): IBinder? {
        // Must never return null or RoleManager will consider the app ineligible for ROLE_DIALER.
        return super.onBind(intent)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        // Phase 2 attaches call state callbacks and presents the incoming/active call UI.
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        // Phase 2 detaches callbacks and tears down call notifications.
    }
}
