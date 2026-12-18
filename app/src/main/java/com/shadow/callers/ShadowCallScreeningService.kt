package com.shadow.callers

import android.telecom.Call
import android.telecom.CallScreeningService

/**
 * Reads incoming caller number and applies the user's on-device block list and spam reports.
 * No audio is recorded and no phone number is uploaded.
 */
class ShadowCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart.orEmpty()
        val shouldBlock = number.isNotBlank() && (CallProtectionStore.isBlocked(this, number) || CallProtectionStore.isReportedSpam(this, number))
        CallProtectionStore.saveIncoming(this, number, shouldBlock)

        val response = CallResponse.Builder()
            .setDisallowCall(shouldBlock)
            .setRejectCall(shouldBlock)
            .setSilenceCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
    }
}
