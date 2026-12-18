package com.shadow.callers

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

class ShadowInCallService : InCallService() {
    override fun onCreate() {
        super.onCreate()
        serviceInstance = this
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "SHADOW call controls", NotificationManager.IMPORTANCE_HIGH)
            channel.description = "Incoming and ongoing call controls"
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        activeCall = call
        call.registerCallback(callCallback)
        showCallNotification(call)
    }

    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callCallback)
        if (activeCall === call) activeCall = null
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        super.onCallRemoved(call)
    }

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            showCallNotification(call)
        }
    }

    private fun showCallNotification(call: Call) {
        val incoming = call.state == Call.STATE_RINGING
        val openIntent = PendingIntent.getActivity(
            this, 10, Intent(this, CallControlActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(if (incoming) "Incoming call" else "SHADOW call controls")
            .setContentText(if (incoming) "Tap to answer or decline" else "Tap to manage your call")
            .setCategory(Notification.CATEGORY_CALL)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .setFullScreenIntent(openIntent, incoming)
            .addAction(Notification.Action.Builder(null, if (incoming) "Answer" else "End call", actionIntent(ACTION_ANSWER_OR_END)).build())
            .addAction(Notification.Action.Builder(null, if (incoming) "Decline" else "Mute", actionIntent(if (incoming) ACTION_REJECT else ACTION_MUTE)).build())
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, builder.build())
    }

    private fun actionIntent(action: String): PendingIntent =
        PendingIntent.getBroadcast(
            this, action.hashCode(),
            Intent(this, CallActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun setSpeaker(enabled: Boolean) {
        setAudioRoute(if (enabled) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE)
    }

    fun toggleMute() { setMuted(!(callAudioState?.isMuted ?: false)) }

    companion object {
        const val CHANNEL_ID = "shadow_call_controls"
        const val NOTIFICATION_ID = 7601
        const val ACTION_ANSWER_OR_END = "com.shadow.callers.ANSWER_OR_END"
        const val ACTION_REJECT = "com.shadow.callers.REJECT"
        const val ACTION_MUTE = "com.shadow.callers.MUTE"
        const val ACTION_SPEAKER = "com.shadow.callers.SPEAKER"
        @Volatile var activeCall: Call? = null
            private set
        @Volatile private var serviceInstance: ShadowInCallService? = null
        fun speaker(enabled: Boolean) { serviceInstance?.setSpeaker(enabled) }
        fun toggleMute() { serviceInstance?.toggleMute() }
    }
}
