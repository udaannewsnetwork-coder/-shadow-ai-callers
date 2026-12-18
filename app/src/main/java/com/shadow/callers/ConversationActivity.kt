package com.shadow.callers

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ShadowChatMessage(val speaker: String, val text: String, val time: Long)

internal object ShadowChatStore {
    private const val PREFS = "shadow_voice_brain"
    private const val KEY_MESSAGES = "messages"

    fun load(context: android.content.Context): List<ShadowChatMessage> {
        val raw = context.getSharedPreferences(PREFS, 0).getString(KEY_MESSAGES, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                ShadowChatMessage(item.optString("speaker"), item.optString("text"), item.optLong("time"))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: android.content.Context, messages: List<ShadowChatMessage>) {
        val array = JSONArray()
        messages.takeLast(100).forEach { message ->
            array.put(JSONObject().put("speaker", message.speaker).put("text", message.text).put("time", message.time))
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY_MESSAGES, array.toString()).apply()
    }

    fun clear(context: android.content.Context) {
        context.getSharedPreferences(PREFS, 0).edit().remove(KEY_MESSAGES).apply()
    }

    fun clearForPrivacy(context: android.content.Context) {
        clear(context)
    }
}

class ConversationActivity : ComponentActivity() {
    private var speechEngine: TextToSpeech? = null
    private var pendingReply: String? = null
    private val messages = mutableStateListOf<ShadowChatMessage>()
    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchSpeechInput()
    }
    private val speechLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == RESULT_OK && !spoken.isNullOrBlank()) sendMessage(spoken)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        messages.addAll(ShadowChatStore.load(this))
        if (messages.isEmpty()) {
            messages.add(ShadowChatMessage("SHADOW", "नमस्ते! मैं SHADOW हूँ। मुझसे हिंदी या English में बात करें। अब मैं Cloud AI से भी जवाब दे सकता हूँ।", System.currentTimeMillis()))
        }
        val privacyPrefs = getSharedPreferences("shadow_privacy", MODE_PRIVATE)
        var aiConsentGiven by mutableStateOf(privacyPrefs.getBoolean("ai_data_consent", false))
        var showAiConsentDialog by mutableStateOf(false)
        var pendingConsentQuestion by mutableStateOf<String?>(null)
        speechEngine = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                speechEngine?.language = Locale("hi", "IN")
                pendingReply?.let {
                    speechEngine?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "shadow_pending")
                    pendingReply = null
                }
            }
        }
        setContent {
            ConversationScreen(
                messages = messages,
                onSend = { question ->
                    if (aiConsentGiven) sendMessage(question)
                    else {
                        pendingConsentQuestion = question
                        showAiConsentDialog = true
                    }
                },
                onMic = { requestSpeechInput() },
                showAiConsentDialog = showAiConsentDialog,
                onConsentAccept = {
                    privacyPrefs.edit().putBoolean("ai_data_consent", true).apply()
                    aiConsentGiven = true
                    showAiConsentDialog = false
                    pendingConsentQuestion?.let { sendMessage(it) }
                    pendingConsentQuestion = null
                },
                onConsentDismiss = {
                    showAiConsentDialog = false
                    pendingConsentQuestion = null
                },
                onClear = {
                    messages.clear()
                    ShadowChatStore.clear(this)
                    messages.add(ShadowChatMessage("SHADOW", "Chat history साफ कर दी गई है। बताइए, मैं कैसे मदद करूँ?", System.currentTimeMillis()))
                    ShadowChatStore.save(this, messages)
                }
            )
        }
    }

    private fun requestSpeechInput() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            launchSpeechInput()
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun launchSpeechInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "SHADOW से बात करें")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            addAssistantMessage("इस फोन में speech recognition उपलब्ध नहीं है। आप नीचे लिखकर बात कर सकते हैं।")
        }
    }

    private fun sendMessage(raw: String) {
        val question = raw.trim()
        if (question.isBlank()) return
        messages.add(ShadowChatMessage("YOU", question, System.currentTimeMillis()))
        ShadowChatStore.save(this, messages)
        val history = messages.takeLast(20).filter { it.speaker == "YOU" || it.speaker == "SHADOW" }
            .map { (if (it.speaker == "YOU") "user" else "assistant") to it.text }
        Thread {
            try {
                val answer = ShadowAiClient.chat(history)
                runOnUiThread { addAssistantMessage(answer); ShadowChatStore.save(this, messages) }
            } catch (error: Exception) {
                runOnUiThread { addAssistantMessage("Cloud AI से जवाब नहीं मिला: " + (error.message ?: "Network error") + "। Internet connection जाँचें और थोड़ी देर बाद फिर कोशिश करें।") }
            }
        }.start()
    }

    private fun addAssistantMessage(answer: String) {
        messages.add(ShadowChatMessage("SHADOW", answer, System.currentTimeMillis()))
        ShadowChatStore.save(this, messages)
        if (speechEngine?.isSpeaking == true) speechEngine?.stop()
        if (speechEngine != null) {
            speechEngine?.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "shadow_chat_reply")
        } else {
            pendingReply = answer
        }
    }

    private fun buildReply(question: String): String {
        val q = question.lowercase(Locale.ROOT)
        return when {
            q.contains("नमस्ते") || q.contains("hello") || q.contains("हेलो") || q == "hi" || q.startsWith("hey") ->
                "नमस्ते! 😊 बताइए, आज मैं आपकी क्या मदद करूँ?"
            q.contains("तुम कौन") || q.contains("who are you") || q.contains("तुम्हारा नाम") ->
                "मेरा नाम SHADOW है। मैं SHADOW AI CALLERS का voice assistant हूँ।"
            q.contains("समय") || q.contains("टाइम") || q.contains("time") ->
                "अभी समय है " + SimpleDateFormat("hh:mm a", Locale("hi", "IN")).format(Date()) + "।"
            q.contains("तारीख") || q.contains("आज कौन सा दिन") || q.contains("date") || q.contains("day today") ->
                "आज " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale("hi", "IN")).format(Date()) + " है।"
            q.contains("कैसे हो") || q.contains("how are you") ->
                "मैं ठीक हूँ और आपकी मदद के लिए तैयार हूँ! आप कैसे हैं?"
            q.contains("धन्यवाद") || q.contains("thank") ->
                "आपका स्वागत है! 😊 जब भी जरूरत हो, SHADOW यहाँ है।"
            q.contains("मदद") || q.contains("help") || q.contains("क्या कर सकते") ->
                "मैं अभी समय और तारीख बता सकता हूँ, सामान्य greetings का जवाब दे सकता हूँ और basic सवालों में मदद कर सकता हूँ। आप लिखकर या microphone से बात कर सकते हैं।"
            q.contains("मौसम") || q.contains("weather") ->
                "मौसम बताने के लिए live internet weather service अभी जुड़ी नहीं है। इस version में मैं live forecast नहीं देख सकता।"
            q.contains("याद") || q.contains("reminder") || q.contains("अलार्म") || q.contains("alarm") ->
                "Reminder लगाने के लिए SHADOW Settings में जाकर Smart Reminders & Alarm खोलें।"
            q.contains("नोट") || q.contains("note") ->
                "Notes सेव करने के लिए Settings में SHADOW Quick Notes खोलें।"
            q.contains("कॉल") || q.contains("call") ->
                "कॉल लगाने के लिए मौजूदा Voice Assistant में बोलें: Call के बाद नंबर। कॉल शुरू करने से पहले Android permission माँग सकता है।"
            q.contains("तुम मेरी बात") || q.contains("समझते") ->
                "मैं आपके लिखे और बोले हुए शब्द पहचान सकता हूँ। अभी offline basic mode है, इसलिए हर खुले सवाल का जवाब नहीं दे पाऊँगा।"
            q.contains("joke") || q.contains("चुटकुला") || q.contains("मजाक") ->
                "एक छोटा सा जोक: कंप्यूटर ठंड में क्यों काँपता है? क्योंकि उसकी Windows खुली रह गई! 😄"
            q.contains("पढ़ाई") || q.contains("study") || q.contains("समझाओ") ->
                "ज़रूर! अपना विषय और सवाल लिखिए। मैं basic explanation देने की कोशिश करूँगा; जटिल सवालों के लिए online AI brain जोड़ना अगला upgrade होगा।"
            else ->
                "मैंने आपकी बात सुनी: “$question”। अभी मेरा offline Voice Brain सीमित है। सामान्य commands, समय, तारीख और कुछ basic बातचीत कर सकता हूँ; ज्यादा समझदार जवाबों के लिए secure AI service जोड़नी होगी।"
        }
    }

    override fun onDestroy() {
        speechEngine?.stop()
        speechEngine?.shutdown()
        speechEngine = null
        super.onDestroy()
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ConversationScreen(
    messages: List<ShadowChatMessage>,
    onSend: (String) -> Unit,
    onMic: () -> Unit,
    showAiConsentDialog: Boolean,
    onConsentAccept: () -> Unit,
    onConsentDismiss: () -> Unit,
    onClear: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Color(0xFF090B16),
        surface = Color(0xFF171B2D),
        primary = Color(0xFF8B5CF6),
        secondary = Color(0xFF38BDF8)
    )) {
        if (showAiConsentDialog) {
            AlertDialog(
                onDismissRequest = onConsentDismiss,
                title = { Text("Cloud AI data notice") },
                text = {
                    Text("SHADOW भेजे गए chat text और हाल की बातचीत के कुछ messages को जवाब बनाने के लिए Cloudflare Workers AI पर भेजता है। Chat history इस फोन पर भी सेव रहती है। Microphone से बोले गए शब्द Android के speech-recognition service से text में बदले जाते हैं। संवेदनशील जानकारी, password या OTP न भेजें। जारी रखने के लिए सहमति दें।")
                },
                confirmButton = { TextButton(onClick = onConsentAccept) { Text("Agree & continue") } },
                dismissButton = { TextButton(onClick = onConsentDismiss) { Text("Not now") } }
            )
        }
        Scaffold(
            containerColor = Color(0xFF090B16),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("SHADOW VOICE BRAIN", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text("Cloud AI • Internet required", fontSize = 11.sp, color = Color(0xFFADB4CC))
                        }
                    },
                    actions = {
                        Text("AI READY", color = Color(0xFF38BDF8), fontSize = 12.sp)
                        TextButton(onClick = onClear) { Text("Clear chat") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF171B2D), titleContentColor = Color.White)
                )
            },
            bottomBar = {
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF171B2D)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("SHADOW से कुछ पूछें...") },
                        maxLines = 3,
                        shape = RoundedCornerShape(18.dp)
                    )
                    IconButton(onClick = onMic) {
                        Icon(Icons.Default.Mic, contentDescription = "Speak", tint = Color(0xFF38BDF8))
                    }
                    IconButton(
                        onClick = { val text = input; input = ""; onSend(text) },
                        enabled = input.isNotBlank()
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = Color(0xFF8B5CF6))
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { message ->
                    val isUser = message.speaker == "YOU"
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Column(
                            Modifier.widthIn(max = 310.dp)
                                .background(
                                    if (isUser) Color(0xFF302653) else Color(0xFF171B2D),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Text(if (isUser) "YOU" else "SHADOW", color = if (isUser) Color(0xFFC4B5FD) else Color(0xFF38BDF8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(message.text, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.time)), color = Color(0xFFADB4CC), fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}
