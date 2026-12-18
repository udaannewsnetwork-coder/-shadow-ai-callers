package com.shadow.callers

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
import java.util.Date
import java.util.Locale

class NotesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Color(0xFF090B16),
                surface = Color(0xFF171B2D),
                primary = Color(0xFF8B5CF6),
                onSurface = Color.White
            )) {
                var draft by remember { mutableStateOf("") }
                val notes = remember { mutableStateListOf<ShadowNote>().apply { addAll(NoteStore.getAll(this@NotesActivity)) } }
                Scaffold(containerColor = Color(0xFF090B16)) { padding ->
                    Column(
                        Modifier.fillMaxSize().padding(padding).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("SHADOW QUICK NOTES", color = Color(0xFF38BDF8), fontSize = 12.sp)
                        Text("Your notes, stored privately on this phone.", color = Color.White, fontSize = 20.sp)
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Write a note") },
                            placeholder = { Text("Ideas, reminders, important details...") },
                            minLines = 3
                        )
                        Button(
                            onClick = {
                                if (NoteStore.add(this@NotesActivity, draft)) {
                                    draft = ""
                                    notes.clear()
                                    notes.addAll(NoteStore.getAll(this@NotesActivity))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = draft.isNotBlank()
                        ) { Text("Save note") }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("SAVED NOTES · ${notes.size}", color = Color(0xFF38BDF8))
                            TextButton(onClick = {
                                NoteStore.clear(this@NotesActivity)
                                notes.clear()
                            }, enabled = notes.isNotEmpty()) { Text("Clear all") }
                        }
                        if (notes.isEmpty()) {
                            Text("No notes saved yet.", color = Color(0xFFADB4CC))
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(notes, key = { it.id }) { note ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF171B2D)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                            Text(note.text, color = Color.White)
                                            Spacer(Modifier.height(8.dp))
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(
                                                    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(note.createdAt)),
                                                    color = Color(0xFFADB4CC), fontSize = 11.sp
                                                )
                                                TextButton(onClick = {
                                                    NoteStore.delete(this@NotesActivity, note.id)
                                                    notes.remove(note)
                                                }) { Text("Delete") }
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
