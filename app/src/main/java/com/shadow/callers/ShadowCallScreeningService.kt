package com.shadow.callers

import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService

/**
 * Reads incoming caller number and applies the user's on-device block list and spam reports.
 * Contact names are looked up locally only when the user grants Contacts permission.
 * No audio is recorded and no phone number is uploaded.
 */
class ShadowCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart.orEmpty()
        val displayName = lookupContactName(number)
        val shouldBlock = number.isNotBlank() &&
            (CallProtectionStore.isBlocked(this, number) || CallProtectionStore.isReportedSpam(this, number))
        CallProtectionStore.saveIncoming(this, number, shouldBlock, displayName)

        val response = CallResponse.Builder()
            .setDisallowCall(shouldBlock)
            .setRejectCall(shouldBlock)
            .setSilenceCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
    }

    private fun lookupContactName(number: String): String {
        if (number.isBlank() || checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return ""
        }
        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(number)
        )
        return contentResolver.query(
            lookupUri,
            arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
        }.orEmpty()
    }
}
