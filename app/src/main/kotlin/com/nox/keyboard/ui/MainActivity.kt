package com.nox.keyboard.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nox.keyboard.data.ClipboardStore
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.UserDictionaryStore

enum class AppScreen {
    ONBOARDING,
    HOME,
    THEMES,
    CUSTOMIZE,
    FONTS,
    SETTINGS,
    LANGUAGES,
    SMART_TYPING,
    WORD_MEMORY,
    CLIPBOARD_SETTINGS,
    PREFERENCES,
    PRIVACY,
    ABOUT
}

class MainActivity : ComponentActivity() {

    private lateinit var prefsRepo: NoxPreferencesRepository
    private lateinit var userDictStore: UserDictionaryStore
    private lateinit var clipboardStore: ClipboardStore
    private val deepLinkScreen = mutableStateOf<AppScreen?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefsRepo = NoxPreferencesRepository(this)
        userDictStore = UserDictionaryStore(this)
        clipboardStore = ClipboardStore(this)

        val initialScreen = parseStartScreen(intent)

        setContent {
            NoxAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NoxCompanionRoot(
                        prefsRepo = prefsRepo,
                        userDictStore = userDictStore,
                        clipboardStore = clipboardStore,
                        initialScreen = initialScreen,
                        deepLinkScreen = deepLinkScreen.value,
                        onDeepLinkConsumed = { deepLinkScreen.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkScreen.value = parseStartScreen(intent)
    }

    private fun parseStartScreen(intent: Intent?): AppScreen {
        return when (intent?.getStringExtra("start_screen")) {
            "themes" -> AppScreen.THEMES
            "settings" -> AppScreen.SETTINGS
            "customize" -> AppScreen.CUSTOMIZE
            "fonts" -> AppScreen.FONTS
            else -> AppScreen.HOME
        }
    }

    override fun onDestroy() {
        userDictStore.close()
        clipboardStore.close()
        super.onDestroy()
    }
}

@Composable
private fun NoxAppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> darkColorScheme(
            primary = Color(0xFF2DD4BF),
            onPrimary = Color(0xFF042F2E),
            secondary = Color(0xFF5EEAD4),
            background = Color(0xFF0F1317),
            surface = Color(0xFF171C22)
        )
        else -> lightColorScheme(
            primary = Color(0xFF0D9488),
            onPrimary = Color.White,
            secondary = Color(0xFF0F766E),
            background = Color(0xFFF5F7FA),
            surface = Color.White
        )
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

@Composable
private fun NoxCompanionRoot(
    prefsRepo: NoxPreferencesRepository,
    userDictStore: UserDictionaryStore,
    clipboardStore: ClipboardStore,
    initialScreen: AppScreen = AppScreen.HOME,
    deepLinkScreen: AppScreen? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val settings by prefsRepo.settingsFlow.collectAsState(initial = NoxSettings())

    var imeEnabled by remember { mutableStateOf(isNoxKeyboardEnabled(context)) }
    var imeSelected by remember { mutableStateOf(isNoxKeyboardSelected(context)) }

    // Refresh IME enabled/selected state whenever user returns from Android Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imeEnabled = isNoxKeyboardEnabled(context)
                imeSelected = isNoxKeyboardSelected(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentScreen by remember {
        mutableStateOf(initialScreen)
    }

    androidx.compose.runtime.LaunchedEffect(deepLinkScreen) {
        if (deepLinkScreen != null) {
            currentScreen = deepLinkScreen
            onDeepLinkConsumed()
        }
    }

    val settingsSubScreens = setOf(
        AppScreen.LANGUAGES,
        AppScreen.SMART_TYPING,
        AppScreen.CLIPBOARD_SETTINGS,
        AppScreen.PREFERENCES,
        AppScreen.PRIVACY,
        AppScreen.ABOUT
    )

    BackHandler(enabled = currentScreen != AppScreen.HOME && currentScreen != AppScreen.ONBOARDING) {
        currentScreen = when {
            currentScreen == AppScreen.WORD_MEMORY -> AppScreen.SMART_TYPING
            currentScreen in settingsSubScreens -> AppScreen.SETTINGS
            else -> AppScreen.HOME
        }
    }

    when (currentScreen) {
        AppScreen.ONBOARDING -> OnboardingScreen(
            imeEnabled = imeEnabled,
            imeSelected = imeSelected,
            onOpenEnableSettings = { openInputMethodSettings(context) },
            onOpenPicker = { showInputMethodPicker(context) },
            onContinueToSettings = { currentScreen = AppScreen.HOME }
        )

        AppScreen.HOME -> SettingsHomeScreen(
            settings = settings,
            imeEnabled = imeEnabled,
            imeSelected = imeSelected,
            onOpenEnableSettings = { openInputMethodSettings(context) },
            onOpenPicker = { showInputMethodPicker(context) },
            onNavigate = { currentScreen = it }
        )

        AppScreen.THEMES -> ThemeStudioScreen(
            settings = settings,
            prefsRepo = prefsRepo,
            onBack = { currentScreen = AppScreen.HOME },
            onNavigate = { currentScreen = it }
        )

        AppScreen.CUSTOMIZE -> CustomizeKeyboardScreen(
            settings = settings,
            prefsRepo = prefsRepo,
            onBack = { currentScreen = AppScreen.HOME },
            onNavigate = { currentScreen = it }
        )

        AppScreen.FONTS -> FontsScreen(
            settings = settings,
            prefsRepo = prefsRepo,
            onBack = { currentScreen = AppScreen.HOME },
            onNavigate = { currentScreen = it }
        )

        AppScreen.SETTINGS -> SettingsHubScreen(
            settings = settings,
            onBack = { currentScreen = AppScreen.HOME },
            onNavigate = { currentScreen = it }
        )

        AppScreen.LANGUAGES -> LanguagesScreen(
            settings = settings,
            prefsRepo = prefsRepo,
            onBack = { currentScreen = AppScreen.SETTINGS },
            onNavigate = { currentScreen = it }
        )

        AppScreen.SMART_TYPING -> SmartTypingScreen(
            settings = settings,
            prefsRepo = prefsRepo,
            userDictStore = userDictStore,
            onBack = { currentScreen = AppScreen.SETTINGS },
            onNavigate = { currentScreen = it }
        )

        AppScreen.WORD_MEMORY -> WordMemoryScreen(
            userDictStore = userDictStore,
            onBack = { currentScreen = AppScreen.SMART_TYPING },
            onNavigate = { currentScreen = it }
        )

        AppScreen.CLIPBOARD_SETTINGS -> ClipboardSettingsScreen(
            settings = settings,
            prefsRepo = prefsRepo,
            clipboardStore = clipboardStore,
            onBack = { currentScreen = AppScreen.SETTINGS },
            onNavigate = { currentScreen = it }
        )

        AppScreen.PREFERENCES -> PreferencesScreen(
            settings = settings,
            prefsRepo = prefsRepo,
            onBack = { currentScreen = AppScreen.SETTINGS },
            onNavigate = { currentScreen = it }
        )

        AppScreen.PRIVACY -> PrivacyScreen(
            settings = settings,
            clipboardStore = clipboardStore,
            userDictStore = userDictStore,
            onBack = { currentScreen = AppScreen.SETTINGS },
            onNavigate = { currentScreen = it }
        )

        AppScreen.ABOUT -> AboutScreen(
            onBack = { currentScreen = AppScreen.SETTINGS },
            onNavigate = { currentScreen = it }
        )
    }
}

fun isNoxKeyboardEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
    return imm.enabledInputMethodList.any { it.packageName == context.packageName }
}

fun isNoxKeyboardSelected(context: Context): Boolean {
    val defaultIme = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    return defaultIme?.startsWith(context.packageName) == true
}

fun openInputMethodSettings(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}

fun showInputMethodPicker(context: Context) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.showInputMethodPicker()
}
