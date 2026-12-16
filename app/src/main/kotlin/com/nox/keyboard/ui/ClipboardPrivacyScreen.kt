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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.keyboard.BuildConfig
import com.nox.keyboard.data.ClipboardStore
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.UserDictionaryStore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipboardPrivacyScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    clipboardStore: ClipboardStore,
    userDictStore: UserDictionaryStore,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var statusBanner by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Clipboard, Privacy & About", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrefSwitch("Clipboard History", "Save recently copied text locally inside the keyboard", settings.clipboardEnabled) {
                scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.CLIPBOARD_ENABLED, it) }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Auto-Delete Unpinned Clips After", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "1h", 12 to "12h", 24 to "24h", 168 to "7d").forEach { (hours, label) ->
                            FilterChip(
                                selected = settings.clipboardRetentionHours == hours,
                                onClick = {
                                    scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CLIPBOARD_RETENTION_HOURS, hours) }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privacy Guarantee", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "• 100% offline typing engine — zero internet permission required.\n" +
                            "• Zero keystroke logging, zero third-party ad SDKs, zero trackers.\n" +
                            "• Password & PIN fields automatically disable suggestions and learning.\n" +
                            "• OTPs and credit card numbers are automatically excluded from clipboard history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboardStore.clearAll()
                                statusBanner = "Clipboard history cleared."
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear Clipboard")
                        }
                        OutlinedButton(
                            onClick = {
                                userDictStore.clearAll()
                                statusBanner = "Learned dictionary cleared."
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear Dictionary")
                        }
                    }
                    if (statusBanner.isNotBlank()) {
                        Text(statusBanner, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("About Nox Keyboard", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Package: com.nox.keyboard", style = MaterialTheme.typography.bodySmall)
                    Text("Version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodySmall)
                    Text("Engine: 100% Native Kotlin + Custom Canvas IME + Jetpack Compose", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
