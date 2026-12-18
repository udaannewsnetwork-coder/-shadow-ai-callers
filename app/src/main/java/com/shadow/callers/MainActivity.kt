package com.shadow.callers

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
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
        setContent {
            ShadowApp(
                onEnableScreening = { requestScreeningRole() }
            )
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
private fun ShadowApp(onEnableScreening: () -> Unit) {
    var selected by remember { mutableStateOf("Home") }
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
                            Icon(
                                when(item) {
                                    "Calls" -> Icons.Default.History
                                    "AI" -> Icons.Default.SmartToy
                                    "Settings" -> Icons.Default.Settings
                                    else -> Icons.Default.Call
                                }, contentDescription = item
                            )
                        },
                        label = { Text(item) }
                    )
                }
            }
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("SHADOW", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                        Text("AI CALLERS", color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    }
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFF202640)) {
                        Text("BETA  1.0", Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = Cyan, fontSize = 11.sp)
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(180.dp)
                        .background(Brush.linearGradient(listOf(Color(0xFF30205D), Color(0xFF102B45))), RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("YOUR CALLS. YOUR CONTROL.", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text("A smarter way to identify and manage incoming calls.", color = Color(0xFFD7D8EA), fontSize = 13.sp)
                        Surface(color = Violet, shape = RoundedCornerShape(12.dp)) {
                            Text("AI ASSISTANT • READY TO SET UP", Modifier.padding(horizontal = 12.dp, vertical = 9.dp), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text("CALL PROTECTION", color = Color(0xFFAEB5D0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                FeatureCard(Icons.Default.Security, "Call screening", "Enable Android's call screening role to let SHADOW inspect incoming call details.", "Enable", onEnableScreening)
                FeatureCard(Icons.Default.History, "Call history", "Call history and caller notes will appear here as these features are added.", "Coming soon", {})
                FeatureCard(Icons.Default.SmartToy, "AI call assistant", "AI conversation, Hindi voice replies and call summaries are planned for the next development phase.", "In development", {})
                Text("Privacy first: SHADOW does not record or transmit your calls in this starter version.", color = Color(0xFF929AB5), fontSize = 11.sp)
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
