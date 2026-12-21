package com.nox.keyboard.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Nox "Midnight Luxe" design system (v1.0.15).
 *
 * One dark, glassy look for the whole companion app: deep midnight page, translucent glass
 * cards with hairline borders, glowing jewel icon badges, gold premium accents and a soft
 * press-to-scale micro-interaction on every tappable card.
 *
 * Token names are kept from the old pastel kit so every screen picks up the new style
 * automatically (TextDark = primary text, the pastel lists = tinted glass gradients).
 */
object NoxPalette {
    val PageBg = Color(0xFF070A18)
    val PageBrush = Brush.verticalGradient(listOf(Color(0xFF0D1233), Color(0xFF080B1D), Color(0xFF05060F)))

    /** Primary text (name kept for compatibility). */
    val TextDark = Color(0xFFF1F4FF)
    val TextMuted = Color(0xFF9AA4C4)
    val AccentPurple = Color(0xFFA78BFA)
    val AccentIndigo = Color(0xFF818CF8)
    val AccentCyan = Color(0xFF22D3EE)
    val Gold = Color(0xFFF5C451)
    val GoldDeep = Color(0xFFE09B2D)

    val GlassFill = Color.White.copy(alpha = 0.05f)
    val GlassBorder = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f)))

    val HeaderGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF1E1760), Color(0xFF2A1A6E), Color(0xFF0E1A4F)),
        start = Offset(0f, 0f),
        end = Offset(900f, 700f)
    )

    val CtaGradient = Brush.horizontalGradient(
        listOf(Color(0xFF8B5CF6), Color(0xFF6366F1), Color(0xFF06B6D4))
    )

    val GoldGradient = Brush.horizontalGradient(listOf(Color(0xFFFDE68A), Gold, GoldDeep))

    val ProBannerGradient = Brush.linearGradient(
        listOf(Color(0xFF2A1B5E), Color(0xFF1B1F5C), Color(0xFF0F2A4D))
    )

    // Tinted glass gradients (dark) — keep their old names
    val Lavender = listOf(Color(0xFF261B4D), Color(0xFF181331))
    val Sky = listOf(Color(0xFF15264F), Color(0xFF0F1A36))
    val Mint = listOf(Color(0xFF0F302C), Color(0xFF0B1F1D))
    val Peach = listOf(Color(0xFF35221A), Color(0xFF221612))
    val Rose = listOf(Color(0xFF35182C), Color(0xFF22101D))
    val SoftWhite = listOf(Color(0xFF1B2140), Color(0xFF12162B))
}

/** Soft spring scale-down while pressed — gives every card a tactile, premium feel. */
fun Modifier.noxPressable(onClick: () -> Unit, pressedScale: Float = 0.97f): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "noxPress"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
}

/** Lightens dark brand tints so they glow on the midnight background. */
private fun glowTint(c: Color): Color = lerp(c, Color.White, 0.42f)

@Composable
fun NoxJewelBadge(
    color: Color,
    icon: ImageVector? = null,
    badgeText: String? = null,
    size: Int = 44
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.32f).dp))
            .background(Brush.linearGradient(listOf(color.copy(alpha = 0.26f), color.copy(alpha = 0.08f))))
            .border(1.dp, color.copy(alpha = 0.38f), RoundedCornerShape((size * 0.32f).dp)),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size((size * 0.5f).dp))
        } else if (badgeText != null) {
            Text(badgeText, color = color, fontSize = (size * 0.38f).sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun NoxSubScreenScaffold(
    title: String,
    subtitle: String,
    headerIcon: ImageVector,
    onBack: () -> Unit,
    activeTab: AppScreen? = null,
    onSelectTab: ((AppScreen) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoxPalette.PageBrush)
    ) {
        // Glass header with ambient glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                .background(NoxPalette.HeaderGradient)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x558B5CF6), Color.Transparent),
                        center = Offset(900f, 0f),
                        radius = 700f
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .noxPressable(onClick = onBack, pressedScale = 0.9f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = Color(0xFFB9C1E6),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(12.dp, RoundedCornerShape(15.dp), ambientColor = Color(0xFF8B5CF6), spotColor = Color(0xFF06B6D4))
                        .clip(RoundedCornerShape(15.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFF6366F1), Color(0xFF06B6D4)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = headerIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }

        if (activeTab != null && onSelectTab != null) {
            NoxBottomBar(activeTab = activeTab, onSelectTab = onSelectTab)
        }
    }
}

@Composable
fun NoxBottomBar(
    activeTab: AppScreen,
    onSelectTab: (AppScreen) -> Unit,
    @Suppress("UNUSED_PARAMETER") darkBackdrop: Boolean = true
) {
    val barShape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF05060F))
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(barShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF151A38), Color(0xFF0D1028))))
                .border(1.dp, NoxPalette.GlassBorder, barShape)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NoxBottomTab("Home", Icons.Rounded.Home, null, activeTab == AppScreen.HOME, Modifier.weight(1f)) { onSelectTab(AppScreen.HOME) }
            NoxBottomTab("Themes", Icons.Rounded.Palette, null, activeTab == AppScreen.THEMES, Modifier.weight(1f)) { onSelectTab(AppScreen.THEMES) }
            NoxBottomTab("Customize", Icons.Rounded.AutoFixHigh, null, activeTab == AppScreen.CUSTOMIZE, Modifier.weight(1f)) { onSelectTab(AppScreen.CUSTOMIZE) }
            NoxBottomTab("Fonts", null, "Aa", activeTab == AppScreen.FONTS, Modifier.weight(1f)) { onSelectTab(AppScreen.FONTS) }
            NoxBottomTab(
                "Settings",
                Icons.Rounded.Settings,
                null,
                activeTab == AppScreen.SETTINGS ||
                    activeTab == AppScreen.LANGUAGES ||
                    activeTab == AppScreen.SMART_TYPING ||
                    activeTab == AppScreen.WORD_MEMORY ||
                    activeTab == AppScreen.CLIPBOARD_SETTINGS ||
                    activeTab == AppScreen.PREFERENCES ||
                    activeTab == AppScreen.PRIVACY ||
                    activeTab == AppScreen.ABOUT ||
                    activeTab == AppScreen.CRASH_REPORTS,
                Modifier.weight(1f)
            ) { onSelectTab(AppScreen.SETTINGS) }
        }
    }
}

@Composable
private fun NoxBottomTab(
    label: String,
    icon: ImageVector?,
    badgeText: String?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = if (selected) Color.White else Color(0xFF7D87AE)
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (selected) Modifier.background(
                    Brush.verticalGradient(listOf(Color(0x558B5CF6), Color(0x2206B6D4)))
                ) else Modifier
            )
            .noxPressable(onClick = onClick, pressedScale = 0.92f),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(23.dp))
            } else if (badgeText != null) {
                Text(badgeText, color = tint, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(22.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFA78BFA), Color(0xFF22D3EE))))
            )
        }
    }
}

@Composable
fun NoxPastelCard(
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(gradientColors))
            .background(NoxPalette.GlassFill)
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                brush = if (selected) Brush.horizontalGradient(listOf(NoxPalette.AccentPurple, NoxPalette.AccentCyan))
                else NoxPalette.GlassBorder,
                shape = shape
            )
            .then(if (onClick != null) Modifier.noxPressable(onClick = onClick) else Modifier)
            .padding(16.dp)
    ) {
        Column(content = content)
    }
}

@Composable
fun NoxPillToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    gradientColors: List<Color>,
    badgeColor: Color,
    @Suppress("UNUSED_PARAMETER") iconTint: Color,
    icon: ImageVector? = null,
    badgeText: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(gradientColors))
            .background(NoxPalette.GlassFill)
            .border(1.dp, NoxPalette.GlassBorder, shape)
            .noxPressable(onClick = { onCheckedChange(!checked) }, pressedScale = 0.985f)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NoxJewelBadge(color = badgeColor, icon = icon, badgeText = badgeText)
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(1.dp))
            Text(subtitle, color = NoxPalette.TextMuted, fontSize = 12.sp, lineHeight = 15.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF7C3AED),
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color(0xFF9AA4C4),
                uncheckedTrackColor = Color(0xFF232945),
                uncheckedBorderColor = Color(0xFF353C5E)
            )
        )
    }
}

@Composable
fun NoxPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) NoxPalette.CtaGradient
                else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.04f)))
            )
            .border(1.dp, if (selected) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f), shape)
            .noxPressable(onClick = onClick, pressedScale = 0.94f)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else NoxPalette.TextDark,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NoxGradientPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = Color(0xFF8B5CF6), spotColor = Color(0xFF06B6D4))
            .clip(RoundedCornerShape(24.dp))
            .background(NoxPalette.CtaGradient)
            .noxPressable(onClick = onClick, pressedScale = 0.96f)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NoxSectionTitle(text: String, icon: ImageVector, tint: Color = NoxPalette.AccentIndigo) {
    Row(
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = glowTint(tint), modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text.uppercase(),
            color = NoxPalette.TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp
        )
    }
}

@Composable
fun NoxNavPillRow(
    title: String,
    subtitle: String,
    gradientColors: List<Color>,
    badgeColor: Color,
    @Suppress("UNUSED_PARAMETER") iconTint: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(gradientColors))
            .background(NoxPalette.GlassFill)
            .border(1.dp, NoxPalette.GlassBorder, shape)
            .noxPressable(onClick = onClick, pressedScale = 0.98f)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NoxJewelBadge(color = badgeColor, icon = icon)
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = NoxPalette.TextDark, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(1.dp))
            Text(subtitle, color = NoxPalette.TextMuted, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = NoxPalette.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
