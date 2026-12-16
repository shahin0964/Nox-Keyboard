package com.nox.keyboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.UserDictionaryStore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartTypingScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    userDictStore: UserDictionaryStore,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var words by remember { mutableStateOf(userDictStore.getAllWords()) }
    var newWord by remember { mutableStateOf("") }
    var newShortcut by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Smart Typing & Dictionary", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrefSwitch("Show Suggestion Strip", "Display Bengali phonetic & English suggestions while typing", settings.showSuggestions) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SHOW_SUGGESTIONS, it) }
            }
            PrefSwitch("Auto-Capitalization", "Capitalize the first letter of English sentences", settings.autoCapitalize) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.AUTO_CAPITALIZE, it) }
            }
            PrefSwitch("Double-Space Period", "Double-tap spacebar to insert '.' or '।'", settings.doubleSpacePeriod) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.DOUBLE_SPACE_PERIOD, it) }
            }
            PrefSwitch("Next-Word Prediction", "Suggest likely next words offline", settings.nextWordPrediction) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.NEXT_WORD_PREDICTION, it) }
            }
            PrefSwitch("Learn Personal Words", "Remember your frequently used words locally (never in password fields)", settings.learnUserWords) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.LEARN_USER_WORDS, it) }
            }

            Spacer(Modifier.height(6.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Personal Dictionary & Shortcuts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = newWord,
                        onValueChange = { newWord = it },
                        label = { Text("Word or Phrase (e.g. আসসালামু আলাইকুম)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newShortcut,
                        onValueChange = { newShortcut = it },
                        label = { Text("Optional Shortcut (e.g. slm)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            if (newWord.isNotBlank()) {
                                userDictStore.saveWord(newWord, newShortcut)
                                newWord = ""
                                newShortcut = ""
                                words = userDictStore.getAllWords()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save to Dictionary")
                    }
                }
            }

            words.forEach { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.word, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            val meta = if (entry.shortcut.isNotBlank()) "Shortcut: ${entry.shortcut}" else "Used ${entry.frequency}x"
                            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            userDictStore.deleteWord(entry.word)
                            words = userDictStore.getAllWords()
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}
