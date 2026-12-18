package com.shadow.callers

import android.telecom.Call
import android.telecom.CallScreeningService

/**
 * Safe starter call-screening service.
 * It currently allows every call and does not record, silence, or block calls.
 * User must explicitly grant the Android Call Screening role in system settings.
 */
class ShadowCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val response = CallResponse.Builder()
            .setDisallowCall(false)
            .setRejectCall(false)
            .setSilenceCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
    }
}
