package com.shadow.callers

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ReminderActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initial = Calendar.getInstance().apply { add(Calendar.MINUTE, 5); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color(0xFF090B16), surface = Color(0xFF171B2D), primary = Color(0xFF8B5CF6), onSurface = Color.White)) {
                var title by remember { mutableStateOf("") }
                var selectedTime by remember { mutableLongStateOf(initial.timeInMillis) }
                var repeat by remember { mutableStateOf("ONCE") }
                var refresh by remember { mutableIntStateOf(0) }
                val reminders = remember(refresh) { ReminderStore.all(this@ReminderActivity) }
                val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
                val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
                Scaffold(containerColor = Color(0xFF090B16)) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("SHADOW SMART REMINDERS", color = Color(0xFF38BDF8), fontSize = 12.sp)
                        Text("Never miss an important task.", color = Color.White, fontSize = 21.sp)
                        OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Reminder title") }, placeholder = { Text("e.g. Study Chemistry") }, singleLine = true)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                val c = Calendar.getInstance().apply { timeInMillis = selectedTime }
                                DatePickerDialog(this@ReminderActivity, { _, y, m, d ->
                                    val next = Calendar.getInstance().apply { timeInMillis = selectedTime; set(Calendar.YEAR, y); set(Calendar.MONTH, m); set(Calendar.DAY_OF_MONTH, d) }
                                    selectedTime = next.timeInMillis
                                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                            }, modifier = Modifier.weight(1f)) { Text(dateFormat.format(Date(selectedTime))) }
                            OutlinedButton(onClick = {
                                val c = Calendar.getInstance().apply { timeInMillis = selectedTime }
                                TimePickerDialog(this@ReminderActivity, { _, h, m ->
                                    val next = Calendar.getInstance().apply { timeInMillis = selectedTime; set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0) }
                                    selectedTime = next.timeInMillis
                                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
                            }, modifier = Modifier.weight(1f)) { Text(timeFormat.format(Date(selectedTime))) }
                        }
                        Text("Repeat", color = Color(0xFFADB4CC))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ONCE" to "Once", "DAILY" to "Daily", "WEEKLY" to "Weekly").forEach { (value, label) ->
                                FilterChip(selected = repeat == value, onClick = { repeat = value }, label = { Text(label) })
                            }
                        }
                        Button(onClick = {
                            if (ReminderStore.add(this@ReminderActivity, title, selectedTime, repeat)) {
                                title = ""
                                refresh++
                            }
                        }, modifier = Modifier.fillMaxWidth(), enabled = title.isNotBlank() && selectedTime > System.currentTimeMillis()) { Text("Save reminder") }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("YOUR REMINDERS · ${reminders.size}", color = Color(0xFF38BDF8))
                            TextButton(onClick = { ReminderStore.clear(this@ReminderActivity); refresh++ }, enabled = reminders.isNotEmpty()) { Text("Clear all") }
                        }
                        if (reminders.isEmpty()) Text("No reminders yet.", color = Color(0xFFADB4CC))
                        else LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            items(reminders, key = { it.id }) { item ->
                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF171B2D)), shape = RoundedCornerShape(14.dp)) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) {
                                            Text(item.title, color = Color.White)
                                            Text("${dateFormat.format(Date(item.triggerAt))} • ${timeFormat.format(Date(item.triggerAt))} • ${item.repeat.lowercase().replaceFirstChar { it.uppercase() }}", color = Color(0xFFADB4CC), fontSize = 11.sp)
                                        }
                                        TextButton(onClick = { ReminderStore.delete(this@ReminderActivity, item.id); refresh++ }) { Text("Delete") }
                                    }
                                }
                            }
                        }
                        Text("Notifications must be allowed in Android settings. Reminders use Android's inexact alarm scheduler, so delivery can be a little late in battery-saving mode.", color = Color(0xFFADB4CC), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
