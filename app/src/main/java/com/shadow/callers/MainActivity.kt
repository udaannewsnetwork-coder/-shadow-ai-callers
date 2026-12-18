package com.shadow.callers

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.Date
import java.text.SimpleDateFormat
import org.json.JSONArray
import org.json.JSONObject
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF090B16)
private val Panel = Color(0xFF171B2D)
private val Violet = Color(0xFF8B5CF6)
private val Cyan = Color(0xFF38BDF8)

class MainActivity : ComponentActivity() {
    var recognizedSpeech by mutableStateOf("Tap the microphone and speak.")
        private set
    var voiceReply by mutableStateOf("SHADOW voice assistant is ready.")
    private val contactsPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private var pendingDirectCallNumber: String? = null
    private val callPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val phone = pendingDirectCallNumber
        pendingDirectCallNumber = null
        if (granted && !phone.isNullOrBlank()) {
            try {
                startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(phone))))
                voiceReply = "कॉल लगा रहा हूँ।"
            } catch (_: Exception) {
                voiceReply = "इस नंबर पर कॉल नहीं लग सकी।"
            }
        } else {
            voiceReply = "सीधे कॉल करने के लिए Phone permission जरूरी है।"
        }
        speechEngine?.speak(voiceReply, TextToSpeech.QUEUE_FLUSH, null, "shadow_call_reply")
    }
    private var speechEngine: TextToSpeech? = null

    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == RESULT_OK && !spoken.isNullOrBlank()) {
            recognizedSpeech = spoken
            voiceReply = makeVoiceReply(spoken)
            val command = spoken.trim().lowercase(Locale.ROOT)
            try {
                when {
                    command.startsWith("call ") || command.startsWith("कॉल करो ") || command.startsWith("कॉल लगाओ ") ||
                        command.endsWith(" को कॉल करो") || command.endsWith(" को कॉल लगाओ") -> {
                        val target = when {
                            command.startsWith("call ") -> spoken.substringAfter(" ", "").removePrefix("to ").trim()
                            command.startsWith("कॉल करो ") -> spoken.substringAfter("कॉल करो ", "").trim()
                            command.startsWith("कॉल लगाओ ") -> spoken.substringAfter("कॉल लगाओ ", "").trim()
                            command.endsWith(" को कॉल करो") -> spoken.dropLast(" को कॉल करो".length).trim()
                            else -> spoken.dropLast(" को कॉल लगाओ".length).trim()
                        }
                        val phone = resolvePhoneNumber(target)
                        if (phone != null) {
                            voiceReply = "सीधे कॉल लगा रहा हूँ।"
                            if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                                startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(phone))))
                            } else {
                                pendingDirectCallNumber = phone
                                callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                            }
                        } else if (!voiceReply.contains("एक से अधिक") && !voiceReply.contains("Contacts permission")) {
                            voiceReply = "यह नाम या नंबर नहीं मिला। कृपया संपर्क का सही नाम या नंबर बोलें।"
                        }
                    }
                    command.startsWith("message ") || command.startsWith("sms ") || command.startsWith("मैसेज ") || command.startsWith("संदेश ") -> {
                        val raw = when {
                            command.startsWith("message ") -> spoken.substringAfter("message ", "")
                            command.startsWith("sms ") -> spoken.substringAfter("sms ", "")
                            command.startsWith("मैसेज ") -> spoken.substringAfter("मैसेज ", "")
                            else -> spoken.substringAfter("संदेश ", "")
                        }.trim()
                        val englishParts = raw.split(Regex("\\s+say(?:ing)?\\s+", RegexOption.IGNORE_CASE), limit = 2)
                        val hindiParts = raw.split(" को ", limit = 2)
                        val parts = when {
                            englishParts.size == 2 -> englishParts
                            hindiParts.size == 2 -> hindiParts
                            else -> raw.split(Regex("\\s+"), limit = 2)
                        }
                        val recipient = parts.firstOrNull()?.removePrefix("to ")?.trim().orEmpty()
                        val phone = if (recipient.isNotBlank()) resolvePhoneNumber(recipient) else null
                        val body = if (parts.size > 1) parts[1].trim() else ""
                        if (phone != null && body.isNotBlank()) {
                            voiceReply = "मैसेज ऐप खोल रहा हूँ। भेजने से पहले मैसेज जाँचकर Send दबाएँ।"
                            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(phone))).putExtra("sms_body", body))
                        } else {
                            voiceReply = "मैसेज के लिए बोलें: Message 9876543210 Hello, कैसे हो।"
                        }
                    }
                    command.contains("dialer") || command.contains("डायलर") || command.contains("नंबर मिलाने") ->
                        startActivity(Intent(Intent.ACTION_DIAL))
                    command.contains("phone settings") || command.contains("फोन सेटिंग") ->
                        startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                }
            } catch (_: Exception) {
                voiceReply = "यह सुविधा इस फोन पर उपलब्ध नहीं है।"
            }
            speechEngine?.speak(voiceReply, TextToSpeech.QUEUE_FLUSH, null, "shadow_reply")
        } else {
            voiceReply = "I could not hear that clearly. Please try again."
        }
    }
    private val audioPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchVoiceRecognition() else voiceReply = "Microphone permission is needed for voice input."
    }
    private val screeningLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val dialerRoleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speechEngine = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) speechEngine?.language = Locale("hi", "IN")
        }
        setContent {
            ShadowApp(
                onEnableScreening = { requestScreeningRole() },
                onEnableDialer = { requestDialerRole() },
                onStartVoice = { requestVoiceInput() },
                onEnableContactNames = { requestContactPermission() },
                recognizedSpeech = recognizedSpeech,
                voiceReply = voiceReply
            )
        }
    }

    private fun resolvePhoneNumber(target: String): String? {
        val digits = target.filter { it.isDigit() || it == '+' }
        if (digits.count { it.isDigit() } >= 7) return digits
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            voiceReply = "संपर्क के नाम से कॉल या मैसेज करने के लिए Contacts permission दें, या नंबर बोलें।"
            return null
        }
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?"
        val selectionArgs = arrayOf("%$target%")
        val matches = mutableListOf<Pair<String, String>>()
        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIndex).orEmpty()
                val phone = cursor.getString(numberIndex).orEmpty()
                if (phone.isNotBlank()) matches.add(name to phone)
            }
        }
        val exactMatches = matches.filter { it.first.equals(target, ignoreCase = true) }
        val candidates = (if (exactMatches.isNotEmpty()) exactMatches else matches)
            .distinctBy { it.second.filter { ch -> ch.isDigit() } }
        return when {
            candidates.size == 1 -> candidates.first().second
            candidates.size > 1 -> {
                voiceReply = "एक से अधिक संपर्क मिले। कृपया पूरा नाम बोलें।"
                null
            }
            else -> null
        }
    }

    private fun requestContactPermission() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    private fun requestVoiceInput() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            launchVoiceRecognition()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun launchVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to SHADOW")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            voiceReply = "Speech recognition is not available on this device."
        }
    }

    private fun makeVoiceReply(spoken: String): String {
        val words = spoken.lowercase(Locale.ROOT)
        return when {
            words.contains("hello") || words.contains("नमस्ते") || words.contains("हेलो") ->
                "नमस्ते! मैं SHADOW हूँ। मैं आपकी मदद के लिए तैयार हूँ।"
            words.contains("time") || words.contains("समय") || words.contains("टाइम") ->
                "अभी समय है " + SimpleDateFormat("hh:mm a", Locale("hi", "IN")).format(Date())
            words.contains("date") || words.contains("तारीख") || words.contains("आज कौन सा दिन") ->
                "आज " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale("hi", "IN")).format(Date()) + " है।"
            words.contains("who are you") || words.contains("तुम कौन") || words.contains("आप कौन") ->
                "मैं SHADOW AI CALLERS हूँ। आपका फोन सुरक्षा और voice assistant app।"
            words.contains("help") || words.contains("मदद") || words.contains("क्या कर सकते") ->
                "आप मुझसे समय, तारीख पूछ सकते हैं या बोल सकते हैं: Calls खोलो, AI खोलो, Home खोलो, Settings खोलो।"
            words.contains("dialer") || words.contains("डायलर") || words.contains("नंबर मिलाने") ->
                "फोन डायलर खोल रहा हूँ।"
            words.contains("phone settings") || words.contains("फोन सेटिंग") ->
                "फोन की Android Settings खोल रहा हूँ।"
            words.contains("call") || words.contains("कॉल") ->
                "Calls स्क्रीन खोल रहा हूँ।"
            words.contains("setting") || words.contains("सेटिंग") ->
                "Settings स्क्रीन खोल रहा हूँ।"
            words.contains("home") || words.contains("होम") ->
                "Home स्क्रीन खोल रहा हूँ।"
            words.contains("ai") || words.contains("ए आई") ->
                "AI स्क्रीन खोल रहा हूँ।"
            else -> "मैंने सुना: $spoken। अभी मैं basic commands समझ सकता हूँ। और सुविधाएँ development में हैं।"
        }
    }

    override fun onDestroy() {
        speechEngine?.stop()
        speechEngine?.shutdown()
        speechEngine = null
        super.onDestroy()
    }

    private fun requestDialerRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                dialerRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
            }
        }
    }

    private fun requestScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                screeningLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
            }
        }
    }
}

@Composable
private fun ShadowApp(onEnableScreening: () -> Unit, onEnableDialer: () -> Unit, onStartVoice: () -> Unit, onEnableContactNames: () -> Unit, recognizedSpeech: String, voiceReply: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selected by remember { mutableStateOf("Home") }
    var blocked by remember { mutableStateOf(CallProtectionStore.blockedNumbers(context)) }
    var spamNumbers by remember { mutableStateOf(CallProtectionStore.reportedSpamNumbers(context)) }
    var number by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearAllDataDialog by remember { mutableStateOf(false) }
    var aiConsentEnabled by remember { mutableStateOf(context.getSharedPreferences("shadow_privacy", android.content.Context.MODE_PRIVATE).getBoolean("ai_data_consent", false)) }
    var privacyRefresh by remember { mutableIntStateOf(0) }
    val lastNumber = remember(refresh) { CallProtectionStore.lastIncoming(context) }
    val lastName = remember(refresh) { CallProtectionStore.lastIncomingName(context) }
    val lastBlocked = remember(refresh) { CallProtectionStore.lastCallWasBlocked(context) }
    val callHistory = remember(refresh) { CallProtectionStore.callHistory(context) }

    LaunchedEffect(recognizedSpeech) {
        val command = recognizedSpeech.lowercase(Locale.ROOT)
        selected = when {
            command.contains("कॉल") || command.contains("calls") -> "Calls"
            command.contains("सेटिंग") || command.contains("settings") -> "Settings"
            command.contains("होम") || command.contains("home") -> "Home"
            command.contains("ए आई") || command == "ai" || command.contains("open ai") -> "AI"
            else -> selected
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Violet,
        secondary = Cyan, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Night, bottomBar = {
            NavigationBar(containerColor = Panel) {
                listOf("Home", "Calls", "AI", "Settings").forEach { item ->
                    NavigationBarItem(
                        selected = selected == item,
                        onClick = { selected = item },
                        icon = {
                            Icon(when(item) {
                                "Calls" -> Icons.Default.History
                                "AI" -> Icons.Default.SmartToy
                                "Settings" -> Icons.Default.Settings
                                else -> Icons.Default.Call
                            }, contentDescription = item)
                        },
                        label = { Text(item) }
                    )
                }
            }
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (selected != "Settings") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("SHADOW", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                        Text("AI CALLERS", color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    }
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFF202640)) {
                        Text("BUILDING", Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = Cyan, fontSize = 11.sp)
                    }
                }

                Box(
                    Modifier.fillMaxWidth().height(165.dp)
                        .background(Brush.linearGradient(listOf(Color(0xFF30205D), Color(0xFF102B45))), RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("YOUR CALLS. YOUR CONTROL.", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text("Caller details and protection, managed on your device.", color = Color(0xFFD7D8EA), fontSize = 13.sp)
                        Text("LOCAL PRIVACY • NO NUMBER UPLOAD", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (selected == "Home") {
                Text("LIVE CALLER ID", color = Color(0xFFAEB5D0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Last incoming number", color = Cyan, fontWeight = FontWeight.Bold)
                        Text(if (lastNumber.isBlank()) "No incoming call captured yet" else lastNumber, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        if (lastNumber.isNotBlank()) {
                            Text(if (lastName.isBlank()) "Name not found in your contacts" else lastName, color = Cyan, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(onClick = onEnableContactNames) { Text("Enable contact name matching") }
                        if (lastNumber.isNotBlank()) {
                            Text(if (lastBlocked) "SHADOW blocked this number" else "Call was allowed", color = if (lastBlocked) Color(0xFFFF8A80) else Color(0xFF9BE7B0), fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { refresh++ }) { Text("Refresh call info") }
                        Text("Caller name lookup will be connected after a verified caller database is added.", color = Color(0xFFADB4CC), fontSize = 11.sp)
                    }
                }

                Text("CALL PROTECTION", color = Color(0xFFAEB5D0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                FeatureCard(Icons.Default.Security, "Android call screening", "Allow SHADOW to inspect incoming call numbers and apply your block list.", "Enable screening", onEnableScreening)

                Text("BLOCK LIST  •  ${blocked.size} NUMBERS", color = Color(0xFFAEB5D0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = number, onValueChange = { number = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Phone number to block") },
                            placeholder = { Text("+91XXXXXXXXXX") },
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                if (CallProtectionStore.addBlocked(context, number)) {
                                    blocked = CallProtectionStore.blockedNumbers(context)
                                    number = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add to block list") }
                        if (blocked.isEmpty()) {
                            Text("No blocked numbers yet.", color = Color(0xFFADB4CC), fontSize = 12.sp)
                        } else {
                            blocked.sorted().forEach { saved ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Block, contentDescription = null, tint = Color(0xFFFF8A80))
                                    Text(saved, Modifier.weight(1f).padding(start = 10.dp), color = Color.White)
                                    TextButton(onClick = {
                                        CallProtectionStore.removeBlocked(context, saved)
                                        blocked = CallProtectionStore.blockedNumbers(context)
                                    }) { Text("Remove") }
                                }
                            }
                        }
                    }
                }


                Text("SPAM REPORTS", color = Color(0xFFAEB5D0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Report a suspicious number. Reported numbers will be rejected automatically on this device.", color = Color(0xFFADB4CC), fontSize = 12.sp)
                        Button(
                            onClick = {
                                if (CallProtectionStore.reportSpam(context, number)) {
                                    spamNumbers = CallProtectionStore.reportedSpamNumbers(context)
                                    number = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = number.isNotBlank()
                        ) { Text("Report number as spam & block") }
                        if (spamNumbers.isEmpty()) {
                            Text("No spam reports yet.", color = Color(0xFFADB4CC), fontSize = 12.sp)
                        } else {
                            spamNumbers.sorted().forEach { saved ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFFFFB86B))
                                    Text(saved, Modifier.weight(1f).padding(start = 10.dp), color = Color.White)
                                    TextButton(onClick = {
                                        CallProtectionStore.removeSpamReport(context, saved)
                                        spamNumbers = CallProtectionStore.reportedSpamNumbers(context)
                                    }) { Text("Remove") }
                                }
                            }
                        }
                    }
                }

                }

                if (selected == "AI") {
                Text("SHADOW VOICE ASSISTANT", color = Color(0xFFAEB5D0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("NEW • SMART CONVERSATION", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Talk to SHADOW in Hindi or English. Type or use your microphone, hear spoken replies, and keep a local chat history.", color = Color(0xFFD7D8EA), fontSize = 13.sp)
                        Button(onClick = { context.startActivity(Intent(context, ConversationActivity::class.java)) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Open SHADOW Voice Brain")
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.SmartToy, contentDescription = null, tint = Cyan, modifier = Modifier.size(34.dp))
                        Text("Speak with SHADOW", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("You said: $recognizedSpeech", color = Color(0xFFD7D8EA), fontSize = 13.sp)
                        Text("SHADOW: $voiceReply", color = Cyan, fontSize = 13.sp)
                        Button(onClick = onStartVoice, modifier = Modifier.fillMaxWidth()) {
                            Text("Start voice assistant")
                        }
                        Text("Try saying: समय बताओ • आज की तारीख • Call 9876543210 • Message to Rahul saying Hello • मैसेज Rahul को नमस्ते • Calls खोलो • Dialer खोलो • Phone Settings खोलो • Help", color = Color(0xFFD7D8EA), fontSize = 12.sp, lineHeight = 18.sp)
                        Text("बोलें: Call 9876543210 या Message 9876543210 Hello। Contact name के लिए Contacts permission जरूरी है। SHADOW Dialer या SMS composer खोलेगा; कॉल/मैसेज भेजने से पहले आपको खुद पुष्टि करनी होगी।", color = Color(0xFFADB4CC), fontSize = 11.sp)
                    }
                }
                }

                if (selected == "Calls") {
                Text("RECENT CALL HISTORY  •  " + callHistory.size, color = Color(0xFFAEB5D0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Screened incoming calls", Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { refresh++ }) { Text("Refresh") }
                            TextButton(onClick = { showClearHistoryDialog = true }, enabled = callHistory.isNotEmpty()) { Text("Clear") }
                        }
                        if (callHistory.isEmpty()) {
                            Text("No screened calls recorded yet.", color = Color(0xFFADB4CC), fontSize = 12.sp)
                        } else {
                            callHistory.take(20).forEach { entry ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (entry.blocked) Icons.Default.Block else Icons.Default.Call,
                                        contentDescription = null,
                                        tint = if (entry.blocked) Color(0xFFFF8A80) else Color(0xFF9BE7B0)
                                    )
                                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                        Text(entry.displayName.ifBlank { entry.number.ifBlank { "Private / unavailable number" } }, color = Color.White, fontWeight = FontWeight.Medium)
                                        Text(entry.number, color = Color(0xFFD7D8EA), fontSize = 11.sp)
                                        Text(SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(entry.timestamp)), color = Color(0xFFADB4CC), fontSize = 11.sp)
                                    }
                                    Text(if (entry.blocked) "Blocked" else "Allowed", color = if (entry.blocked) Color(0xFFFF8A80) else Color(0xFF9BE7B0), fontSize = 11.sp)
                                }
                            }
                        }
                        Text("This history contains calls SHADOW screened, not every call on your phone.", color = Color(0xFFADB4CC), fontSize = 11.sp)
                    }
                }
                Text("Privacy: blocked numbers and call history stay on this phone. SHADOW does not record calls.", color = Color(0xFF929AB5), fontSize = 11.sp)
                }
                } else {
                    Text("SETTINGS", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("App preferences", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("SHADOW AI CALLERS", color = Cyan, fontWeight = FontWeight.Bold)
                            Text("Version 1.0 • Development build", color = Color(0xFFADB4CC), fontSize = 12.sp)
                            HorizontalDivider(color = Color(0xFF30364F))
                            Text("PRIVACY & PERMISSIONS", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("PRIVACY DASHBOARD", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Permission and privacy status on this device. Tap Refresh after changing Android permissions.", color = Color(0xFFD7D8EA), fontSize = 13.sp, lineHeight = 19.sp)
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101426)), shape = RoundedCornerShape(16.dp)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val contactsGranted = context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                                    val microphoneGranted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    val notificationsGranted = Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                    val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
                                    val screeningEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
                                    val dialerEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
                                    @Composable fun StatusLine(label: String, enabled: Boolean) {
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text(label, Modifier.weight(1f), color = Color.White, fontSize = 13.sp)
                                            Text(if (enabled) "Enabled" else "Not enabled", color = if (enabled) Color(0xFF9BE7B0) else Color(0xFFFFC078), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    StatusLine("Contacts permission", contactsGranted)
                                    StatusLine("Microphone permission", microphoneGranted)
                                    StatusLine("Notifications permission", notificationsGranted)
                                    StatusLine("Call screening role", screeningEnabled)
                                    StatusLine("Default dialer role", dialerEnabled)
                                    StatusLine("Cloud AI chat consent", aiConsentEnabled)
                                    HorizontalDivider(color = Color(0xFF30364F))
                                    Text("Stored on this phone • refresh ${privacyRefresh}", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Blocked numbers: ${CallProtectionStore.blockedNumbers(context).size}  •  Spam reports: ${CallProtectionStore.reportedSpamNumbers(context).size}\nScreened calls: ${CallProtectionStore.callHistory(context).size}  •  Notes: ${NoteStore.getAll(context).size}\nReminders: ${ReminderStore.all(context).size}  •  Receptionist transcripts: ${ReceptionistStore.conversations(context).size}", color = Color(0xFFD7D8EA), fontSize = 12.sp, lineHeight = 18.sp)
                                    OutlinedButton(onClick = { privacyRefresh++ }, modifier = Modifier.fillMaxWidth()) { Text("Refresh privacy status") }
                                    OutlinedButton(onClick = { showClearAllDataDialog = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8A80))) { Text("Clear all local SHADOW data") }
                                    OutlinedButton(onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_SUBJECT, "SHADOW AI CALLERS local data export")
                                            putExtra(Intent.EXTRA_TEXT, buildLocalDataExport(context))
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Export SHADOW data"))
                                    }, modifier = Modifier.fillMaxWidth()) { Text("Export my local data") }
                                    Text("Export creates a JSON copy using Android’s share sheet. Choose a trusted destination and keep the file private; it may contain phone numbers, notes and chat messages.", color = Color(0xFFFFC078), fontSize = 11.sp, lineHeight = 16.sp)
                                    Text("This deletes SHADOW's saved block/spam lists, screened-call history, notes, reminders, receptionist transcripts and AI chat history from this phone. It does not delete data already sent to Cloudflare or change Android permissions.", color = Color(0xFFFFC078), fontSize = 11.sp, lineHeight = 16.sp)
                                    OutlinedButton(onClick = {
                                        val settingsIntent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                                        context.startActivity(settingsIntent)
                                    }, modifier = Modifier.fillMaxWidth()) { Text("Open Android app permission settings") }
                                }
                            }
                            Text("• Contacts are read only after you grant permission.\n• Call screening works only when SHADOW is selected as the call-screening app.\n• Block list, spam reports and screened-call history are stored locally.\n• Cellular calls are not recorded. AI chat text is sent to Cloudflare Workers AI; voice input uses the Android speech-recognition service.", color = Color(0xFFD7D8EA), fontSize = 13.sp, lineHeight = 19.sp)
                            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/udaannewsnetwork-coder/-shadow-ai-callers/blob/main/docs/PRIVACY_POLICY.md"))) }, modifier = Modifier.fillMaxWidth()) { Text("Read Privacy Policy") }
                            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/udaannewsnetwork-coder/-shadow-ai-callers/blob/main/docs/TERMS_OF_USE.md"))) }, modifier = Modifier.fillMaxWidth()) { Text("Read Terms of Use") }
                            HorizontalDivider(color = Color(0xFF30364F))
                            Text("AI CHAT CONSENT", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(if (aiConsentEnabled) "Cloud AI chat permission is currently enabled. You can withdraw it here; SHADOW will ask again before sending a future message." else "Cloud AI chat permission is not enabled. SHADOW will ask before sending a message to Cloud AI.", color = Color(0xFFD7D8EA), fontSize = 13.sp, lineHeight = 19.sp)
                            OutlinedButton(onClick = {
                                context.getSharedPreferences("shadow_privacy", android.content.Context.MODE_PRIVATE).edit().putBoolean("ai_data_consent", false).apply()
                                aiConsentEnabled = false
                            }, modifier = Modifier.fillMaxWidth(), enabled = aiConsentEnabled) { Text("Withdraw Cloud AI chat consent") }
                            HorizontalDivider(color = Color(0xFF30364F))
                            Text("DATA MANAGEMENT", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Use the Calls section to review screened calls and clear the local history. Clearing history does not remove your block list or spam reports.", color = Color(0xFFD7D8EA), fontSize = 13.sp, lineHeight = 19.sp)
                            OutlinedButton(onClick = onEnableContactNames, modifier = Modifier.fillMaxWidth()) { Text("Manage contacts permission") }
                            OutlinedButton(onClick = onEnableScreening, modifier = Modifier.fillMaxWidth()) { Text("Manage call screening role") }
                            Button(onClick = { context.startActivity(Intent(context, ReceptionistActivity::class.java)) }, modifier = Modifier.fillMaxWidth()) { Text("Open AI Receptionist & Call Chats") }
                            OutlinedButton(onClick = { context.startActivity(Intent(context, NotesActivity::class.java)) }, modifier = Modifier.fillMaxWidth()) { Text("Open SHADOW Quick Notes") }
                            OutlinedButton(onClick = { context.startActivity(Intent(context, ReminderActivity::class.java)) }, modifier = Modifier.fillMaxWidth()) { Text("Open Smart Reminders & Alarm") }
                            OutlinedButton(onClick = onEnableDialer, modifier = Modifier.fillMaxWidth()) { Text("Enable SHADOW call controls (default dialer)") }
                            Text("Default dialer role is required for SHADOW to show incoming-call and answer/end controls.", color = Color(0xFFADB4CC), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
    if (showClearAllDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDataDialog = false },
            title = { Text("Delete all local SHADOW data?") },
            text = { Text("This permanently clears your SHADOW block list, spam reports, screened-call history, notes, reminders (and cancels their alarms), receptionist transcripts and AI chat history from this phone. Cloud AI consent will also be withdrawn. Android permissions and role settings will not change. Data already sent to Cloudflare or other services is not deleted by this action.") },
            confirmButton = {
                TextButton(onClick = {
                    CallProtectionStore.clearAll(context)
                    NoteStore.clear(context)
                    ReminderStore.clear(context)
                    ReceptionistStore.clear(context)
                    context.getSharedPreferences("shadow_voice_brain", android.content.Context.MODE_PRIVATE).edit().remove("messages").apply()
                    context.getSharedPreferences("shadow_privacy", android.content.Context.MODE_PRIVATE).edit().putBoolean("ai_data_consent", false).apply()
                    aiConsentEnabled = false
                    blocked = emptySet()
                    spamNumbers = emptySet()
                    refresh++
                    privacyRefresh++
                    showClearAllDataDialog = false
                }) { Text("Delete all local data", color = Color(0xFFFF8A80)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDataDialog = false }) { Text("Cancel") }
            }
        )
    }
    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear call history?") },
            text = { Text("This removes SHADOW’s locally saved screened-call history and last-call details. Your block list and spam reports will stay unchanged.") },
            confirmButton = {
                TextButton(onClick = {
                    CallProtectionStore.clearCallHistory(context)
                    showClearHistoryDialog = false
                    refresh++
                }) { Text("Clear history") }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel") }
            }
        )
    }

}


private fun buildLocalDataExport(context: Context): String {
    val blocked = JSONArray().apply { CallProtectionStore.blockedNumbers(context).sorted().forEach { put(it) } }
    val spam = JSONArray().apply { CallProtectionStore.reportedSpamNumbers(context).sorted().forEach { put(it) } }
    val calls = JSONArray().apply {
        CallProtectionStore.callHistory(context).forEach { call ->
            put(JSONObject().put("number", call.number).put("displayName", call.displayName)
                .put("timestamp", call.timestamp).put("blocked", call.blocked))
        }
    }
    val notes = JSONArray().apply {
        NoteStore.getAll(context).forEach { note ->
            put(JSONObject().put("id", note.id).put("text", note.text).put("createdAt", note.createdAt))
        }
    }
    val reminders = JSONArray().apply {
        ReminderStore.all(context).forEach { item ->
            put(JSONObject().put("id", item.id).put("title", item.title)
                .put("triggerAt", item.triggerAt).put("repeat", item.repeat))
        }
    }
    val receptionist = JSONArray().apply {
        ReceptionistStore.conversations(context).forEach { conversation ->
            val lines = JSONArray().apply {
                conversation.lines.forEach { line ->
                    put(JSONObject().put("speaker", line.speaker).put("text", line.text).put("timestamp", line.timestamp))
                }
            }
            put(JSONObject().put("id", conversation.id).put("caller", conversation.caller)
                .put("startedAt", conversation.startedAt).put("status", conversation.status).put("lines", lines))
        }
    }
    val chatRaw = context.getSharedPreferences("shadow_voice_brain", Context.MODE_PRIVATE)
        .getString("messages", "[]") ?: "[]"
    val chat = try { JSONArray(chatRaw) } catch (_: Exception) { JSONArray() }
    return JSONObject()
        .put("app", "SHADOW AI CALLERS")
        .put("exportedAt", System.currentTimeMillis())
        .put("formatVersion", 1)
        .put("blockedNumbers", blocked)
        .put("spamReports", spam)
        .put("screenedCalls", calls)
        .put("notes", notes)
        .put("reminders", reminders)
        .put("receptionistTranscripts", receptionist)
        .put("aiChatHistory", chat)
        .toString(2)
}

@Composable
private fun FeatureCard(icon: ImageVector, title: String, description: String, action: String, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Cyan, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold)
                Text(description, color = Color(0xFFADB4CC), fontSize = 12.sp, lineHeight = 17.sp)
                TextButton(onClick = onClick, contentPadding = PaddingValues(0.dp)) { Text(action, color = Violet) }
            }
        }
    }
}
