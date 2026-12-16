package com.nox.keyboard.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.keyboard.data.NoxSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHomeScreen(
    settings: NoxSettings,
    imeEnabled: Boolean,
    imeSelected: Boolean,
    onOpenEnableSettings: () -> Unit,
    onOpenPicker: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    var showTestDialog by remember { mutableStateOf(false) }
    var testInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Nox Keyboard", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = { showTestDialog = true }) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = "Test Keyboard")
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact activation banner only if not yet enabled or selected
            if (!imeEnabled || !imeSelected) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (!imeEnabled) "Nox Keyboard is not enabled" else "Switch to Nox Keyboard",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (!imeEnabled) "Enable it in Android Settings to start typing." else "Select Nox Keyboard as your default input method.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { if (!imeEnabled) onOpenEnableSettings() else onOpenPicker() },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (!imeEnabled) "Enable" else "Switch")
                        }
                    }
                }
            }

            // Quick Test Box
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Quick Test (টাইপ করে দেখুন)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = testInput,
                        onValueChange = { testInput = it },
                        placeholder = { Text("Active: ${settings.activeLayout.displayName}") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            // Clean Ridmik-style Categorized Settings List
            SettingsMenuRow(
                icon = Icons.Rounded.Translate,
                title = "Languages & Layouts",
                subtitle = settings.enabledLayouts().joinToString(" • ") { it.spaceLabel },
                onClick = { onNavigate(AppScreen.LANGUAGES) }
            )

            SettingsMenuRow(
                icon = Icons.Rounded.Palette,
                title = "Theme Studio",
                subtitle = "Theme: ${settings.themeId.replaceFirstChar { it.uppercase() }} • Borders ${if (settings.keyBorders) "On" else "Off"}",
                onClick = { onNavigate(AppScreen.THEMES) }
            )

            SettingsMenuRow(
                icon = Icons.Rounded.Tune,
                title = "Preferences",
                subtitle = "Height ${settings.heightScalePercent}% • Number row, hints, sound & vibration",
                onClick = { onNavigate(AppScreen.PREFERENCES) }
            )

            SettingsMenuRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Smart Typing & Dictionary",
                subtitle = "Suggestions, auto-cap, double-space & personal dictionary",
                onClick = { onNavigate(AppScreen.SMART_TYPING) }
            )

            SettingsMenuRow(
                icon = Icons.Rounded.ContentPaste,
                title = "Clipboard, Privacy & About",
                subtitle = "Clipboard history, offline privacy guarantee & version info",
                onClick = { onNavigate(AppScreen.CLIPBOARD_PRIVACY) }
            )
        }
    }

    if (showTestDialog) {
        AlertDialog(
            onDismissRequest = { showTestDialog = false },
            title = { Text("Test Nox Keyboard") },
            text = {
                OutlinedTextField(
                    value = testInput,
                    onValueChange = { testInput = it },
                    placeholder = { Text("Type English or বাংলা here...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                TextButton(onClick = { showTestDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
