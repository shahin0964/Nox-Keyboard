package com.nox.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.BuildConfig
import com.nox.keyboard.data.ClipboardStore
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.UserDictionaryStore
import kotlinx.coroutines.launch

@Composable
fun ClipboardPrivacyScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    clipboardStore: ClipboardStore,
    userDictStore: UserDictionaryStore,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val scope = rememberCoroutineScope()
    var statusBanner by remember { mutableStateOf("") }

    NoxSubScreenScaffold(
        title = "Settings & Privacy",
        subtitle = "Clipboard, offline security & app info",
        headerIcon = Icons.Rounded.Settings,
        onBack = onBack,
        activeTab = AppScreen.CLIPBOARD_PRIVACY,
        onSelectTab = onNavigate
    ) {
        NoxPillToggleCard(
            title = "Clipboard History",
            subtitle = "Save recently copied text locally inside keyboard",
            checked = settings.clipboardEnabled,
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFB3DBFF),
            iconTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.ContentPaste,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.CLIPBOARD_ENABLED, it) } }
        )

        NoxPastelCard(gradientColors = NoxPalette.Lavender) {
            NoxSectionTitle("Auto-Delete Unpinned Clips", Icons.Rounded.Schedule, Color(0xFF7E22CE))
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "1h", 12 to "12h", 24 to "24h", 168 to "7d").forEach { (hours, label) ->
                    NoxPillChip(
                        label = label,
                        selected = settings.clipboardRetentionHours == hours,
                        onClick = {
                            scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CLIPBOARD_RETENTION_HOURS, hours) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Glowing Indigo-Purple Privacy Guarantee Card
        NoxSectionTitle("Privacy Guarantee", Icons.Rounded.Shield, Color(0xFF6D28D9))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x446D28D9), spotColor = Color(0x446D28D9))
                .clip(RoundedCornerShape(22.dp))
                .background(NoxPalette.ProBannerGradient)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "100% offline typing engine — zero internet permission",
                    "Zero keystroke logging, zero ad SDKs, zero trackers",
                    "Password & PIN fields disable suggestions & learning",
                    "OTPs & card numbers excluded from clipboard history"
                ).forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF67E8F9),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(line, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NoxPillChip(
                        label = "Clear Clipboard",
                        selected = false,
                        onClick = {
                            clipboardStore.clearAll()
                            statusBanner = "Clipboard history cleared."
                        },
                        modifier = Modifier.weight(1f)
                    )
                    NoxPillChip(
                        label = "Clear Dictionary",
                        selected = false,
                        onClick = {
                            userDictStore.clearAll()
                            statusBanner = "Learned dictionary cleared."
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (statusBanner.isNotBlank()) {
                    Text(statusBanner, color = Color(0xFFFDE047), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // About Pill Card
        NoxSectionTitle("About Nox Keyboard", Icons.Rounded.Info, Color(0xFF0F766E))
        NoxPastelCard(gradientColors = NoxPalette.Mint) {
            Text("Nox Keyboard", color = NoxPalette.TextDark, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text("Package: com.nox.keyboard", color = NoxPalette.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text("Version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})", color = NoxPalette.TextMuted, fontSize = 13.sp)
            Text("Engine: 100% Native Kotlin + Custom Canvas IME", color = NoxPalette.TextMuted, fontSize = 12.5.sp)
        }
        Spacer(Modifier.height(6.dp))
    }
}
