package com.nox.keyboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.SpaceSwipeMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Preferences", fontWeight = FontWeight.Bold) },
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
            // Keyboard Height
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Keyboard Height: ${settings.heightScalePercent}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = settings.heightScalePercent.toFloat(),
                        onValueChange = { v ->
                            scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.HEIGHT_SCALE, v.toInt()) }
                        },
                        valueRange = 85f..125f,
                        steps = 7
                    )
                }
            }

            PrefSwitch("Number Row", "Always show 1–0 / ১–০ row above letters", settings.numberRow) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.NUMBER_ROW, it) }
            }
            PrefSwitch("Show Hint Labels", "Display secondary number & symbol hints in key corners", settings.showHintLabels) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SHOW_HINTS, it) }
            }
            PrefSwitch("Key Popup on Press", "Show enlarged character bubble while tapping keys", settings.keyPopup) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.KEY_POPUP, it) }
            }

            // Spacebar swipe behavior
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Spacebar Swipe Action", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpaceSwipeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.spaceSwipeMode == mode,
                                onClick = {
                                    scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.SPACE_SWIPE_MODE, mode.id) }
                                },
                                label = { Text(if (mode == SpaceSwipeMode.SWITCH_LANGUAGE) "Switch Language" else "Move Cursor") }
                            )
                        }
                    }
                }
            }

            // Vibration & Sound
            PrefSwitch("Haptic Vibration", "Vibrate gently on key press", settings.vibrationEnabled) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.VIBRATION_ENABLED, it) }
            }
            if (settings.vibrationEnabled) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Vibration Strength: ${settings.vibrationMs} ms", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = settings.vibrationMs.toFloat(),
                            onValueChange = { v ->
                                scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.VIBRATION_MS, v.toInt()) }
                            },
                            valueRange = 5f..45f
                        )
                    }
                }
            }

            PrefSwitch("Keypress Sound", "Play subtle click sound on key press", settings.soundEnabled) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SOUND_ENABLED, it) }
            }
            if (settings.soundEnabled) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Sound Volume: ${settings.soundVolumePercent}%", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = settings.soundVolumePercent.toFloat(),
                            onValueChange = { v ->
                                scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.SOUND_VOLUME, v.toInt()) }
                            },
                            valueRange = 10f..100f
                        )
                    }
                }
            }

            // Long-press delay
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Long-Press Delay: ${settings.longPressDelayMs} ms", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = settings.longPressDelayMs.toFloat(),
                        onValueChange = { v ->
                            scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.LONG_PRESS_DELAY, v.toInt()) }
                        },
                        valueRange = 180f..550f
                    )
                }
            }
        }
    }
}

@Composable
fun PrefSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
