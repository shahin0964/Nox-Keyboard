package com.nox.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.data.UserDictionaryStore

@Composable
fun WordMemoryScreen(
    userDictStore: UserDictionaryStore,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    var words by remember { mutableStateOf(userDictStore.getAllWords()) }
    var newWord by remember { mutableStateOf("") }
    var newShortcut by remember { mutableStateOf("") }

    NoxSubScreenScaffold(
        title = "Word Memory",
        subtitle = "Learned words & custom shortcuts",
        headerIcon = Icons.Rounded.Memory,
        onBack = onBack,
        activeTab = AppScreen.WORD_MEMORY,
        onSelectTab = onNavigate
    ) {
        NoxSectionTitle("Add Word or Shortcut", Icons.Rounded.Book, Color(0xFF6D28D9))

        NoxPastelCard(gradientColors = NoxPalette.SoftWhite) {
            OutlinedTextField(
                value = newWord,
                onValueChange = { newWord = it },
                label = { Text("Word or Phrase (e.g. আসসালামু আলাইকুম)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NoxPalette.AccentPurple,
                    unfocusedBorderColor = Color(0xFFCBD5E1)
                )
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = newShortcut,
                onValueChange = { newShortcut = it },
                label = { Text("Optional Shortcut (e.g. slm)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NoxPalette.AccentPurple,
                    unfocusedBorderColor = Color(0xFFCBD5E1)
                )
            )
            Spacer(Modifier.height(12.dp))
            NoxGradientPillButton(
                text = "Save to Word Memory",
                onClick = {
                    if (newWord.isNotBlank()) {
                        userDictStore.saveWord(newWord, newShortcut)
                        newWord = ""
                        newShortcut = ""
                        words = userDictStore.getAllWords()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NoxSectionTitle("Saved Words (${words.size})", Icons.Rounded.Memory, Color(0xFF1D4ED8))
            if (words.isNotEmpty()) {
                NoxPillChip(
                    label = "Clear All",
                    selected = false,
                    onClick = {
                        userDictStore.clearAll()
                        words = emptyList()
                    }
                )
            }
        }

        if (words.isEmpty()) {
            NoxPastelCard(gradientColors = NoxPalette.Sky) {
                Text(
                    text = "No words memorized yet. Words you type frequently or save above will appear here.",
                    color = NoxPalette.TextMuted,
                    fontSize = 13.sp
                )
            }
        } else {
            words.forEachIndexed { idx, entry ->
                val grad = when (idx % 4) {
                    0 -> NoxPalette.Lavender
                    1 -> NoxPalette.Sky
                    2 -> NoxPalette.Mint
                    else -> NoxPalette.Peach
                }
                NoxPastelCard(gradientColors = grad) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.word, color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            val meta = if (entry.shortcut.isNotBlank()) "Shortcut: ${entry.shortcut}" else "Used ${entry.frequency}×"
                            Text(meta, color = NoxPalette.TextMuted, fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.75f))
                                .clickable {
                                    userDictStore.deleteWord(entry.word)
                                    words = userDictStore.getAllWords()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}
