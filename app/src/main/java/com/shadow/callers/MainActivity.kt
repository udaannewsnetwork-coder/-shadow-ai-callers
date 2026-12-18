package com.shadow.callers

import android.app.role.RoleManager
import android.content.Context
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
    private val screeningLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ShadowApp(onEnableScreening = { requestScreeningRole() }) }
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
private fun ShadowApp(onEnableScreening: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selected by remember { mutableStateOf("Home") }
    var blocked by remember { mutableStateOf(CallProtectionStore.blockedNumbers(context)) }
    var spamNumbers by remember { mutableStateOf(CallProtectionStore.reportedSpamNumbers(context)) }
    var number by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    val lastNumber = remember(refresh) { CallProtectionStore.lastIncoming(context) }
    val lastBlocked = remember(refresh) { CallProtectionStore.lastCallWasBlocked(context) }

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

                Text("LIVE CALLER ID", color = Color(0xFFAEB5D0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Last incoming number", color = Cyan, fontWeight = FontWeight.Bold)
                        Text(if (lastNumber.isBlank()) "No incoming call captured yet" else lastNumber, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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

                FeatureCard(Icons.Default.History, "Call history", "Recent screening results are stored locally; full call-log integration is a later module.", "In development", {})
                FeatureCard(Icons.Default.SmartToy, "AI voice assistant", "Voice commands and assistant conversations will be added after caller protection modules.", "Next module", {})
                Text("Privacy: blocked numbers and the last screened number stay on this phone. SHADOW does not record calls.", color = Color(0xFF929AB5), fontSize = 11.sp)
            }
        }
    }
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
