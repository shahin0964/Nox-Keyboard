package com.nox.keyboard.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.BuildConfig
import com.nox.keyboard.data.ClipboardStore
import com.nox.keyboard.data.NoxBackupManager
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.UserDictionaryStore
import com.nox.keyboard.engine.ScreenshotHelper
import kotlinx.coroutines.launch

/**
 * Clean Settings Hub — every category is a separate clickable pastel pill row
 * that opens its own dedicated inner settings page.
 */
@Composable
fun SettingsHubScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showRedeem by remember { mutableStateOf(false) }
    var redeemInput by remember { mutableStateOf("") }
    var redeemStatus by remember { mutableStateOf("") }
    var redeemBusy by remember { mutableStateOf(false) }
    var proLabel by remember { mutableStateOf(com.nox.keyboard.data.CloudThemeRepository.getProPlanLabel(context)) }
    NoxSubScreenScaffold(
        title = "Settings",
        subtitle = "Tap any option to configure",
        headerIcon = Icons.Rounded.Settings,
        onBack = onBack,
        activeTab = AppScreen.SETTINGS,
        onSelectTab = onNavigate
    ) {
        NoxNavPillRow(
            title = "Redeem Promo Code",
            subtitle = if (proLabel == "Free") "Have a Nox Pro code? Tap to unlock all Pro themes" else "Active plan: $proLabel",
            gradientColors = NoxPalette.Peach,
            badgeColor = Color(0xFFFDE68A),
            iconTint = Color(0xFFB45309),
            icon = Icons.Rounded.Redeem,
            onClick = {
                redeemInput = ""
                redeemStatus = ""
                showRedeem = true
            }
        )

        NoxPillToggleCard(
            title = "Senior Mode (মুরুব্বিদের জন্য)",
            subtitle = if (settings.seniorMode) "ON — big keys, big letters, high contrast" else "OFF — tap to turn on big, easy-to-read keys",
            checked = settings.seniorMode,
            gradientColors = NoxPalette.Peach,
            badgeColor = Color(0xFFFDE68A),
            iconTint = Color(0xFFB45309),
            icon = Icons.Rounded.Elderly,
            onCheckedChange = { on ->
                scope.launch { prefsRepoForHub(context).updateBoolean(NoxPreferencesRepository.Keys.SENIOR_MODE, on) }
            }
        )

        NoxNavPillRow(
            title = "Pro Tools",
            subtitle = "Incognito, emoji & grammar help, Bangla converter, split, arrows, effects",
            gradientColors = NoxPalette.Lavender,
            badgeColor = Color(0xFFDAB6FC),
            iconTint = Color(0xFF7E22CE),
            icon = Icons.Rounded.AutoAwesome,
            onClick = { onNavigate(AppScreen.PRO_TOOLS) }
        )

        NoxNavPillRow(
            title = "Quick Phrases",
            subtitle = "Saved texts you send often",
            gradientColors = NoxPalette.Mint,
            badgeColor = Color(0xFFA7ECCB),
            iconTint = Color(0xFF15803D),
            icon = Icons.Rounded.ContentPaste,
            onClick = { onNavigate(AppScreen.QUICK_PHRASES) }
        )

        NoxNavPillRow(
            title = "Typing Stats",
            subtitle = "Speed, streak & words typed",
            gradientColors = NoxPalette.Rose,
            badgeColor = Color(0xFFF9A8D4),
            iconTint = Color(0xFFBE185D),
            icon = Icons.Rounded.BarChart,
            onClick = { onNavigate(AppScreen.TYPING_STATS) }
        )

        NoxNavPillRow(
            title = "Languages & Layouts",
            subtitle = settings.enabledLayouts().joinToString(" • ") { it.spaceLabel },
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFB3DBFF),
            iconTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.Translate,
            onClick = { onNavigate(AppScreen.LANGUAGES) }
        )

        NoxNavPillRow(
            title = "Smart Typing & Dictionary",
            subtitle = "Suggestions, auto-cap, predictions & personal words",
            gradientColors = NoxPalette.Lavender,
            badgeColor = Color(0xFFDAB6FC),
            iconTint = Color(0xFF7E22CE),
            icon = Icons.Rounded.AutoAwesome,
            onClick = { onNavigate(AppScreen.SMART_TYPING) }
        )

        NoxNavPillRow(
            title = "Clipboard",
            subtitle = if (settings.clipboardEnabled) "History On • Auto-delete ${settings.clipboardRetentionHours}h" else "Clipboard history disabled",
            gradientColors = NoxPalette.Mint,
            badgeColor = Color(0xFFA7ECCB),
            iconTint = Color(0xFF15803D),
            icon = Icons.Rounded.ContentPaste,
            onClick = { onNavigate(AppScreen.CLIPBOARD_SETTINGS) }
        )

        NoxNavPillRow(
            title = "Sound & Vibration",
            subtitle = "Haptic strength, keypress sound & long-press delay",
            gradientColors = NoxPalette.Peach,
            badgeColor = Color(0xFFFFD0B0),
            iconTint = Color(0xFFEA580C),
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            onClick = { onNavigate(AppScreen.PREFERENCES) }
        )

        NoxNavPillRow(
            title = "Privacy & Security",
            subtitle = "100% offline guarantee & clear local data",
            gradientColors = NoxPalette.Rose,
            badgeColor = Color(0xFFF9A8D4),
            iconTint = Color(0xFFBE185D),
            icon = Icons.Rounded.Shield,
            onClick = { onNavigate(AppScreen.PRIVACY) }
        )

        val crashCount = remember { com.nox.keyboard.diag.NoxCrashReporter.fatalCount(context) }
        NoxNavPillRow(
            title = "Crash Reports",
            subtitle = if (crashCount > 0) "$crashCount crash(es) saved — tap to copy & share" else "No crashes recorded",
            gradientColors = NoxPalette.Rose,
            badgeColor = Color(0xFFFDA4AF),
            iconTint = Color(0xFFBE185D),
            icon = Icons.Rounded.BugReport,
            onClick = { onNavigate(AppScreen.CRASH_REPORTS) }
        )

        NoxNavPillRow(
            title = "About Nox Keyboard",
            subtitle = "Version ${BuildConfig.VERSION_NAME} • com.nox.keyboard",
            gradientColors = NoxPalette.SoftWhite,
            badgeColor = Color(0xFFE0E7FF),
            iconTint = Color(0xFF4F46E5),
            icon = Icons.Rounded.Info,
            onClick = { onNavigate(AppScreen.ABOUT) }
        )

        Spacer(Modifier.height(6.dp))
    }

    if (showRedeem) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { if (!redeemBusy) showRedeem = false },
            title = { Text("Redeem Promo Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter your Nox Pro promo code. All Pro themes unlock on this phone right away.",
                        fontSize = 13.sp
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = redeemInput,
                        onValueChange = { redeemInput = it.uppercase().take(40) },
                        singleLine = true,
                        enabled = !redeemBusy,
                        label = { Text("Promo code (e.g. NOX-PRO-XXXX)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (redeemStatus.isNotBlank()) {
                        Text(redeemStatus, color = Color(0xFF0EA5E9), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    enabled = !redeemBusy && redeemInput.isNotBlank(),
                    onClick = {
                        redeemBusy = true
                        redeemStatus = "Checking code…"
                        scope.launch {
                            com.nox.keyboard.data.CloudThemeRepository.redeemProCode(context, redeemInput)
                                .onSuccess { msg ->
                                    proLabel = com.nox.keyboard.data.CloudThemeRepository.getProPlanLabel(context)
                                    redeemStatus = msg
                                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                    showRedeem = false
                                }
                                .onFailure { err -> redeemStatus = err.message ?: "Invalid code" }
                            redeemBusy = false
                        }
                    }
                ) { Text("Redeem") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    enabled = !redeemBusy,
                    onClick = { showRedeem = false }
                ) { Text("Cancel") }
            }
        )
    }
}

private fun prefsRepoForHub(context: android.content.Context): NoxPreferencesRepository =
    NoxPreferencesRepository(context.applicationContext)

@Composable
fun ClipboardSettingsScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    clipboardStore: ClipboardStore,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf("") }
    var hasMediaPerm by remember { mutableStateOf(ScreenshotHelper.hasMediaPermission(context)) }

    val mediaPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMediaPerm = granted
        scope.launch {
            prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.CLIPBOARD_SCREENSHOTS, granted)
        }
    }

    NoxSubScreenScaffold(
        title = "Clipboard",
        subtitle = "Local clipboard history & retention",
        headerIcon = Icons.Rounded.ContentPaste,
        onBack = onBack,
        activeTab = AppScreen.CLIPBOARD_SETTINGS,
        onSelectTab = onNavigate
    ) {
        NoxPillToggleCard(
            title = "Clipboard History",
            subtitle = "Save recently copied text, links, codes & images locally",
            checked = settings.clipboardEnabled,
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFB3DBFF),
            iconTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.ContentPaste,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.CLIPBOARD_ENABLED, it) } }
        )

        NoxPillToggleCard(
            title = "Save Recent Screenshots",
            subtitle = if (settings.clipboardScreenshots && hasMediaPerm) {
                "Auto-shows recent screenshots in suggestion bar & clipboard"
            } else {
                "Allow Photos/Media permission to show recent screenshots like Gboard"
            },
            checked = settings.clipboardScreenshots && hasMediaPerm,
            gradientColors = NoxPalette.Mint,
            badgeColor = Color(0xFFA7ECCB),
            iconTint = Color(0xFF15803D),
            icon = Icons.Rounded.Image,
            onCheckedChange = { enable ->
                if (enable) {
                    if (ScreenshotHelper.hasMediaPermission(context)) {
                        hasMediaPerm = true
                        scope.launch {
                            prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.CLIPBOARD_SCREENSHOTS, true)
                        }
                    } else {
                        mediaPermLauncher.launch(ScreenshotHelper.requiredPermission())
                    }
                } else {
                    scope.launch {
                        prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.CLIPBOARD_SCREENSHOTS, false)
                    }
                }
            }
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

        NoxPastelCard(gradientColors = NoxPalette.Peach) {
            Text("Manage Saved Clips", color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Pinned items stay safe until you unpin or clear all clips.",
                color = NoxPalette.TextMuted,
                fontSize = 12.5.sp
            )
            Spacer(Modifier.height(12.dp))
            NoxGradientPillButton(
                text = "Clear All Clipboard History",
                onClick = {
                    clipboardStore.clearAll()
                    notice = "Clipboard history cleared."
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (notice.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(notice, color = NoxPalette.AccentPurple, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PrivacyScreen(
    settings: NoxSettings,
    clipboardStore: ClipboardStore,
    userDictStore: UserDictionaryStore,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val context = LocalContext.current
    var statusBanner by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            NoxBackupManager.exportToUri(context, uri, userDictStore, clipboardStore, settings)
                .onSuccess { count -> statusBanner = "Backup exported ($count items saved locally)." }
                .onFailure { statusBanner = "Backup export failed." }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            NoxBackupManager.importFromUri(context, uri, userDictStore, clipboardStore)
                .onSuccess { summary ->
                    statusBanner = "Restored ${summary.wordsRestored} words & ${summary.clipsRestored} pinned clips."
                }
                .onFailure { statusBanner = "Could not restore backup file." }
        }
    }

    NoxSubScreenScaffold(
        title = "Privacy & Security",
        subtitle = "100% offline local-first protection",
        headerIcon = Icons.Rounded.Shield,
        onBack = onBack,
        activeTab = AppScreen.PRIVACY,
        onSelectTab = onNavigate
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x446D28D9), spotColor = Color(0x446D28D9))
                .clip(RoundedCornerShape(22.dp))
                .background(NoxPalette.ProBannerGradient)
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Privacy Guarantee", color = Color(0xFF67E8F9), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                listOf(
                    "100% offline typing engine — internet used ONLY for Translate & GIFs",
                    "Zero keystroke logging, zero ad SDKs, zero trackers",
                    "Password & PIN fields disable suggestions & learning",
                    "All clipboard, word memory & backups stay 100% on your device"
                ).forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF67E8F9),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(line, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        NoxPastelCard(gradientColors = NoxPalette.Mint) {
            Text("Local Backup & Restore", color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Export or restore your Word Memory, Pinned Clipboard & Theme colors as a local JSON file.",
                color = NoxPalette.TextMuted,
                fontSize = 12.5.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NoxPillChip(
                    label = "Export Backup",
                    selected = true,
                    onClick = { exportLauncher.launch("nox-keyboard-backup.json") },
                    modifier = Modifier.weight(1f)
                )
                NoxPillChip(
                    label = "Restore Backup",
                    selected = false,
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        NoxPastelCard(gradientColors = NoxPalette.Rose) {
            Text("Clear Personal Data", color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("Remove locally saved clipboard items or learned words anytime.", color = NoxPalette.TextMuted, fontSize = 12.5.sp)
            Spacer(Modifier.height(12.dp))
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
                        com.nox.keyboard.engine.BanglishLearner.clearAll()
                        statusBanner = "Learned words & Banglish picks cleared."
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (statusBanner.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(statusBanner, color = NoxPalette.AccentPurple, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    NoxSubScreenScaffold(
        title = "About Nox Keyboard",
        subtitle = "App identity & engine details",
        headerIcon = Icons.Rounded.Info,
        onBack = onBack,
        activeTab = AppScreen.ABOUT,
        onSelectTab = onNavigate
    ) {
        NoxPastelCard(gradientColors = NoxPalette.Mint) {
            Text("Nox Keyboard", color = NoxPalette.TextDark, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            Text("Smart • Fast • Beautiful Bangla & English Keyboard", color = NoxPalette.TextMuted, fontSize = 13.sp)
        }

        NoxPastelCard(gradientColors = NoxPalette.Sky) {
            Text("Application Details", color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Package Name: com.nox.keyboard", color = NoxPalette.TextDark, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text("Version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})", color = NoxPalette.TextMuted, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text("Layouts: English QWERTY, Avro Phonetic, Probhat, Jatiyo", color = NoxPalette.TextMuted, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text("Engine: 100% Native Kotlin + Custom Canvas IME + Jetpack Compose", color = NoxPalette.TextMuted, fontSize = 13.sp)
        }
    }
}
