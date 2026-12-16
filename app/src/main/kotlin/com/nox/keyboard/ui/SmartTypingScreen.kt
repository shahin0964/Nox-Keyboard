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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.UserDictionaryStore
import kotlinx.coroutines.launch

@Composable
fun SmartTypingScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    userDictStore: UserDictionaryStore,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val scope = rememberCoroutineScope()
    var words by remember { mutableStateOf(userDictStore.getAllWords()) }
    var newWord by remember { mutableStateOf("") }
    var newShortcut by remember { mutableStateOf("") }

    NoxSubScreenScaffold(
        title = "Smart Typing",
        subtitle = "Suggestions, predictions & dictionary",
        headerIcon = Icons.Rounded.AutoAwesome,
        onBack = onBack,
        activeTab = AppScreen.SMART_TYPING,
        onSelectTab = onNavigate
    ) {
        // Quick shortcut pills to Languages & Sound/Preferences
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NoxPillChip(
                label = "🌐 Languages",
                selected = false,
                onClick = { onNavigate(AppScreen.LANGUAGES) },
                modifier = Modifier.weight(1f)
            )
            NoxPillChip(
                label = "🎛 Height & Sound",
                selected = false,
                onClick = { onNavigate(AppScreen.PREFERENCES) },
                modifier = Modifier.weight(1f)
            )
        }

        NoxPillToggleCard(
            title = "Suggestion Strip",
            subtitle = "Show Bengali phonetic & English candidates",
            checked = settings.showSuggestions,
            gradientColors = NoxPalette.Lavender,
            badgeColor = Color(0xFFDAB6FC),
            iconTint = Color(0xFF7E22CE),
            icon = Icons.Rounded.Lightbulb,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SHOW_SUGGESTIONS, it) } }
        )

        NoxPillToggleCard(
            title = "Auto-Capitalization",
            subtitle = "Capitalize first letter of English sentences",
            checked = settings.autoCapitalize,
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFB3DBFF),
            iconTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.TextFields,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.AUTO_CAPITALIZE, it) } }
        )

        NoxPillToggleCard(
            title = "Double-Space Period",
            subtitle = "Double-tap Spacebar for '.' or '।'",
            checked = settings.doubleSpacePeriod,
            gradientColors = NoxPalette.Mint,
            badgeColor = Color(0xFFA7ECCB),
            iconTint = Color(0xFF15803D),
            icon = Icons.Rounded.SpaceBar,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.DOUBLE_SPACE_PERIOD, it) } }
        )

        NoxPillToggleCard(
            title = "Next-Word Prediction",
            subtitle = "Suggest likely next words 100% offline",
            checked = settings.nextWordPrediction,
            gradientColors = NoxPalette.Peach,
            badgeColor = Color(0xFFFFD0B0),
            iconTint = Color(0xFFEA580C),
            icon = Icons.Rounded.Spellcheck,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.NEXT_WORD_PREDICTION, it) } }
        )

        NoxPillToggleCard(
            title = "Learn Personal Words",
            subtitle = "Remember frequent words locally (never passwords)",
            checked = settings.learnUserWords,
            gradientColors = NoxPalette.Rose,
            badgeColor = Color(0xFFF9A8D4),
            iconTint = Color(0xFFBE185D),
            icon = Icons.Rounded.School,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.LEARN_USER_WORDS, it) } }
        )

        Spacer(Modifier.height(4.dp))
        NoxSectionTitle("Personal Dictionary & Shortcuts", Icons.Rounded.Book, Color(0xFF6D28D9))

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
                text = "Save to Personal Dictionary",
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
                            .background(Color.White.copy(alpha = 0.7f))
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
        Spacer(Modifier.height(6.dp))
    }
}
