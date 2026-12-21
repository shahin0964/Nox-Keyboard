package com.nox.keyboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.data.NoxSettings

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
    var showProDialog by remember { mutableStateOf(false) }
    var testInput by remember { mutableStateOf("") }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isCompact = screenWidthDp < 370

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoxPalette.PageBrush)
    ) {
        // Scrollable content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // ==================== TOP GLOWING CURVED HEADER + HERO ====================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(NoxPalette.HeaderGradient)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0x668B5CF6), Color.Transparent),
                            center = Offset(1000f, 80f),
                            radius = 900f
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Top App Bar Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Glowing rounded keyboard icon
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = Color(0xFF38BDF8), spotColor = Color(0xFF9333EA))
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFA855F7), Color(0xFF3B82F6), Color(0xFF06B6D4))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Keyboard,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nox Keyboard",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Smart • Fast • Beautiful",
                                color = Color(0xFFC7D2FE),
                                fontSize = 12.sp
                            )
                        }

                        // Gold-bordered Pro pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0x33F5C451), Color(0x11F5C451))))
                                .border(1.dp, NoxPalette.Gold.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                                .noxPressable(onClick = { showProDialog = true }, pressedScale = 0.93f)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = Color(0xFFFACC15),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Pro",
                                color = Color(0xFFFDE047),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        // Circular Settings button
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .noxPressable(onClick = { onNavigate(AppScreen.SETTINGS) }, pressedScale = 0.9f),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    // Hero Glass Banner Card with 3D Tilted Phone Mockup
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF14329C).copy(alpha = 0.92f),
                                        Color(0xFF281D7A).copy(alpha = 0.95f),
                                        Color(0xFF10205A).copy(alpha = 0.95f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color(0x6638BDF8), Color(0x55C084FC), Color(0x3338BDF8))
                                ),
                                shape = RoundedCornerShape(24.dp)
                            )
                            .padding(start = 16.dp, end = 10.dp, top = 16.dp, bottom = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left Hero Copy + CTA
                            Column(
                                modifier = Modifier.weight(1.08f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                            append("Type ")
                                        }
                                        withStyle(SpanStyle(color = Color(0xFF22D3EE), fontWeight = FontWeight.ExtraBold)) {
                                            append("Smarter\n")
                                        }
                                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                            append("Live ")
                                        }
                                        withStyle(SpanStyle(color = Color(0xFFE879F9), fontWeight = FontWeight.ExtraBold)) {
                                            append("Better")
                                        }
                                    },
                                    fontSize = if (isCompact) 20.sp else 23.sp,
                                    lineHeight = if (isCompact) 24.sp else 28.sp
                                )

                                Text(
                                    text = "Customize your keyboard with amazing features",
                                    color = Color(0xFFD6E0FF),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )

                                Spacer(Modifier.height(4.dp))

                                // Gradient Pill CTA Button
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF06B6D4), Color(0xFF6366F1), Color(0xFFA855F7))
                                            )
                                        )
                                        .noxPressable(onClick = {
                                            when {
                                                !imeEnabled -> onOpenEnableSettings()
                                                !imeSelected -> onOpenPicker()
                                                else -> showTestDialog = true
                                            }
                                        }, pressedScale = 0.94f)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = when {
                                                !imeEnabled -> "Enable Now"
                                                !imeSelected -> "Select Now"
                                                else -> "Get Started"
                                            },
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(6.dp))

                            // Right Tilted 3D Phone Mockup
                            HeroPhoneMockup(
                                modifier = Modifier
                                    .weight(0.95f)
                                    .graphicsLayer { rotationZ = 6f }
                            )
                        }
                    }
                }
            }

            // ==================== MAIN FEATURES SECTION ====================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = NoxPalette.AccentIndigo,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Main Features",
                        color = NoxPalette.TextDark,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigate(AppScreen.LANGUAGES) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "See All",
                            color = NoxPalette.AccentCyan,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = NoxPalette.AccentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 2x2 Pastel Gradient Feature Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PastelFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Themes",
                        subtitle = "Beautiful themes\nfor every mood",
                        gradientColors = NoxPalette.Lavender,
                        badgeColor = Color(0xFFDAB6FC),
                        iconTint = Color(0xFF9333EA),
                        icon = Icons.Rounded.Palette,
                        onClick = { onNavigate(AppScreen.THEMES) }
                    )
                    PastelFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Customize",
                        subtitle = "Personalize your\nkeyboard",
                        gradientColors = NoxPalette.Sky,
                        badgeColor = Color(0xFFB3DBFF),
                        iconTint = Color(0xFF2563EB),
                        icon = Icons.Rounded.AutoFixHigh,
                        onClick = { onNavigate(AppScreen.CUSTOMIZE) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PastelFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Fonts",
                        subtitle = "Choose stylish\nfonts",
                        gradientColors = NoxPalette.Mint,
                        badgeColor = Color(0xFFA7ECCB),
                        iconTint = Color(0xFF15803D),
                        badgeText = "Aa",
                        onClick = { onNavigate(AppScreen.FONTS) }
                    )
                    PastelFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Sound & Vibration",
                        subtitle = "Feel the touch",
                        gradientColors = NoxPalette.Peach,
                        badgeColor = Color(0xFFFFD0B0),
                        iconTint = Color(0xFFEA580C),
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        onClick = { onNavigate(AppScreen.PREFERENCES) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PastelFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Sticker Maker",
                        subtitle = "Photo → WhatsApp\nsticker",
                        gradientColors = NoxPalette.Rose,
                        badgeColor = Color(0xFFF9A8D4),
                        iconTint = Color(0xFFBE185D),
                        icon = Icons.Rounded.EmojiEmotions,
                        onClick = { onNavigate(AppScreen.STICKER_MAKER) }
                    )
                    PastelFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Bangla & Banglish",
                        subtitle = "Avro, spelling fix\n& voice typing",
                        gradientColors = NoxPalette.SoftWhite,
                        badgeColor = Color(0xFFA5B4FC),
                        iconTint = Color(0xFF4F46E5),
                        badgeText = "অ",
                        onClick = { onNavigate(AppScreen.LANGUAGES) }
                    )
                }

                Spacer(Modifier.height(4.dp))

                // ==================== PREMIUM FEATURES SECTION ====================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Premium Features",
                        color = NoxPalette.TextDark,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(NoxPalette.CtaGradient)
                            .noxPressable(onClick = { showProDialog = true }, pressedScale = 0.94f)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Unlock More",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // ==================== PREMIUM THEMES SHOWCASE ====================
                PremiumThemesShowcase(onClick = { onNavigate(AppScreen.THEMES) })

                // Purple Diamond Pro Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = Color(0xFF8B5CF6), spotColor = Color(0xFF6366F1))
                        .clip(RoundedCornerShape(22.dp))
                        .background(NoxPalette.ProBannerGradient)
                        .border(1.dp, Brush.linearGradient(listOf(NoxPalette.Gold.copy(alpha = 0.7f), Color(0x338B5CF6), NoxPalette.Gold.copy(alpha = 0.4f))), RoundedCornerShape(22.dp))
                        .noxPressable(onClick = { showProDialog = true }, pressedScale = 0.98f)
                        .padding(horizontal = 14.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Glowing Faceted Diamond Canvas Illustration
                        GlowingDiamondGraphic(modifier = Modifier.size(if (isCompact) 50.dp else 64.dp))

                        Spacer(Modifier.width(if (isCompact) 8.dp else 10.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf(
                                "Advanced Themes",
                                "Key Sound Effects",
                                "Emoji Suggestions",
                                "Smart Dictionary & More"
                            ).forEach { feature ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF67E8F9),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = feature,
                                        color = Color.White,
                                        fontSize = if (isCompact) 10.5.sp else 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        // Golden Go Pro Button
                        Button(
                            onClick = { showProDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NoxPalette.Gold,
                                contentColor = Color(0xFF1C1917)
                            ),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Go Pro", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // ==================== FLOATING 5-TAB GLOWING BOTTOM NAVIGATION BAR ====================
        NoxBottomBar(
            activeTab = AppScreen.HOME,
            onSelectTab = onNavigate,
            darkBackdrop = false
        )
    }

    if (showTestDialog) {
        AlertDialog(
            onDismissRequest = { showTestDialog = false },
            title = { Text("Test Nox Keyboard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Active layout: ${settings.activeLayout.displayName}. Swipe spacebar to switch English / অভ্র / প্রভাত / জাতীয়.",
                        fontSize = 13.sp,
                        color = NoxPalette.TextMuted
                    )
                    OutlinedTextField(
                        value = testInput,
                        onValueChange = { testInput = it },
                        placeholder = { Text("এখানে টাইপ করে দেখুন...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTestDialog = false }) { Text("Done") }
            }
        )
    }

    if (showProDialog) {
        AlertDialog(
            onDismissRequest = { showProDialog = false },
            title = { Text("Nox Keyboard Features") },
            text = {
                Text(
                    if (com.nox.keyboard.data.CloudThemeRepository.isConfigured()) {
                        "Typing, all Bangla layouts, Banglish engine, Theme Maker, stickers, clipboard and most premium themes are free.\n\nNox Pro unlocks the Glossy 3D collection and selected Live themes — enter your Pro code in Themes."
                    } else {
                        "All features — Bangla layouts, Banglish engine, Theme Maker, 60+ premium themes, stickers, clipboard & offline dictionary — are 100% free in Nox Keyboard!"
                    },
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showProDialog = false
                    onNavigate(AppScreen.THEMES)
                }) { Text("Explore Themes") }
            },
            dismissButton = {
                TextButton(onClick = { showProDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun HeroPhoneMockup(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .shadow(14.dp, RoundedCornerShape(18.dp), ambientColor = Color(0xFF38BDF8), spotColor = Color(0xFF9333EA))
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0E1630))
            .border(1.5.dp, Color(0xFF60A5FA).copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Light chat area inside phone
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 13.dp, topEnd = 13.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(Color(0xFFEFF4FF))
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("😊 Hello World! 👋", fontSize = 8.sp, color = Color(0xFF1E293B), modifier = Modifier.weight(1f), maxLines = 1)
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF6366F1)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(9.dp))
                }
            }
        }

        // Mini dark QWERTY keyboard inside phone
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                .background(Color(0xFF151C36))
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            MiniKeyRow(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"))
            MiniKeyRow(listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"), horizontalPad = 5)
            MiniKeyRow(listOf("⬆", "z", "x", "c", "v", "b", "n", "m", "⌫"))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                MiniKeyChip("?123", Modifier.weight(1.3f), Color(0xFF232C4B))
                MiniKeyChip("English", Modifier.weight(3.2f), Color(0xFF2B365C))
                MiniKeyChip("↵", Modifier.weight(1.3f), Color(0xFF0EA5E9))
            }
        }
    }
}

@Composable
private fun MiniKeyRow(keys: List<String>, horizontalPad: Int = 0) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        keys.forEach { k ->
            MiniKeyChip(k, Modifier.weight(1f), Color(0xFF242E4F))
        }
    }
}

@Composable
private fun MiniKeyChip(label: String, modifier: Modifier, bg: Color) {
    Box(
        modifier = modifier
            .height(15.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 7.sp, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PastelFeatureCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    gradientColors: List<Color>,
    badgeColor: Color,
    @Suppress("UNUSED_PARAMETER") iconTint: Color,
    icon: ImageVector? = null,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .height(150.dp)
            .clip(cardShape)
            .background(Brush.linearGradient(gradientColors))
            .background(
                Brush.radialGradient(
                    listOf(badgeColor.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(40f, 40f),
                    radius = 320f
                )
            )
            .border(1.dp, NoxPalette.GlassBorder, cardShape)
            .noxPressable(onClick = onClick)
            .padding(15.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NoxJewelBadge(color = badgeColor, icon = icon, badgeText = badgeText, size = 46)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.07f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = NoxPalette.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = title,
                color = NoxPalette.TextDark,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = NoxPalette.TextMuted,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PremiumThemesShowcase(onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val swatches = com.nox.keyboard.data.NoxPremiumThemes.all
        .filterIndexed { i, _ -> i % 5 == 0 }
        .take(7)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF1E1838), Color(0xFF120F24))))
            .border(1.dp, Brush.linearGradient(listOf(NoxPalette.Gold.copy(alpha = 0.55f), Color(0x22FFFFFF))), shape)
            .noxPressable(onClick = onClick, pressedScale = 0.98f)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${com.nox.keyboard.data.NoxPremiumThemes.all.size}+ Premium Themes",
                    color = NoxPalette.TextDark,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Luxe • Live animated • Glossy 3D • Bangladesh",
                    color = NoxPalette.TextMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(NoxPalette.GoldGradient)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text("NEW", color = Color(0xFF1C1408), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            swatches.forEach { pal ->
                val bg = pal.bgGradient?.takeIf { it.size >= 2 }?.map { Color(it) }
                    ?: listOf(Color(pal.keyboardBg), Color(pal.keyboardBg))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(bg))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(pal.actionKeyBg))
                    )
                }
            }
        }
    }
}

@Composable
private fun GlowingDiamondGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Glowing orbital ring
        drawOval(
            brush = Brush.linearGradient(listOf(Color(0xFFF472B6), Color(0xFF38BDF8), Color(0xFFE879F9))),
            topLeft = Offset(w * 0.04f, h * 0.34f),
            size = androidx.compose.ui.geometry.Size(w * 0.92f, h * 0.44f),
            style = Stroke(width = 3.5f)
        )

        // Outer faceted diamond silhouette
        val diamond = Path().apply {
            moveTo(w * 0.28f, h * 0.16f)
            lineTo(w * 0.72f, h * 0.16f)
            lineTo(w * 0.88f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.86f)
            lineTo(w * 0.12f, h * 0.38f)
            close()
        }
        drawPath(
            path = diamond,
            brush = Brush.linearGradient(
                listOf(Color(0xFFBAE6FD), Color(0xFF38BDF8), Color(0xFF2563EB))
            )
        )

        // Highlight facet
        val topFacet = Path().apply {
            moveTo(w * 0.28f, h * 0.16f)
            lineTo(w * 0.72f, h * 0.16f)
            lineTo(w * 0.50f, h * 0.38f)
            close()
        }
        drawPath(path = topFacet, color = Color(0xFFE0F2FE).copy(alpha = 0.85f))

        // Center sparkle facet
        val centerFacet = Path().apply {
            moveTo(w * 0.32f, h * 0.38f)
            lineTo(w * 0.68f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.86f)
            close()
        }
        drawPath(path = centerFacet, color = Color(0xFF60A5FA).copy(alpha = 0.65f))
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = Color(0xFF6D28D9)
    val inactiveColor = Color(0xFF475569)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(23.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) activeColor else inactiveColor,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) activeColor else Color.Transparent)
        )
    }
}
