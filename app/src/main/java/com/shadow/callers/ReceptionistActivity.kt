package com.shadow.callers

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReceptionistActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Color(0xFF090B16),
                surface = Color(0xFF171B2D),
                primary = Color(0xFF8B5CF6),
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                val context = this
                var refresh by remember { mutableStateOf(0) }
                var selectedId by remember { mutableStateOf<String?>(null) }
                val conversations = remember(refresh) { ReceptionistStore.conversations(context) }
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF090B16)) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("SHADOW AI RECEPTIONIST", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text("Call inbox & conversation transcripts", color = Color(0xFF38BDF8))
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF171B2D))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("Connection status: Not connected", color = Color(0xFFFFC078))
                                Text("JIO SIM FORWARDING SETUP", color = Color(0xFF38BDF8), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "1. First obtain an Indian 10-digit Exotel virtual number and activate its AI voicebot routing.\n2. Open MyJio → Profile → Mobile Settings → Service Settings → Call Forwarding → Voice.\n3. Choose When Unanswered, When Busy, When Unreachable, or Always Forward.\n4. Complete SIM verification and enter the Exotel number.\n5. Confirm the setting in MyJio.",
                                    color = Color(0xFFD7D8EA),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Jio says forwarding is free with an active plan. It does not support forwarding to international numbers, BSNL numbers, or your own Jio number. You can disable forwarding later in MyJio.",
                                    color = Color(0xFFADB4CC),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedButton(
                                    onClick = {
                                        val intent = android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://www.jio.com/help/faq/mobile/services/hd-voice/how-can-i-activate-call-forwarding-service/")
                                        )
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Open official Jio forwarding instructions") }
                                Text(
                                    "SIM forwarding and a VoIP/SIP provider must be configured before SHADOW can answer callers. No call audio is being captured yet.",
                                    color = Color(0xFFD7D8EA),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Only transcript text received from the connected voice service will appear below. Callers must be informed when their conversation is processed.",
                                    color = Color(0xFFADB4CC),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { refresh++ }) { Text("Refresh") }
                            OutlinedButton(onClick = {
                                ReceptionistStore.clear(context)
                                selectedId = null
                                refresh++
                            }) { Text("Clear transcripts") }
                        }
                        if (conversations.isEmpty()) {
                            Text("No receptionist conversations yet.", color = Color(0xFFADB4CC))
                            Text("When the telephony and AI backend is connected, each call and its verified transcript will be saved here.", color = Color(0xFFADB4CC))
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(conversations, key = { it.id }) { conversation ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            selectedId = if (selectedId == conversation.id) null else conversation.id
                                        },
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF171B2D))
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Text(conversation.caller.ifBlank { "Unknown caller" }, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(conversation.startedAt)),
                                                color = Color(0xFFADB4CC),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text("Status: ${conversation.status} • ${conversation.lines.size} transcript lines", color = Color(0xFF38BDF8))
                                            if (selectedId == conversation.id) {
                                                conversation.lines.forEach { line ->
                                                    Text(
                                                        "${line.speaker}: ${line.text}",
                                                        color = if (line.speaker.equals("SHADOW", true)) Color(0xFF8BDCF7) else Color.White
                                                    )
                                                }
                                            } else {
                                                Text("Tap to view conversation", color = Color(0xFFADB4CC), style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
