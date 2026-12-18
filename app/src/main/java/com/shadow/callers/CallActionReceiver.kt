package com.shadow.callers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telecom.Call

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val call = ShadowInCallService.activeCall ?: return
        when (intent.action) {
            ShadowInCallService.ACTION_ANSWER_OR_END -> {
                if (call.state == Call.STATE_RINGING) call.answer(0) else call.disconnect()
            }
            ShadowInCallService.ACTION_REJECT -> if (call.state == Call.STATE_RINGING) call.reject(false, null)
            ShadowInCallService.ACTION_MUTE -> call.audioState?.let { call.setMuted(!it.isMuted) }
            ShadowInCallService.ACTION_SPEAKER -> ShadowInCallService.speaker(true)
        }
    }
}
