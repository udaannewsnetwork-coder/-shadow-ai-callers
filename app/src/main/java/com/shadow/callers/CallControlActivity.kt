package com.shadow.callers

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.telecom.Call
import android.telecom.VideoProfile
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale

class CallControlActivity : ComponentActivity() {
    private var message by mutableStateOf("SHADOW call controls ready.")
    private var muted by mutableStateOf(false)
    private var speaker by mutableStateOf(false)
    private var tts: TextToSpeech? = null

    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val phrase = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.lowercase(Locale.ROOT).orEmpty()
        val call = ShadowInCallService.activeCall
        when {
            phrase.contains("answer") || phrase.contains("जवाब") || phrase.contains("उठाओ") -> {
                if (call?.state == Call.STATE_RINGING) call.answer(VideoProfile.STATE_AUDIO_ONLY)
                message = "कॉल का जवाब दे रहा हूँ।"
            }
            phrase.contains("reject") || phrase.contains("decline") || phrase.contains("काट दो") && call?.state == Call.STATE_RINGING -> {
                if (call?.state == Call.STATE_RINGING) call.reject(false, null)
                message = "कॉल अस्वीकार कर दी।"
            }
            phrase.contains("end") || phrase.contains("hang up") || phrase.contains("कॉल काट") -> {
                call?.disconnect()
                message = "कॉल समाप्त कर रहा हूँ।"
            }
            phrase.contains("mute") || phrase.contains("म्यूट") -> {
                muted = !muted
                ShadowInCallService.toggleMute()
                message = if (muted) "माइक म्यूट है।" else "माइक चालू है।"
            }
            phrase.contains("speaker") || phrase.contains("स्पीकर") -> {
                speaker = !speaker
                ShadowInCallService.speaker(speaker)
                message = if (speaker) "स्पीकर चालू है।" else "स्पीकर बंद है।"
            }
            else -> message = "कमांड समझ नहीं आया। Answer, End call, Mute या Speaker बोलें।"
        }
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "shadow_call_voice")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale("hi", "IN")
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("SHADOW CALL CONTROL", style = MaterialTheme.typography.headlineSmall)
                    Text(message)
                    Button(onClick = {
                        ShadowInCallService.activeCall?.let {
                            if (it.state == Call.STATE_RINGING) it.answer(VideoProfile.STATE_AUDIO_ONLY)
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Answer call") }
                    Button(onClick = { ShadowInCallService.activeCall?.disconnect() }, modifier = Modifier.fillMaxWidth()) { Text("End call") }
                    Button(onClick = {
                        muted = !muted
                        ShadowInCallService.toggleMute()
                        message = if (muted) "Microphone muted" else "Microphone unmuted"
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (muted) "Unmute microphone" else "Mute microphone") }
                    Button(onClick = {
                        speaker = !speaker
                        ShadowInCallService.speaker(speaker)
                        message = if (speaker) "Speaker on" else "Speaker off"
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (speaker) "Turn speaker off" else "Turn speaker on") }
                    Button(onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "बोलें: कॉल उठाओ, कॉल काटो, म्यूट या स्पीकर")
                        }
                        try { voiceLauncher.launch(intent) } catch (_: Exception) { message = "Voice recognition unavailable" }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Speak call command") }
                    Text("Voice commands: कॉल उठाओ • कॉल काटो • म्यूट करो • स्पीकर चालू करो")
                }
            }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }
}
