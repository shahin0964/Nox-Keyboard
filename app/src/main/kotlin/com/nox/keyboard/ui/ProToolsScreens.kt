package com.nox.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.QuickPhraseStore
import com.nox.keyboard.data.TypingStatsStore
import kotlinx.coroutines.launch

// ============================================================================================
// Pro Tools (v1.2.0): every new switch in one place
// ============================================================================================

@Composable
fun ProToolsScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val scope = rememberCoroutineScope()
    fun setBool(key: androidx.datastore.preferences.core.Preferences.Key<Boolean>, v: Boolean) {
        scope.launch { prefsRepo.updateBoolean(key, v) }
    }
    fun setStr(key: androidx.datastore.preferences.core.Preferences.Key<String>, v: String) {
        scope.launch { prefsRepo.updateString(key, v) }
    }

    NoxSubScreenScaffold(
        title = "Pro Tools",
        subtitle = "Smart typing, privacy & fun extras",
        headerIcon = Icons.Rounded.AutoAwesome,
        onBack = onBack,
        activeTab = AppScreen.PRO_TOOLS,
        onSelectTab = onNavigate
    ) {
        // ---------- Senior mode ----------
        NoxSectionTitle("Senior Mode (মুরুব্বিদের জন্য)", Icons.Rounded.Elderly, Color(0xFFF59E0B))
        NoxPillToggleCard(
            title = "Senior Mode",
            subtitle = if (settings.seniorMode) "ON — bigger keys & bigger letters" else "OFF — turn on for bigger, easier keys",
            checked = settings.seniorMode,
            gradientColors = NoxPalette.Peach,
            badgeColor = Color(0xFFFDE68A),
            iconTint = Color(0xFFB45309),
            icon = Icons.Rounded.Elderly,
            onCheckedChange = { setBool(NoxPreferencesRepository.Keys.SENIOR_MODE, it) }
        )
        if (settings.seniorMode) {
            NoxPillToggleCard(
                title = "High-contrast colours",
                subtitle = "Black keyboard, white letters, yellow Enter — easiest to read",
                checked = settings.seniorHighContrast,
                gradientColors = NoxPalette.Peach,
                badgeColor = Color(0xFFFDE68A),
                iconTint = Color(0xFFB45309),
                icon = Icons.Rounded.Contrast,
                onCheckedChange = { setBool(NoxPreferencesRepository.Keys.SENIOR_HIGH_CONTRAST, it) }
            )
        }

        // ---------- Privacy ----------
        NoxSectionTitle("Privacy", Icons.Rounded.Lock, Color(0xFF22D3EE))
        NoxPillToggleCard(
            title = "Incognito Mode 🕶",
            subtitle = "Learns no words, saves no clipboard, counts no stats. Also in the keyboard menu.",
            checked = settings.incognito,
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFB3DBFF),
            iconTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.VisibilityOff,
            onCheckedChange = { setBool(NoxPreferencesRepository.Keys.INCOGNITO, it) }
        )

        // ---------- Smart typing ----------
        NoxSectionTitle("Smart Typing", Icons.Rounded.Spellcheck, Color(0xFFA78BFA))
        NoxPillToggleCard(
            title = "Emoji suggestions",
            subtitle = "Type “love”, “hasi”, “ঈদ” → emoji appears in the suggestion bar",
            checked = settings.emojiSuggestions,
            gradientColors = NoxPalette.Lavender,
            badgeColor = Color(0xFFDAB6FC),
            iconTint = Color(0xFF7E22CE),
            icon = Icons.Rounded.EmojiEmotions,
            onCheckedChange = { setBool(NoxPreferencesRepository.Keys.EMOJI_SUGGESTIONS, it) }
        )
        NoxPillToggleCard(
            title = "English spelling & grammar",
            subtitle = "dont → don't, teh → the, i → I, “a apple” → “an apple”. Backspace undoes a fix.",
            checked = settings.grammarCheck,
            gradientColors = NoxPalette.Lavender,
            badgeColor = Color(0xFFDAB6FC),
            iconTint = Color(0xFF7E22CE),
            icon = Icons.Rounded.Spellcheck,
            onCheckedChange = { setBool(NoxPreferencesRepository.Keys.GRAMMAR_CHECK, it) }
        )
        NoxPillToggleCard(
            title = "Bangla date & number converter",
            subtitle = "21 → ২১, December → ডিসেম্বর, type “date” or “tarikh” → today's date",
            checked = settings.banglaConverter,
            gradientColors = NoxPalette.Mint,
            badgeColor = Color(0xFFA7ECCB),
            iconTint = Color(0xFF15803D),
            icon = Icons.Rounded.Language,
            onCheckedChange = { setBool(NoxPreferencesRepository.Keys.BANGLA_CONVERTER, it) }
        )
        NoxPillToggleCard(
            title = "Text shortcuts",
            subtitle = "Save “eml” → your email in Word Memory; typing it shows the full text",
            checked = settings.shortcutsEnabled,
            gradientColors = NoxPalette.Mint,
            badgeColor = Color(0xFFA7ECCB),
            iconTint = Color(0xFF15803D),
            icon = Icons.Rounded.TextFields,
            onCheckedChange = { setBool(NoxPreferencesRepository.Keys.SHORTCUTS_ENABLED, it) }
        )
        NoxNavPillRow(
            title = "Manage shortcuts",
            subtitle = "Add e.g. eml → you@gmail.com, addr → your address",
            gradientColors = NoxPalette.SoftWhite,
            badgeColor = Color(0xFFE0E7FF),
            iconTint = Color(0xFF4F46E5),
            icon = Icons.Rounded.TextFields,
            onClick = { onNavigate(AppScreen.WORD_MEMORY) }
        )
        NoxNavPillRow(
            title = "Quick Phrases",
            subtitle = "Saved texts you send often — one tap from the keyboard menu",
            gradientColors = NoxPalette.SoftWhite,
            badgeColor = Color(0xFFE0E7FF),
            iconTint = Color(0xFF4F46E5),
            icon = Icons.Rounded.QuestionAnswer,
            onClick = { onNavigate(AppScreen.QUICK_PHRASES) }
        )

        // ---------- Layout ----------
        NoxSectionTitle("Keyboard Layout", Icons.Rounded.Keyboard, Color(0xFF60A5FA))
        NoxPillToggleCard(
            title = "Arrow key row",
            subtitle = "⇤ ← ↑ ↓ → ⇥ above the space bar — move the cursor exactly",
            checked = settings.arrowRow,
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFB3DBFF),
            iconTint = Color(0xFF1D4ED8),
            badgeText = "←→",
            onCheckedChange = { setBool(NoxPreferencesRepository.Keys.ARROW_ROW, it) }
        )
        ChoiceCard(
            title = "Split keyboard",
            subtitle = "Two halves for two thumbs — great on tablets, foldables & landscape",
            options = listOf("off" to "Off", "auto" to "Auto (tablet/landscape)", "on" to "Always"),
            selected = settings.splitMode,
            onSelect = { setStr(NoxPreferencesRepository.Keys.SPLIT_MODE, it) }
        )

        // ---------- Fun ----------
        NoxSectionTitle("Fun", Icons.Rounded.Whatshot, Color(0xFFF97316))
        ChoiceCard(
            title = "Key press effect",
            subtitle = "A little animation every time you tap a key",
            options = listOf(
                "none" to "None", "ripple" to "💧 Ripple", "sparks" to "✨ Sparks",
                "fire" to "🔥 Fire", "hearts" to "💖 Hearts", "stars" to "⭐ Stars"
            ),
            selected = settings.keyEffect,
            onSelect = { setStr(NoxPreferencesRepository.Keys.KEY_EFFECT, it) }
        )

        // ---------- In the keyboard menu ----------
        NoxSectionTitle("Also in the keyboard ☰ menu", Icons.Rounded.Calculate, Color(0xFF34D399))
        NoxPastelCard(gradientColors = NoxPalette.SoftWhite) {
            listOf(
                "🧮  Calculator & 💱 currency converter (৳, $, €, £, ₹, ﷼ …)",
                "🔊  Read aloud — selected text or the whole message (Bangla & English)",
                "🔍  GIF & sticker search in Bangla — “হাসি”, “jonmodin”, “ঈদ”",
                "👍🏽  Long-press an emoji to pick a skin tone",
                "📊  Typing stats — speed, streak, words"
            ).forEach { line ->
                Text(line, color = NoxPalette.TextDark, fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp))
            }
        }
        NoxNavPillRow(
            title = "Typing Stats",
            subtitle = "Your speed (WPM), daily streak & words typed",
            gradientColors = NoxPalette.Rose,
            badgeColor = Color(0xFFF9A8D4),
            iconTint = Color(0xFFBE185D),
            icon = Icons.Rounded.BarChart,
            onClick = { onNavigate(AppScreen.TYPING_STATS) }
        )
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ChoiceCard(
    title: String,
    subtitle: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    NoxPastelCard(gradientColors = NoxPalette.SoftWhite) {
        Text(title, color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = NoxPalette.TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (id, label) ->
                NoxPillChip(label = label, selected = selected == id, onClick = { onSelect(id) })
            }
        }
    }
}

// ============================================================================================
// Quick Phrases manager
// ============================================================================================

@Composable
fun QuickPhrasesScreen(
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val context = LocalContext.current
    var phrases by remember { mutableStateOf(QuickPhraseStore.getAll(context)) }
    var newText by remember { mutableStateOf("") }

    NoxSubScreenScaffold(
        title = "Quick Phrases",
        subtitle = "Keyboard ☰ menu → Quick phrases → tap to send",
        headerIcon = Icons.Rounded.QuestionAnswer,
        onBack = onBack,
        activeTab = AppScreen.QUICK_PHRASES,
        onSelectTab = onNavigate
    ) {
        NoxPastelCard(gradientColors = NoxPalette.SoftWhite) {
            OutlinedTextField(
                value = newText,
                onValueChange = { newText = it.take(500) },
                label = { Text("New phrase (e.g. bKash: 01XXXXXXXXX)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            Spacer(Modifier.height(10.dp))
            NoxGradientPillButton(
                text = "Save phrase",
                onClick = {
                    if (QuickPhraseStore.add(context, newText)) {
                        newText = ""
                        phrases = QuickPhraseStore.getAll(context)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        NoxSectionTitle("Saved (${phrases.size})", Icons.Rounded.QuestionAnswer, Color(0xFF22D3EE))
        phrases.forEach { phrase ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(NoxPalette.SoftWhite))
                    .border(1.dp, NoxPalette.GlassBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(phrase, color = NoxPalette.TextDark, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Delete",
                    tint = Color(0xFFF87171),
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            QuickPhraseStore.remove(context, phrase)
                            phrases = QuickPhraseStore.getAll(context)
                        }
                        .padding(4.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

// ============================================================================================
// Typing Stats
// ============================================================================================

@Composable
fun TypingStatsScreen(
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val context = LocalContext.current
    var stats by remember { mutableStateOf(TypingStatsStore.read(context)) }
    var confirmClear by remember { mutableStateOf(false) }

    NoxSubScreenScaffold(
        title = "Typing Stats",
        subtitle = "Counted on your phone only — never the text itself",
        headerIcon = Icons.Rounded.BarChart,
        onBack = onBack,
        activeTab = AppScreen.TYPING_STATS,
        onSelectTab = onNavigate
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("🔥 Streak", "${stats.streakDays} day${if (stats.streakDays == 1) "" else "s"}", "Best ${stats.bestStreak}", Modifier.weight(1f))
            StatTile("⚡ Speed", if (stats.avgWpm > 0) "${stats.avgWpm} WPM" else "—", "Best ${stats.bestWpm} WPM", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("📝 Today", "${stats.todayWords}", "words", Modifier.weight(1f))
            StatTile("📅 This week", "${stats.weekWords}", "words", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("∑ All time", "${stats.totalWords}", "${stats.totalChars} letters", Modifier.weight(1f))
            StatTile("😀 Emoji", "${stats.emojisSent}", "${stats.activeMinutes} min typing", Modifier.weight(1f))
        }
        NoxPastelCard(gradientColors = NoxPalette.SoftWhite) {
            Text(
                "Speed is measured while you are actively typing. Keep a daily streak by typing a little every day! " +
                    "Nothing is counted in Incognito mode or in password fields.",
                color = NoxPalette.TextMuted,
                fontSize = 12.5.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, Color(0x55F87171), RoundedCornerShape(18.dp))
                .clickable {
                    if (confirmClear) {
                        TypingStatsStore.clear(context)
                        stats = TypingStatsStore.read(context)
                        confirmClear = false
                    } else {
                        confirmClear = true
                    }
                }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (confirmClear) "Tap again to reset all stats" else "Reset stats",
                color = Color(0xFFF87171),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun StatTile(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(NoxPalette.Lavender))
            .border(1.dp, NoxPalette.GlassBorder, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, color = NoxPalette.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = NoxPalette.TextDark, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(sub, color = NoxPalette.AccentCyan, fontSize = 11.5.sp)
    }
}
