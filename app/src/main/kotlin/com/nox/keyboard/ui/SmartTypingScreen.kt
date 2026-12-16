package com.nox.keyboard.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.UserDictionaryStore
import com.nox.keyboard.engine.ContactsSuggestionProvider
import kotlinx.coroutines.launch

@Composable
fun SmartTypingScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    userDictStore: UserDictionaryStore,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedCount = remember { userDictStore.getAllWords().size }
    var hasContactsPerm by remember {
        mutableStateOf(ContactsSuggestionProvider.hasContactsPermission(context))
    }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPerm = granted
        scope.launch {
            prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SUGGEST_CONTACTS, granted)
        }
    }

    NoxSubScreenScaffold(
        title = "Smart Typing",
        subtitle = "Suggestions, predictions & word memory",
        headerIcon = Icons.Rounded.AutoAwesome,
        onBack = onBack,
        activeTab = AppScreen.SMART_TYPING,
        onSelectTab = onNavigate
    ) {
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

        // Gboard-style Contact Name Suggestions with runtime READ_CONTACTS permission
        NoxPillToggleCard(
            title = "Suggest Contacts",
            subtitle = if (settings.suggestContacts && hasContactsPerm) {
                "Showing local contact names in suggestion bar"
            } else {
                "Allow Contacts permission to suggest saved names while typing"
            },
            checked = settings.suggestContacts && hasContactsPerm,
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFBAE6FD),
            iconTint = Color(0xFF0369A1),
            icon = Icons.Rounded.Contacts,
            onCheckedChange = { enable ->
                if (enable) {
                    if (ContactsSuggestionProvider.hasContactsPermission(context)) {
                        hasContactsPerm = true
                        scope.launch {
                            prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SUGGEST_CONTACTS, true)
                        }
                    } else {
                        contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                } else {
                    scope.launch {
                        prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SUGGEST_CONTACTS, false)
                    }
                }
            }
        )

        Spacer(Modifier.height(4.dp))

        // Separate clickable Word Memory option -> opens dedicated WordMemoryScreen
        NoxNavPillRow(
            title = "Word Memory",
            subtitle = "$savedCount learned words & shortcuts • Tap to manage",
            gradientColors = NoxPalette.SoftWhite,
            badgeColor = Color(0xFFE0E7FF),
            iconTint = Color(0xFF4F46E5),
            icon = Icons.Rounded.Memory,
            onClick = { onNavigate(AppScreen.WORD_MEMORY) }
        )

        Spacer(Modifier.height(6.dp))
    }
}
