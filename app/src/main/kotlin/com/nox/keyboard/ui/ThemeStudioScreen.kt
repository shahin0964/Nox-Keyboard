package com.nox.keyboard.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nox.keyboard.data.CloudThemeRepository
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxPremiumThemes
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette
import com.nox.keyboard.engine.BengaliLayouts
import com.nox.keyboard.ime.NoxCanvasKeyboardView
import kotlinx.coroutines.launch

@Composable
fun ThemeStudioScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedSubTab by remember { mutableIntStateOf(0) } // 0=Themes, 1=Colors, 2=Fonts, 3=Key Style
    var pendingThemeId by remember(settings.themeId) { mutableStateOf(settings.themeId) }
    var showAllThemes by remember { mutableStateOf(false) }
    var premiumFilter by remember { mutableStateOf<String?>(null) }
    var showAllPremium by remember { mutableStateOf(false) }
    var appliedNotice by remember { mutableStateOf(false) }
    var cloudThemes by remember { mutableStateOf(CloudThemeRepository.loadCachedConfig(context).themes) }
    var isProUnlocked by remember { mutableStateOf(CloudThemeRepository.isProUnlocked(context)) }
    var showRedeemDialog by remember { mutableStateOf(false) }
    var redeemCodeInput by remember { mutableStateOf("") }
    var redeemStatus by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        CloudThemeRepository.syncFromCloud(context).onSuccess { snap ->
            cloudThemes = snap.themes
        }
    }

    val proLockActive = CloudThemeRepository.isConfigured() && !isProUnlocked
    val dailyFreeId = remember { NoxPremiumThemes.dailyFreeThemeId() }
    var giftedIds by remember { mutableStateOf(CloudThemeRepository.giftedThemes(context)) }
    var trialUsed by remember { mutableStateOf(CloudThemeRepository.trialUsed(context)) }
    fun isLocked(id: String) = proLockActive && NoxPremiumThemes.isPro(id) && id != dailyFreeId && id !in giftedIds

    val previewSettings = remember(settings, pendingThemeId) {
        settings.copy(themeId = pendingThemeId)
    }
    val previewPalette = remember(previewSettings) {
        NoxThemeCatalog.resolve(context, previewSettings, forPreview = true)
    }

    val previewBitmap: Bitmap? = remember(settings.customPhotoUri, pendingThemeId) {
        if (pendingThemeId != "custom" || settings.customPhotoUri.isBlank()) null
        else runCatching {
            context.contentResolver.openInputStream(Uri.parse(settings.customPhotoUri))?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 })
            }
        }.getOrNull()
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            pendingThemeId = "custom"
            scope.launch {
                prefsRepo.updateString(NoxPreferencesRepository.Keys.CUSTOM_PHOTO_URI, uri.toString())
                prefsRepo.updateString(NoxPreferencesRepository.Keys.THEME_ID, "custom")
            }
        }
    }

    data class VisualThemeCard(
        val id: String,
        val name: String,
        val dotColor: Color,
        val palette: NoxThemePalette,
        val is3dAnimated: Boolean = false
    )

    val pure3dGlossyCards = listOf(
        VisualThemeCard("pure3d_spider", "Spider-Verse 3D", Color(0xFFE11D48), NoxThemeCatalog.spiderVerse3d, is3dAnimated = true),
        VisualThemeCard("pure3d_matrix", "Galaxy Matrix 3D", Color(0xFF10B981), NoxThemeCatalog.galaxyMatrix3d, is3dAnimated = true),
        VisualThemeCard("pure3d_sakura", "Sakura Breeze 3D", Color(0xFFEC4899), NoxThemeCatalog.sakuraBreeze3d, is3dAnimated = true),
        VisualThemeCard("pure3d_lightning", "Lightning Storm 3D", Color(0xFF38BDF8), NoxThemeCatalog.lightningStorm3d, is3dAnimated = true),
        VisualThemeCard("pure3d_crystal", "3D Crystal Glass", Color(0xFF38BDF8), NoxThemeCatalog.pure3dCrystal, is3dAnimated = true),
        VisualThemeCard("pure3d_gold", "3D Liquid Gold", Color(0xFFFBBF24), NoxThemeCatalog.pure3dGold, is3dAnimated = true),
        VisualThemeCard("pure3d_ruby", "3D Ruby Gloss", Color(0xFFEC4899), NoxThemeCatalog.pure3dRuby, is3dAnimated = true),
        VisualThemeCard("pure3d_pearl", "3D Pearl Frost", Color(0xFF93C5FD), NoxThemeCatalog.pure3dPearl, is3dAnimated = true)
    ) + cloudThemes.map { ct ->
        VisualThemeCard(
            id = ct.palette.id,
            name = if (ct.isPro && !isProUnlocked) "${ct.palette.name} (PRO)" else ct.palette.name,
            dotColor = Color(ct.palette.actionKeyBg),
            palette = ct.palette,
            is3dAnimated = ct.palette.animatedStyle != null
        )
    }
    val animated3dCards = listOf(
        VisualThemeCard("anim_aurora", "3D Neon Aurora", Color(0xFF22D3EE), NoxThemeCatalog.neonAurora3d, is3dAnimated = true),
        VisualThemeCard("anim_cyber", "3D Cyber Pulse", Color(0xFFE879F9), NoxThemeCatalog.cyberPulse3d, is3dAnimated = true),
        VisualThemeCard("anim_sunset", "3D Sunset Glow", Color(0xFFF59E0B), NoxThemeCatalog.sunsetGlow3d, is3dAnimated = true),
        VisualThemeCard("anim_emerald", "3D Emerald Wave", Color(0xFF10B981), NoxThemeCatalog.emeraldWave3d, is3dAnimated = true)
    )
    val primaryCards = listOf(
        VisualThemeCard("midnight", "Midnight", Color(0xFFA855F7), NoxThemeCatalog.midnight),
        VisualThemeCard("ocean", "Ocean", Color(0xFF38BDF8), NoxThemeCatalog.oceanBlue),
        VisualThemeCard("lavender", "Lavender", Color(0xFFC084FC), NoxThemeCatalog.lavender),
        VisualThemeCard("forest", "Forest", Color(0xFF22C55E), NoxThemeCatalog.forest)
    )
    val extraCards = listOf(
        VisualThemeCard("dark", "Ridmik Dark", Color(0xFF94A3B8), NoxThemeCatalog.classicDark),
        VisualThemeCard("light", "Classic Light", Color(0xFFE2E8F0), NoxThemeCatalog.classicLight),
        VisualThemeCard("amoled", "AMOLED", Color(0xFF64748B), NoxThemeCatalog.amoledBlack),
        VisualThemeCard("nox_teal", "Nox Teal", Color(0xFF2DD4BF), NoxThemeCatalog.noxTeal)
    )
    val visibleCards = if (showAllThemes) primaryCards + extraCards else primaryCards

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoxPalette.PageBrush)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ==================== TOP GLASS HERO BANNER ====================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF1A36A8).copy(alpha = 0.85f),
                                Color(0xFF29217C).copy(alpha = 0.9f),
                                Color(0xFF0D236B).copy(alpha = 0.92f)
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(Color(0x8838BDF8), Color(0x55C084FC), Color(0x4438BDF8))
                        ),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Colorful 3D-style Palette Graphic on left
                    ColorfulPaletteGraphic(modifier = Modifier.size(56.dp))

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                    append("Custom")
                                }
                                withStyle(SpanStyle(color = Color(0xFF22D3EE), fontWeight = FontWeight.ExtraBold)) {
                                    append("ize\n")
                                }
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                    append("Your ")
                                }
                                withStyle(SpanStyle(color = Color(0xFFE879F9), fontWeight = FontWeight.ExtraBold)) {
                                    append("Keyboard")
                                }
                            },
                            fontSize = 22.sp,
                            lineHeight = 27.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Make it yours with amazing\nstyle and options",
                            color = Color(0xFFC7D2FE),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }

                    // Glowing Magic Wand icon on right
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(Color(0x5538BDF8), Color.Transparent))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = Color(0xFF67E8F9),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            // ==================== 4 HORIZONTAL PILL FILTER TABS ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DarkFilterPill("Themes", icon = Icons.Rounded.Palette, selected = selectedSubTab == 0) { selectedSubTab = 0 }
                DarkFilterPill("Colors", icon = Icons.Rounded.WaterDrop, selected = selectedSubTab == 1) { selectedSubTab = 1 }
                DarkFilterPill("Fonts", badgeText = "Aa", selected = selectedSubTab == 2) { selectedSubTab = 2 }
                DarkFilterPill("Key Style", icon = Icons.Rounded.GridView, selected = selectedSubTab == 3) { selectedSubTab = 3 }
            }

            // ==================== SUB-TAB CONTENT ====================
            when (selectedSubTab) {
                0 -> {
                    // ==================== PREMIUM COLLECTION ====================
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color(0xFFF5C451), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Premium Collection", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("${NoxPremiumThemes.all.size} handcrafted themes", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFFF5C451), Color(0xFFE8A33D))))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("NEW", color = Color(0xFF1C1408), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    // ===== v1.2.0: Theme of the day + free Pro trial =====
                    dailyFreeId?.let { NoxPremiumThemes.byId[it] }?.let { daily ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0x33F5C451), Color(0x228B5CF6))))
                                .border(1.dp, Color(0x66F5C451), RoundedCornerShape(18.dp))
                                .clickable {
                                    pendingThemeId = daily.id
                                    appliedNotice = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🎁", fontSize = 24.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Free PRO theme of the day", color = Color(0xFFF5C451), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "${daily.name} — apply it today and keep it forever. A new one every day!",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.5.sp
                                )
                            }
                            Text("Try ›", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (proLockActive && !trialUsed) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFFD946EF), Color(0xFF6366F1), Color(0xFF06B6D4))))
                                .clickable {
                                    if (CloudThemeRepository.startProTrial(context)) {
                                        trialUsed = true
                                        isProUnlocked = CloudThemeRepository.isProUnlocked(context)
                                        android.widget.Toast.makeText(
                                            context,
                                            "Pro trial started — all Pro themes are free for ${CloudThemeRepository.TRIAL_DAYS} days!",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("👑", fontSize = 24.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Try all PRO themes free for ${CloudThemeRepository.TRIAL_DAYS} days", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("One-time trial on this phone. No payment needed.", color = Color(0xFFE0E7FF), fontSize = 11.5.sp)
                            }
                            Text("Start", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    } else if (CloudThemeRepository.isTrialActive(context)) {
                        Text(
                            "👑 Pro trial active — ${CloudThemeRepository.trialDaysLeft(context)} day(s) left",
                            color = Color(0xFFF5C451),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DarkFilterPill("All", selected = premiumFilter == null) {
                            premiumFilter = null
                            showAllPremium = false
                        }
                        NoxPremiumThemes.collections.forEach { col ->
                            DarkFilterPill(col, selected = premiumFilter == col) {
                                premiumFilter = col
                                showAllPremium = false
                            }
                        }
                    }

                    val premiumList = NoxPremiumThemes.inCollection(premiumFilter)
                    val premiumVisible = if (showAllPremium || premiumList.size <= 8) premiumList else premiumList.take(8)
                    premiumVisible.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { pal ->
                                val selected = pendingThemeId == pal.id
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    MiniKeyboardThemeTile(
                                        palette = pal,
                                        selected = selected,
                                        is3dBadge = pal.animatedStyle != null || pal.isPure3dGlossy,
                                        badgeLabel = when {
                                            pal.id == dailyFreeId && proLockActive -> "🎁 FREE TODAY"
                                            isLocked(pal.id) -> "🔒 PRO"
                                            NoxPremiumThemes.isPro(pal.id) -> "PRO"
                                            pal.isPure3dGlossy -> "3D"
                                            pal.animatedStyle != null -> "LIVE"
                                            else -> null
                                        },
                                        onClick = {
                                            pendingThemeId = pal.id
                                            appliedNotice = false
                                        }
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(Color(pal.actionKeyBg))
                                                .border(1.5.dp, Color.White, CircleShape)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(pal.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    if (premiumList.size > 8) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color(0x33F5C451), RoundedCornerShape(18.dp))
                                .clickable { showAllPremium = !showAllPremium }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (showAllPremium) "Show less" else "Show all ${premiumList.size} themes",
                                color = Color(0xFFF5C451),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Pure 3D Floating Glossy Themes Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pure 3D Glossy", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF06B6D4))))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("PURE 3D", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    pure3dGlossyCards.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { card ->
                                val selected = pendingThemeId == card.id
                                val isLockedPro = cloudThemes.any { it.palette.id == card.id && it.isPro } && !isProUnlocked
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    MiniKeyboardThemeTile(
                                        palette = card.palette,
                                        selected = selected,
                                        is3dBadge = true,
                                        onClick = {
                                            if (isLockedPro) {
                                                redeemStatus = ""
                                                showRedeemDialog = true
                                            } else {
                                                pendingThemeId = card.id
                                                appliedNotice = false
                                            }
                                        }
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(card.dotColor)
                                                .border(1.5.dp, Color.White, CircleShape)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(card.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    if (showRedeemDialog) {
                        AlertDialog(
                            onDismissRequest = { showRedeemDialog = false },
                            title = { Text("Unlock Nox Pro", fontWeight = FontWeight.Bold) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Enter your Nox Pro Redeem Code to unlock all Pro Cloud Themes.", fontSize = 13.sp)
                                    OutlinedTextField(
                                        value = redeemCodeInput,
                                        onValueChange = { redeemCodeInput = it },
                                        singleLine = true,
                                        label = { Text("Redeem Code (e.g. NOX-PRO-XXXX)") }
                                    )
                                    if (redeemStatus.isNotBlank()) {
                                        Text(redeemStatus, color = Color(0xFF0EA5E9), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    scope.launch {
                                        redeemStatus = "Checking code…"
                                        CloudThemeRepository.redeemProCode(context, redeemCodeInput)
                                            .onSuccess { msg ->
                                                isProUnlocked = true
                                                redeemStatus = msg
                                                showRedeemDialog = false
                                            }
                                            .onFailure { err ->
                                                redeemStatus = err.message ?: "Invalid code"
                                            }
                                    }
                                }) {
                                    Text("Redeem")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showRedeemDialog = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }

                    // 3D Animated Themes Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF22D3EE), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("3D Animated Themes", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFFD946EF), Color(0xFF06B6D4))))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("LIVE 3D", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    animated3dCards.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { card ->
                                val selected = pendingThemeId == card.id
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    MiniKeyboardThemeTile(
                                        palette = card.palette,
                                        selected = selected,
                                        is3dBadge = true,
                                        onClick = {
                                            pendingThemeId = card.id
                                            appliedNotice = false
                                        }
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(card.dotColor)
                                                .border(1.5.dp, Color.White, CircleShape)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(card.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    // Classic Themes Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose Theme", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showAllThemes = !showAllThemes }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (showAllThemes) "Show Less" else "See All", color = Color(0xFF38BDF8), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                        }
                    }

                    // 2x2 Visual Mini-Keyboard Theme Cards
                    visibleCards.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { card ->
                                val selected = pendingThemeId == card.id
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    MiniKeyboardThemeTile(
                                        palette = card.palette,
                                        selected = selected,
                                        onClick = {
                                            pendingThemeId = card.id
                                            appliedNotice = false
                                        }
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(card.dotColor)
                                                .border(1.5.dp, Color.White, CircleShape)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(card.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // ==================== THEME MAKER (v1.1.0) ====================
                    fun makeCustom(block: suspend () -> Unit) {
                        pendingThemeId = "custom"
                        appliedNotice = false
                        scope.launch {
                            block()
                            prefsRepo.updateString(NoxPreferencesRepository.Keys.THEME_ID, "custom")
                        }
                    }
                    DarkGlassCard {
                        Text("Theme Maker", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Build your own keyboard theme — changes show in the preview below", color = Color(0xFF94A3B8), fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))

                        Text("Background", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        ColorSwatchRow(
                            colors = listOf(0xFF0B0B0D, 0xFF0A102E, 0xFF1A0B2E, 0xFF04251B, 0xFF2B0A06, 0xFF1E2228, 0xFFEAECEF, 0xFFFCE4EC),
                            selected = if (pendingThemeId == "custom") settings.customBgColor else null
                        ) { c -> makeCustom { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_BG_COLOR, c) } }

                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Gradient", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (settings.customBg2Color != 0) {
                                DarkFilterPill("Off", selected = false) {
                                    makeCustom { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_BG2_COLOR, 0) }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        ColorSwatchRow(
                            colors = listOf(0xFF4C1D95, 0xFF1D4ED8, 0xFF0F766E, 0xFFBE185D, 0xFFB45309, 0xFF000000, 0xFF7DD3FC, 0xFFFBCFE8),
                            selected = if (pendingThemeId == "custom" && settings.customBg2Color != 0) settings.customBg2Color else null
                        ) { c -> makeCustom { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_BG2_COLOR, c) } }

                        Spacer(Modifier.height(12.dp))
                        Text("Keys", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        ColorSwatchRow(
                            colors = listOf(0xFF1C1C21, 0xFF2B2F36, 0xFF1B244D, 0xFF34205A, 0xFF0B3D2E, 0xFF4A140C, 0xFFFFFFFF, 0xFFFFF6F3),
                            selected = if (pendingThemeId == "custom") settings.customKeyColor else null
                        ) { c -> makeCustom { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_KEY_COLOR, c) } }

                        Spacer(Modifier.height(12.dp))
                        Text("Live Effect", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "none" to "None", "stars" to "✨ Stars", "snow" to "❄ Snow", "bubbles" to "🫧 Bubbles",
                                "hearts" to "❤ Hearts", "fireflies" to "🌟 Fireflies", "borealis" to "🌌 Aurora",
                                "synthwave" to "🌆 Synthwave", "orb" to "🔮 Glow"
                            ).forEach { (id, label) ->
                                DarkFilterPill(label, selected = pendingThemeId == "custom" && settings.customEffect == id) {
                                    makeCustom { prefsRepo.updateString(NoxPreferencesRepository.Keys.CUSTOM_EFFECT, id) }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Glossy 3D Keys", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Floating shiny keycaps", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            }
                            Switch(
                                checked = settings.customGlossy,
                                onCheckedChange = { on -> makeCustom { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.CUSTOM_GLOSSY, on) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF7C3AED))
                            )
                        }
                    }

                    // Colors & Photo sub-tab
                    DarkGlassCard {
                        Text("Custom Accent Color", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        val accents = listOf(0xFF0EA5E9, 0xFFA855F7, 0xFF14B8A6, 0xFFEC4899, 0xFFF59E0B, 0xFF22C55E)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            accents.forEach { hex ->
                                val c = hex.toInt()
                                val active = pendingThemeId == "custom" && settings.customAccentColor == c
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(c))
                                        .border(if (active) 3.dp else 1.5.dp, Color.White, CircleShape)
                                        .clickable {
                                            pendingThemeId = "custom"
                                            scope.launch {
                                                prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_ACCENT_COLOR, c)
                                                prefsRepo.updateString(NoxPreferencesRepository.Keys.THEME_ID, "custom")
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NoxGradientPillButton(
                                text = "Choose Gallery Photo",
                                onClick = { photoPicker.launch(arrayOf("image/*")) },
                                modifier = Modifier.weight(1f)
                            )
                            if (settings.customPhotoUri.isNotBlank()) {
                                DarkFilterPill("Clear", selected = false) {
                                    scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.CUSTOM_PHOTO_URI, "") }
                                }
                            }
                        }
                        if (settings.customPhotoUri.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Photo Brightness: ${settings.customPhotoAlpha}%", color = Color(0xFFC7D2FE), fontSize = 13.sp)
                            Slider(
                                value = settings.customPhotoAlpha.toFloat(),
                                onValueChange = { v ->
                                    scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_PHOTO_ALPHA, v.toInt()) }
                                },
                                valueRange = 15f..100f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF38BDF8), activeTrackColor = Color(0xFFA855F7))
                            )
                        }
                    }
                }

                2 -> {
                    // Inline Fonts sub-tab
                    val fontChoices = listOf(
                        Triple("default", "Classic Sans", FontFamily.SansSerif),
                        Triple("bold", "Bold Clean", FontFamily.SansSerif),
                        Triple("serif", "Elegant Serif", FontFamily.Serif),
                        Triple("monospace", "Tech Mono", FontFamily.Monospace),
                        Triple("italic", "Stylish Italic", FontFamily.Serif)
                    )
                    DarkGlassCard {
                        Text("Keycap Font Style", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            fontChoices.forEach { (id, label, fam) ->
                                val selected = settings.fontStyle == id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) Color(0xFF4C1D95).copy(alpha = 0.7f) else Color(0xFF141D4B))
                                        .border(1.dp, if (selected) Color(0xFF38BDF8) else Color(0x3360A5FA), RoundedCornerShape(16.dp))
                                        .clickable { scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.FONT_STYLE, id) } }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$label  •  Aa ক খ গ",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontFamily = fam,
                                        fontWeight = if (id == "bold") FontWeight.Bold else FontWeight.Medium,
                                        fontStyle = if (id == "italic") FontStyle.Italic else FontStyle.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Key Style sub-tab
                    DarkGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Key Borders", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text("Show rounded keycap borders", color = Color(0xFFC7D2FE), fontSize = 12.sp)
                            }
                            Switch(
                                checked = settings.keyBorders,
                                onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.KEY_BORDERS, it) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF9333EA))
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Number Row", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text("Always show 1–0 / ১–০ row", color = Color(0xFFC7D2FE), fontSize = 12.sp)
                            }
                            Switch(
                                checked = settings.numberRow,
                                onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.NUMBER_ROW, it) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF9333EA))
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Keyboard Height: ${settings.heightScalePercent}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Slider(
                            value = settings.heightScalePercent.toFloat(),
                            onValueChange = { v -> scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.HEIGHT_SCALE, v.toInt()) } },
                            valueRange = 85f..130f,
                            steps = 8,
                            colors = SliderDefaults.colors(thumbColor = Color(0xFF38BDF8), activeTrackColor = Color(0xFFA855F7))
                        )
                    }
                }
            }

            if (showRedeemDialog && selectedSubTab != 0) {
                AlertDialog(
                    onDismissRequest = { showRedeemDialog = false },
                    title = { Text("Unlock Nox Pro", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enter your Nox Pro Redeem Code to unlock all Pro themes.", fontSize = 13.sp)
                            OutlinedTextField(
                                value = redeemCodeInput,
                                onValueChange = { redeemCodeInput = it },
                                singleLine = true,
                                label = { Text("Redeem Code (e.g. NOX-PRO-XXXX)") }
                            )
                            if (redeemStatus.isNotBlank()) {
                                Text(redeemStatus, color = Color(0xFF22D3EE), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            scope.launch {
                                redeemStatus = "Checking code…"
                                CloudThemeRepository.redeemProCode(context, redeemCodeInput)
                                    .onSuccess { msg ->
                                        isProUnlocked = true
                                        redeemStatus = msg
                                        showRedeemDialog = false
                                    }
                                    .onFailure { err -> redeemStatus = err.message ?: "Invalid code" }
                            }
                        }) { Text("Redeem") }
                    },
                    dismissButton = { TextButton(onClick = { showRedeemDialog = false }) { Text("Cancel") } }
                )
            }

            // ==================== LIVE KEY PREVIEW CARD ====================
            DarkGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Key Preview", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.keyPopup,
                        onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.KEY_POPUP, it) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF9333EA),
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFF334155)
                        )
                    )
                }

                Spacer(Modifier.height(10.dp))

                val previewRows = remember(settings.activeLayout, settings.numberRow) {
                    BengaliLayouts.buildRows(
                        layoutId = settings.activeLayout,
                        shifted = false,
                        symbolPage = 0,
                        showNumberRow = settings.numberRow,
                        actionLabel = "↵"
                    )
                }
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                    factory = { ctx -> NoxCanvasKeyboardView(ctx) },
                    update = { view ->
                        view.updateState(
                            newRows = previewRows,
                            newPalette = previewPalette,
                            newSettings = previewSettings.copy(heightScalePercent = 76),
                            isCapsLocked = false,
                            backgroundBitmap = previewBitmap
                        )
                    }
                )
            }

            // ==================== FULL-WIDTH GLOWING APPLY THEME BUTTON ====================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .shadow(12.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x88D946EF), spotColor = Color(0x8806B6D4))
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFD946EF), Color(0xFF6366F1), Color(0xFF06B6D4))
                        )
                    )
                    .clickable {
                        if (isLocked(pendingThemeId)) {
                            redeemStatus = ""
                            showRedeemDialog = true
                        } else {
                            if (proLockActive && pendingThemeId == dailyFreeId) {
                                CloudThemeRepository.keepDailyGift(context, pendingThemeId)
                                giftedIds = CloudThemeRepository.giftedThemes(context)
                            }
                            scope.launch {
                                prefsRepo.updateString(NoxPreferencesRepository.Keys.THEME_ID, pendingThemeId)
                            }
                            appliedNotice = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isLocked(pendingThemeId) -> "Unlock with Pro Code"
                            appliedNotice -> "Theme Applied!"
                            else -> "Apply Theme"
                        },
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(2.dp))
        }

        // ==================== FLOATING 5-TAB GLOWING GLASS BOTTOM BAR ====================
        NoxBottomBar(
            activeTab = AppScreen.THEMES,
            onSelectTab = onNavigate,
            darkBackdrop = true
        )
    }
}

@Composable
private fun DarkFilterPill(
    label: String,
    icon: ImageVector? = null,
    badgeText: String? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) Brush.horizontalGradient(listOf(Color(0xFFD946EF), Color(0xFF7C3AED), Color(0xFF4F46E5)))
                else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.04f)))
            )
            .border(
                width = 1.dp,
                color = if (selected) Color(0x88FFFFFF) else Color(0x22FFFFFF),
                shape = shape
            )
            .noxPressable(onClick = onClick, pressedScale = 0.94f)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        } else if (badgeText != null) {
            Text(badgeText, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(5.dp))
        }
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun MiniKeyboardThemeTile(
    palette: NoxThemePalette,
    selected: Boolean,
    is3dBadge: Boolean = false,
    badgeLabel: String? = null,
    onClick: () -> Unit
) {
    val tileBg: Brush = palette.bgGradient?.takeIf { it.size >= 2 }?.let { g ->
        Brush.linearGradient(g.map { Color(it) })
    } ?: Brush.linearGradient(listOf(Color(palette.keyboardBg), Color(palette.keyboardBg)))
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (selected) 10.dp else 4.dp, shape, ambientColor = Color(0xFF38BDF8), spotColor = Color(0xFF6366F1))
            .clip(shape)
            .background(tileBg)
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                brush = if (selected) Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFF38BDF8)))
                else Brush.linearGradient(listOf(Color(0x55FFFFFF), Color(0x22FFFFFF))),
                shape = shape
            )
            .noxPressable(onClick = onClick, pressedScale = 0.96f)
            .padding(6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            MiniThemeKeyRow(listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"), palette)
            MiniThemeKeyRow(listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"), palette, sidePad = 6)
            MiniThemeKeyRow(listOf("⬆", "Z", "X", "C", "V", "B", "N", "M", "⌫"), palette)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val glow = palette.neonGlow?.let { Color(it) }
                MiniThemeKey("?123", Modifier.weight(1.4f), Color(palette.functionalKeyBg), Color(palette.keyText), glow)
                MiniThemeKey("English", Modifier.weight(3.2f), Color(palette.keyBg), Color(palette.keyText), glow)
                MiniThemeKey("↵", Modifier.weight(1.4f), Color(palette.actionKeyBg), Color(palette.actionKeyText), glow)
            }
        }

        if (is3dBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFD946EF), Color(0xFF06B6D4))))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(badgeLabel ?: "3D", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Top-right blue checkmark badge when selected (matching Image 1)
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0EA5E9))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun MiniThemeKeyRow(keys: List<String>, palette: NoxThemePalette, sidePad: Int = 0) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sidePad.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        keys.forEach { k ->
            val isFunc = k == "⬆" || k == "⌫"
            MiniThemeKey(
                label = k,
                modifier = Modifier.weight(1f),
                bg = Color(if (isFunc) palette.functionalKeyBg else palette.keyBg),
                fg = Color(palette.keyText),
                glow = palette.neonGlow?.let { Color(it) }
            )
        }
    }
}

@Composable
private fun MiniThemeKey(label: String, modifier: Modifier, bg: Color, fg: Color, glow: Color? = null) {
    Box(
        modifier = modifier
            .height(17.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .then(if (glow != null) Modifier.border(0.8.dp, glow, RoundedCornerShape(4.dp)) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DarkGlassCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(NoxPalette.SoftWhite))
            .border(1.dp, NoxPalette.GlassBorder, shape)
            .padding(14.dp)
    ) {
        Column(content = content)
    }
}

@Composable
private fun ColorfulPaletteGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Soft coral-lavender palette body
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFFFBCFE8), Color(0xFFFDBA74), Color(0xFFF472B6))),
            radius = w * 0.45f,
            center = Offset(w * 0.5f, h * 0.5f)
        )
        // Paint dots (blue, purple, red, green)
        drawCircle(Color(0xFF3B82F6), radius = w * 0.09f, center = Offset(w * 0.34f, h * 0.34f))
        drawCircle(Color(0xFF8B5CF6), radius = w * 0.09f, center = Offset(w * 0.56f, h * 0.28f))
        drawCircle(Color(0xFFEF4444), radius = w * 0.09f, center = Offset(w * 0.72f, h * 0.44f))
        drawCircle(Color(0xFF22C55E), radius = w * 0.08f, center = Offset(w * 0.28f, h * 0.55f))
        // Thumb hole
        drawCircle(Color(0xFF1E296B), radius = w * 0.11f, center = Offset(w * 0.58f, h * 0.68f))
    }
}

@Composable
private fun ColorSwatchRow(colors: List<Long>, selected: Int?, onPick: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        colors.forEach { hex ->
            val c = hex.toInt()
            val active = selected == c
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(if (active) 3.dp else 1.dp, if (active) Color(0xFF22D3EE) else Color(0x55FFFFFF), CircleShape)
                    .noxPressable(onClick = { onPick(c) }, pressedScale = 0.88f),
                contentAlignment = Alignment.Center
            ) {
                if (active) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if ((c and 0xFFFFFF) > 0x888888) Color(0xFF111827) else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
