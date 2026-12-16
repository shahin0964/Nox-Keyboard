package com.nox.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object NoxPalette {
    val PageBg = Color(0xFFF3F6FF)
    val TextDark = Color(0xFF111827)
    val TextMuted = Color(0xFF475569)
    val AccentPurple = Color(0xFF6D28D9)
    val AccentIndigo = Color(0xFF4F46E5)
    val AccentCyan = Color(0xFF06B6D4)

    val HeaderGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0A1445),
            Color(0xFF1D35B8),
            Color(0xFF4C1D95),
            Color(0xFF0E1B4D)
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 700f)
    )

    val CtaGradient = Brush.horizontalGradient(
        listOf(Color(0xFF06B6D4), Color(0xFF6366F1), Color(0xFFA855F7))
    )

    val ProBannerGradient = Brush.horizontalGradient(
        listOf(Color(0xFF6D28D9), Color(0xFF4F46E5), Color(0xFF4338CA))
    )

    val Lavender = listOf(Color(0xFFF6E3FF), Color(0xFFEAD0FF))
    val Sky = listOf(Color(0xFFDFF1FF), Color(0xFFC9E5FF))
    val Mint = listOf(Color(0xFFDCF9EA), Color(0xFFC5F3DC))
    val Peach = listOf(Color(0xFFFFEDE0), Color(0xFFFFDFC7))
    val Rose = listOf(Color(0xFFFFE4F0), Color(0xFFFBCFE8))
    val SoftWhite = listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFF))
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
            .background(NoxPalette.PageBg)
    ) {
        // Curved Midnight-Blue/Purple Glowing Header matching Home
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(NoxPalette.HeaderGradient)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Translucent pill back button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = Color(0xFFC7D2FE),
                        fontSize = 12.sp
                    )
                }

                // Glowing rounded icon badge
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFA855F7), Color(0xFF3B82F6), Color(0xFF06B6D4))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }

        // Scrollable Body (responsive max-width for tablets/landscape + IME-safe padding)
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
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }

        // Optional shared Bottom Navigation Bar
        if (activeTab != null && onSelectTab != null) {
            NoxBottomBar(activeTab = activeTab, onSelectTab = onSelectTab)
        }
    }
}

@Composable
fun NoxBottomBar(
    activeTab: AppScreen,
    onSelectTab: (AppScreen) -> Unit,
    darkBackdrop: Boolean = false
) {
    val barShape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (darkBackdrop) Color(0xFF070C24) else NoxPalette.PageBg)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(barShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF09123B), Color(0xFF101F5C), Color(0xFF0A1442))
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0x553B82F6), Color(0x88A855F7), Color(0x553B82F6))
                    ),
                    shape = barShape
                ),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NoxBottomTab(
                label = "Home",
                icon = Icons.Rounded.Home,
                selected = activeTab == AppScreen.HOME,
                modifier = Modifier.weight(1f)
            ) { onSelectTab(AppScreen.HOME) }

            NoxBottomTab(
                label = "Themes",
                icon = Icons.Rounded.Palette,
                selected = activeTab == AppScreen.THEMES,
                modifier = Modifier.weight(1f)
            ) { onSelectTab(AppScreen.THEMES) }

            NoxBottomTab(
                label = "Customize",
                icon = Icons.Rounded.AutoFixHigh,
                selected = activeTab == AppScreen.CUSTOMIZE,
                modifier = Modifier.weight(1f)
            ) { onSelectTab(AppScreen.CUSTOMIZE) }

            NoxBottomTab(
                label = "Fonts",
                badgeText = "Aa",
                selected = activeTab == AppScreen.FONTS,
                modifier = Modifier.weight(1f)
            ) { onSelectTab(AppScreen.FONTS) }

            NoxBottomTab(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                selected = activeTab == AppScreen.SETTINGS ||
                    activeTab == AppScreen.LANGUAGES ||
                    activeTab == AppScreen.SMART_TYPING ||
                    activeTab == AppScreen.WORD_MEMORY ||
                    activeTab == AppScreen.CLIPBOARD_SETTINGS ||
                    activeTab == AppScreen.PREFERENCES ||
                    activeTab == AppScreen.PRIVACY ||
                    activeTab == AppScreen.ABOUT,
                modifier = Modifier.weight(1f)
            ) { onSelectTab(AppScreen.SETTINGS) }
        }
    }
}

@Composable
private fun NoxBottomTab(
    label: String,
    icon: ImageVector? = null,
    badgeText: String? = null,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val activePillShape = RoundedCornerShape(22.dp)
    val tint = if (selected) Color.White else Color(0xFFC7D2FE)

    Box(
        modifier = modifier
            .height(68.dp)
            .clip(activePillShape)
            .then(
                if (selected) {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF4C1D95).copy(alpha = 0.85f), Color(0xFF6D28D9).copy(alpha = 0.92f), Color(0xFF3B0764).copy(alpha = 0.9f))
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(listOf(Color(0xAAE879F9), Color(0x5538BDF8))),
                            shape = activePillShape
                        )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
            } else if (badgeText != null) {
                Text(
                    text = badgeText,
                    color = tint,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Neon magenta bottom highlight bar on active tab (matching Image 2)
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(38.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFFE879F9), Color(0xFFF0ABFC), Color(0xFFE879F9)))
                    )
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
            .background(Color(0x220F172A))
            .padding(bottom = 3.5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.linearGradient(gradientColors))
                .border(
                    width = if (selected) 2.dp else 1.2.dp,
                    brush = if (selected) Brush.horizontalGradient(listOf(NoxPalette.AccentPurple, NoxPalette.AccentCyan))
                    else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.2f))),
                    shape = shape
                )
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(16.dp)
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun NoxPillToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    gradientColors: List<Color>,
    badgeColor: Color,
    iconTint: Color,
    icon: ImageVector? = null,
    badgeText: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0x220F172A))
            .padding(bottom = 3.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.linearGradient(gradientColors))
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.2f))),
                    shape = shape
                )
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x22000000))
                    .padding(bottom = 2.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(badgeColor)
                        .border(1.2.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (icon != null) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                    } else if (badgeText != null) {
                        Text(badgeText, color = iconTint, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = NoxPalette.TextMuted, fontSize = 12.sp, lineHeight = 15.sp)
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = NoxPalette.AccentPurple,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFFCBD5E1),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
fun NoxPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) NoxPalette.CtaGradient
                else Brush.horizontalGradient(listOf(Color.White, Color(0xFFF1F5F9)))
            )
            .then(
                if (!selected) Modifier.border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(50))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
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
            .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x446366F1), spotColor = Color(0x446366F1))
            .clip(RoundedCornerShape(24.dp))
            .background(NoxPalette.CtaGradient)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NoxSectionTitle(text: String, icon: ImageVector, tint: Color = Color(0xFF283556)) {
    Row(
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = NoxPalette.TextDark, fontSize = 16.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NoxNavPillRow(
    title: String,
    subtitle: String,
    gradientColors: List<Color>,
    badgeColor: Color,
    iconTint: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0x220F172A))
            .padding(bottom = 3.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.linearGradient(gradientColors))
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.2f))),
                    shape = shape
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x22000000))
                    .padding(bottom = 2.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(badgeColor)
                        .border(1.2.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(23.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = NoxPalette.TextDark, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = NoxPalette.TextMuted, fontSize = 12.sp, lineHeight = 15.sp)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.75f))
                    .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = NoxPalette.TextDark,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
