package com.nox.keyboard.data

import android.graphics.Color

/**
 * Nox Premium Theme Collection (v1.0.15).
 *
 * Every theme is described by a few base colors; the rest of the palette (pressed keys,
 * function keys, hints, popups, suggestion chip…) is derived so all themes stay readable.
 *
 * Animated styles drawn by NoxCanvasKeyboardView:
 *  stars, synthwave, borealis, bubbles, snow, hearts, fireflies, and "orb" (soft glowing orbs).
 */
object NoxPremiumThemes {

    const val LUXE = "Luxe"
    const val LIVE = "Live"
    const val GLOSSY = "Glossy 3D"
    const val BANGLADESH = "Bangladesh"
    const val PASTEL = "Pastel"
    const val NEON = "Neon Glow"

    val collections: List<String> = listOf(NEON, LUXE, LIVE, GLOSSY, BANGLADESH, PASTEL)

    private fun luminance(c: Int): Double =
        (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0

    private fun blend(from: Int, to: Int, ratio: Float): Int {
        val inv = 1f - ratio
        return Color.rgb(
            (Color.red(from) * inv + Color.red(to) * ratio).toInt().coerceIn(0, 255),
            (Color.green(from) * inv + Color.green(to) * ratio).toInt().coerceIn(0, 255),
            (Color.blue(from) * inv + Color.blue(to) * ratio).toInt().coerceIn(0, 255)
        )
    }

    private fun alpha(c: Int, a: Int): Int = (c and 0x00FFFFFF) or (a shl 24)

    private fun theme(
        id: String,
        name: String,
        collection: String,
        bg: Long,
        key: Long,
        accent: Long,
        glow: Long? = null,
        style: String? = null,
        glossy: Boolean = false,
        gradient: List<Long>? = null,
        neon: Long? = null,
        rainbow: Boolean = false,
        textColor: Long? = null
    ): NoxThemePalette {
        val bgC = bg.toInt()
        val keyC = key.toInt()
        val accentC = accent.toInt()
        val glowC = glow?.toInt() ?: blend(accentC, Color.WHITE, 0.35f)
        val darkKeys = luminance(keyC) < 0.55
        val darkBg = luminance(bgC) < 0.5
        val text = textColor?.toInt() ?: if (darkKeys) 0xFFF8FAFC.toInt() else 0xFF111827.toInt()
        val hint = if (darkKeys) blend(glowC, Color.WHITE, 0.45f) else blend(text, keyC, 0.45f)
        val func = blend(bgC, keyC, 0.62f)
        val translucent = style != null
        return NoxThemePalette(
            id = id,
            name = name,
            keyboardBg = bgC,
            topBarBg = blend(bgC, Color.BLACK, if (darkBg) 0.18f else 0.05f),
            keyBg = if (translucent) alpha(keyC, 0xCC) else keyC,
            keyPressedBg = blend(keyC, accentC, 0.42f),
            functionalKeyBg = if (translucent) alpha(func, 0xCC) else func,
            actionKeyBg = accentC,
            actionKeyText = if (luminance(accentC) < 0.6) Color.WHITE else 0xFF111827.toInt(),
            keyText = text,
            hintText = hint,
            dividerColor = glowC,
            popupBg = blend(keyC, accentC, 0.55f),
            popupText = if (luminance(blend(keyC, accentC, 0.55f)) < 0.55) Color.WHITE else 0xFF111827.toInt(),
            suggestionPrimaryBg = blend(bgC, accentC, 0.28f),
            isDark = darkKeys,
            animatedStyle = style,
            is3d = style != null || glossy,
            isPure3dGlossy = glossy,
            bgGradient = gradient?.map { it.toInt() },
            collection = collection,
            neonGlow = neon?.toInt(),
            neonRainbow = rainbow
        )
    }

    // ==================== LUXE (static gradient, premium materials) ====================
    private val luxe = listOf(
        theme("pr_royal_velvet", "Royal Velvet", LUXE, 0xFF1A0B2E, 0xFF2E1650, 0xFFD4AF37, 0xFFF5D27A, gradient = listOf(0xFF2A0F4A, 0xFF12061F)),
        theme("pr_rose_gold", "Rose Gold", LUXE, 0xFFF7E1DC, 0xFFFFF6F3, 0xFFB76E79, 0xFFE8B4A6, gradient = listOf(0xFFFBE9E4, 0xFFEFC9BF)),
        theme("pr_champagne", "Champagne", LUXE, 0xFFF3E9D2, 0xFFFFFBF0, 0xFFB08D57, 0xFFD9C08F, gradient = listOf(0xFFF8F0DD, 0xFFE8D8B5)),
        theme("pr_obsidian_gold", "Obsidian Gold", LUXE, 0xFF0B0B0D, 0xFF1C1C21, 0xFFE6B422, 0xFFFFD666, gradient = listOf(0xFF17171C, 0xFF050506)),
        theme("pr_black_pearl", "Black Pearl", LUXE, 0xFF0E1116, 0xFF20252E, 0xFFE2E8F0, 0xFF94A3B8, gradient = listOf(0xFF1B2029, 0xFF07090C)),
        theme("pr_sapphire_night", "Sapphire Night", LUXE, 0xFF071334, 0xFF12245C, 0xFF3B82F6, 0xFF93C5FD, gradient = listOf(0xFF0B1D4F, 0xFF040A1E)),
        theme("pr_emerald_crown", "Emerald Crown", LUXE, 0xFF04251B, 0xFF0B3D2E, 0xFFD4AF37, 0xFF34D399, gradient = listOf(0xFF07362A, 0xFF02140E)),
        theme("pr_amethyst_dusk", "Amethyst Dusk", LUXE, 0xFF1F1033, 0xFF34205A, 0xFFC084FC, 0xFFF0ABFC, gradient = listOf(0xFF2D1650, 0xFF120820)),
        theme("pr_marble_white", "Marble White", LUXE, 0xFFE9ECEF, 0xFFFFFFFF, 0xFF1F2937, 0xFF9CA3AF, gradient = listOf(0xFFF5F6F8, 0xFFDDE1E6)),
        theme("pr_mocha", "Mocha Latte", LUXE, 0xFF2B1D16, 0xFF4A3428, 0xFFD6A77A, 0xFFF1D3B3, gradient = listOf(0xFF3A271D, 0xFF1A110C)),
        theme("pr_tokyo_night", "Tokyo Night", LUXE, 0xFF1A1B26, 0xFF24283B, 0xFF7AA2F7, 0xFFBB9AF7, gradient = listOf(0xFF1F2335, 0xFF16161E)),
        theme("pr_nordic_frost", "Nordic Frost", LUXE, 0xFF2E3440, 0xFF3B4252, 0xFF88C0D0, 0xFF8FBCBB, gradient = listOf(0xFF343B48, 0xFF262B35)),
        theme("pr_cherry_cola", "Cherry Cola", LUXE, 0xFF22070C, 0xFF3F0E18, 0xFFE11D48, 0xFFFDA4AF, gradient = listOf(0xFF3A0A14, 0xFF140306)),
        theme("pr_titanium", "Titanium", LUXE, 0xFF1E2228, 0xFF323842, 0xFF60A5FA, 0xFFCBD5E1, gradient = listOf(0xFF2A3038, 0xFF15181C)),
        theme("pr_copper", "Copper Glow", LUXE, 0xFF1D120D, 0xFF3A2418, 0xFFEA8A4B, 0xFFFDBA74, gradient = listOf(0xFF2E1C13, 0xFF120B08)),
        theme("pr_ocean_ink", "Ocean Ink", LUXE, 0xFF03191E, 0xFF0B2F36, 0xFF2DD4BF, 0xFF67E8F9, gradient = listOf(0xFF062830, 0xFF020F12))
    )

    // ==================== LIVE (animated backgrounds) ====================
    private val live = listOf(
        theme("pr_galaxy", "Galaxy", LIVE, 0xFF070720, 0xFF1A1A44, 0xFF8B5CF6, 0xFF38BDF8, style = "stars", gradient = listOf(0xFF130B3A, 0xFF04040F)),
        theme("pr_deep_space", "Deep Space", LIVE, 0xFF02040C, 0xFF141A2B, 0xFF38BDF8, 0xFF818CF8, style = "stars"),
        theme("pr_starry_gold", "Starry Gold", LIVE, 0xFF0C0A14, 0xFF231D2E, 0xFFF5C451, 0xFFFDE68A, style = "stars", gradient = listOf(0xFF1C1430, 0xFF07060B)),
        theme("pr_synthwave", "Neon Synthwave", LIVE, 0xFF140A2A, 0xFF2A1450, 0xFFFF2E97, 0xFF22D3EE, style = "synthwave", gradient = listOf(0xFF2B0B4D, 0xFF0B0418)),
        theme("pr_retro_sunset", "Retro Sunset", LIVE, 0xFF1F0A1F, 0xFF3B1236, 0xFFFB923C, 0xFFF472B6, style = "synthwave", gradient = listOf(0xFF3A0F36, 0xFF12050F)),
        theme("pr_northern_lights", "Northern Lights", LIVE, 0xFF04121C, 0xFF0D2533, 0xFF34D399, 0xFF22D3EE, style = "borealis", gradient = listOf(0xFF062033, 0xFF020A10)),
        theme("pr_polar_aurora", "Polar Aurora", LIVE, 0xFF0A0F24, 0xFF18204A, 0xFFA78BFA, 0xFF2DD4BF, style = "borealis", gradient = listOf(0xFF141B45, 0xFF050816)),
        theme("pr_ocean_bubbles", "Ocean Bubbles", LIVE, 0xFF032B44, 0xFF0B4566, 0xFF38BDF8, 0xFFBAE6FD, style = "bubbles", gradient = listOf(0xFF064A6E, 0xFF02182A)),
        theme("pr_bubblegum", "Bubblegum Pop", LIVE, 0xFF3A0F3A, 0xFF5A1D5A, 0xFFF472B6, 0xFFC4B5FD, style = "bubbles", gradient = listOf(0xFF5B1660, 0xFF1F0720)),
        theme("pr_winter_snow", "Winter Snow", LIVE, 0xFF0F2236, 0xFF1D3A57, 0xFF7DD3FC, 0xFFE0F2FE, style = "snow", gradient = listOf(0xFF1E3A5F, 0xFF081422)),
        theme("pr_snowy_night", "Snowy Night", LIVE, 0xFF0B0D1A, 0xFF1C2033, 0xFFA5B4FC, 0xFFE2E8F0, style = "snow"),
        theme("pr_valentine", "Valentine", LIVE, 0xFF2A0614, 0xFF4A0E26, 0xFFFF4D8D, 0xFFFDA4AF, style = "hearts", gradient = listOf(0xFF4A0A24, 0xFF16030A)),
        theme("pr_pink_love", "Pink Love", LIVE, 0xFFFCE7F3, 0xFFFFF5FA, 0xFFEC4899, 0xFFF9A8D4, style = "hearts", gradient = listOf(0xFFFDF2F8, 0xFFFBCFE8)),
        theme("pr_firefly_forest", "Firefly Forest", LIVE, 0xFF04160E, 0xFF0D2A1C, 0xFFA3E635, 0xFF4ADE80, style = "fireflies", gradient = listOf(0xFF0A2A1A, 0xFF020A06)),
        theme("pr_golden_fireflies", "Golden Fireflies", LIVE, 0xFF120D04, 0xFF2A2010, 0xFFFBBF24, 0xFFFDE68A, style = "fireflies", gradient = listOf(0xFF241A08, 0xFF080502)),
        theme("pr_lava_lamp", "Lava Lamp", LIVE, 0xFF1A0505, 0xFF3A0D0D, 0xFFF97316, 0xFFEF4444, style = "orb"),
        theme("pr_cyber_mint", "Cyber Mint", LIVE, 0xFF04161A, 0xFF0C2B33, 0xFF2DD4BF, 0xFFA3E635, style = "orb"),
        theme("pr_ultraviolet", "Ultraviolet", LIVE, 0xFF0E0624, 0xFF221046, 0xFF8B5CF6, 0xFFEC4899, style = "orb")
    )

    // ==================== GLOSSY 3D (floating glossy keys) ====================
    private val glossy3d = listOf(
        theme("pr_g_sapphire", "Sapphire 3D", GLOSSY, 0xFF06122E, 0xFF1E3A8A, 0xFF3B82F6, 0xFF93C5FD, style = "orb", glossy = true),
        theme("pr_g_emerald", "Emerald 3D", GLOSSY, 0xFF03170F, 0xFF065F46, 0xFF10B981, 0xFF6EE7B7, style = "orb", glossy = true),
        theme("pr_g_amethyst", "Amethyst 3D", GLOSSY, 0xFF12071F, 0xFF5B21B6, 0xFFA855F7, 0xFFE9D5FF, style = "orb", glossy = true),
        theme("pr_g_onyx", "Onyx 3D", GLOSSY, 0xFF050506, 0xFF27272A, 0xFFF4F4F5, 0xFFA1A1AA, glossy = true, gradient = listOf(0xFF18181B, 0xFF020202)),
        theme("pr_g_rose", "Rose Quartz 3D", GLOSSY, 0xFF2A0F1C, 0xFF9D3D64, 0xFFF9A8D4, 0xFFFBCFE8, style = "orb", glossy = true),
        theme("pr_g_copper", "Copper 3D", GLOSSY, 0xFF1A0E07, 0xFF7C3E1D, 0xFFF59E0B, 0xFFFDBA74, style = "orb", glossy = true),
        theme("pr_g_ice", "Ice Crystal 3D", GLOSSY, 0xFFDCEFFB, 0xFFFFFFFF, 0xFF0EA5E9, 0xFF7DD3FC, glossy = true, gradient = listOf(0xFFEAF6FE, 0xFFC7E4F7)),
        theme("pr_g_mint", "Mint Candy 3D", GLOSSY, 0xFFD9F7EC, 0xFFFFFFFF, 0xFF10B981, 0xFF6EE7B7, glossy = true, gradient = listOf(0xFFE8FBF4, 0xFFC4F0DF)),
        theme("pr_g_peach", "Peach Glass 3D", GLOSSY, 0xFFFFE6D5, 0xFFFFFBF8, 0xFFF97316, 0xFFFDBA74, glossy = true, gradient = listOf(0xFFFFF0E6, 0xFFFFD5BC)),
        theme("pr_g_neon", "Neon Candy 3D", GLOSSY, 0xFF0A0418, 0xFF3B0D6E, 0xFF22D3EE, 0xFFF0ABFC, style = "orb", glossy = true)
    )

    // ==================== BANGLADESH SPECIALS ====================
    private val bangladesh = listOf(
        theme("pr_bd_lal_sobuj", "লাল-সবুজ", BANGLADESH, 0xFF003D2B, 0xFF006A4E, 0xFFF42A41, 0xFFFF6B7A, style = "orb", gradient = listOf(0xFF00563F, 0xFF00261B)),
        theme("pr_bd_shapla", "শাপলা", BANGLADESH, 0xFFFCE4EC, 0xFFFFF7FA, 0xFFD81B60, 0xFFF48FB1, gradient = listOf(0xFFFDEEF3, 0xFFF8C8D8)),
        theme("pr_bd_sundarban", "সুন্দরবন", BANGLADESH, 0xFF0B2414, 0xFF173B22, 0xFFF59E0B, 0xFF84CC16, style = "fireflies", gradient = listOf(0xFF12361F, 0xFF051209)),
        theme("pr_bd_padma", "পদ্মা", BANGLADESH, 0xFF06243A, 0xFF0E3B5C, 0xFF38BDF8, 0xFFBAE6FD, style = "bubbles", gradient = listOf(0xFF0B3A5E, 0xFF031524)),
        theme("pr_bd_krishnochura", "কৃষ্ণচূড়া", BANGLADESH, 0xFF2B0A06, 0xFF4A140C, 0xFFEF4444, 0xFFFB923C, style = "orb", gradient = listOf(0xFF4A1208, 0xFF180502)),
        theme("pr_bd_cox", "কক্সবাজার", BANGLADESH, 0xFFE0F2FE, 0xFFFFFFFF, 0xFF0284C7, 0xFFF59E0B, gradient = listOf(0xFFE0F7FF, 0xFFFDE7C3)),
        theme("pr_bd_boishakh", "বৈশাখ", BANGLADESH, 0xFFFFF4E0, 0xFFFFFFFF, 0xFFDC2626, 0xFFF59E0B, gradient = listOf(0xFFFFF7E8, 0xFFFDE2C0)),
        theme("pr_bd_chandni", "চাঁদনী রাত", BANGLADESH, 0xFF070B1F, 0xFF151C3D, 0xFFFDE68A, 0xFFE0E7FF, style = "stars")
    )

    // ==================== PASTEL (soft light themes) ====================
    private val pastel = listOf(
        theme("pr_p_lilac", "Lilac Mist", PASTEL, 0xFFEDE4FF, 0xFFFFFFFF, 0xFF8B5CF6, gradient = listOf(0xFFF3EDFF, 0xFFE0D4FF)),
        theme("pr_p_mint", "Mint Glass", PASTEL, 0xFFDDF8EE, 0xFFFFFFFF, 0xFF0F9F75, gradient = listOf(0xFFEBFCF5, 0xFFCDF1E3)),
        theme("pr_p_peach", "Peach Fuzz", PASTEL, 0xFFFFE9DC, 0xFFFFFFFF, 0xFFF26B3A, gradient = listOf(0xFFFFF2EA, 0xFFFFDCC8)),
        theme("pr_p_sky", "Baby Sky", PASTEL, 0xFFDDEEFF, 0xFFFFFFFF, 0xFF2563EB, gradient = listOf(0xFFEAF4FF, 0xFFCBE2FF)),
        theme("pr_p_lemon", "Lemon Sorbet", PASTEL, 0xFFFFF7D1, 0xFFFFFFFF, 0xFFCA8A04, gradient = listOf(0xFFFFFBE6, 0xFFFDEDB0)),
        theme("pr_p_blush", "Blush", PASTEL, 0xFFFFE4EC, 0xFFFFFFFF, 0xFFE11D74, gradient = listOf(0xFFFFF0F5, 0xFFFFD3E2)),
        theme("pr_p_sand", "Sandstone", PASTEL, 0xFFEFE6D8, 0xFFFFFCF7, 0xFF9A6B3F, gradient = listOf(0xFFF6F0E6, 0xFFE4D6C1)),
        theme("pr_p_cloud", "Cloud Grey", PASTEL, 0xFFE5E7EB, 0xFFFFFFFF, 0xFF374151, gradient = listOf(0xFFF1F2F4, 0xFFD9DCE1))
    )

    // ==================== NEON GLOW (v1.2.0 — glowing key outlines, all PRO) ====================
    private val neon = listOf(
        // Hero-inspired colour moods (original designs, no characters or logos)
        theme("pr_n_crimson_web", "Crimson Web", NEON, 0xFF0E0204, 0xFF1A0508, 0xFFFF1E2D, 0xFFFF4D57, style = "spider", gradient = listOf(0xFF2A0509, 0xFF070102), neon = 0xFFFF2233, textColor = 0xFFFFE4E6),
        theme("pr_n_violet_storm", "Violet Storm", NEON, 0xFF0A0416, 0xFF150A2A, 0xFF9D4DFF, 0xFFC4A1FF, style = "orb", gradient = listOf(0xFF1C0B3A, 0xFF05020C), neon = 0xFF8B3DFF, textColor = 0xFFF3E8FF),
        theme("pr_n_red_gold", "Red Gold Tech", NEON, 0xFF120305, 0xFF2A070B, 0xFFF5B83D, 0xFFFFD27A, style = "orb", gradient = listOf(0xFF3A080E, 0xFF0B0203), neon = 0xFFFF3B30, textColor = 0xFFFFF4E0),
        theme("pr_n_navy_star", "Navy Star", NEON, 0xFF030B1E, 0xFF0A1838, 0xFF2F7BFF, 0xFFE2E8F0, style = "stars", gradient = listOf(0xFF0A1D4A, 0xFF02060F), neon = 0xFF2F86FF, textColor = 0xFFEFF6FF),
        theme("pr_n_emerald_gold", "Emerald Gold", NEON, 0xFF021208, 0xFF061F10, 0xFFE8B931, 0xFF4ADE80, style = "fireflies", gradient = listOf(0xFF07301A, 0xFF010804), neon = 0xFF1FFF6A, textColor = 0xFFDCFCE7),
        theme("pr_n_golden_neon", "Golden Neon", NEON, 0xFF0D0A02, 0xFF1C1604, 0xFFFFD21F, 0xFFFFE98A, style = "orb", gradient = listOf(0xFF2A2005, 0xFF060401), neon = 0xFFFFCC00, textColor = 0xFFFFF7D6),
        theme("pr_n_thunder_blue", "Thunder Blue", NEON, 0xFF020A1A, 0xFF071733, 0xFF29B6FF, 0xFF7DD3FC, style = "lightning", gradient = listOf(0xFF06224A, 0xFF01050D), neon = 0xFF1EA7FF, textColor = 0xFFE0F2FE),
        // Neon frame collection
        theme("pr_n_red_neon", "Red Neon", NEON, 0xFF0A0A0C, 0xFF16161A, 0xFFFF1F3D, 0xFFFF6B7D, gradient = listOf(0xFF1A0A0D, 0xFF050506), neon = 0xFFFF1F3D),
        theme("pr_n_blue_neon", "Blue Neon", NEON, 0xFF030A1A, 0xFF0B1630, 0xFF1E90FF, 0xFF7CC4FF, gradient = listOf(0xFF0A1A3C, 0xFF02060E), neon = 0xFF1E90FF),
        theme("pr_n_royal_gold", "Royal Gold", NEON, 0xFF0A0804, 0xFF17130A, 0xFFE9B949, 0xFFFFE08A, gradient = listOf(0xFF231B09, 0xFF050402), neon = 0xFFE6B13E, textColor = 0xFFFFF1C9),
        theme("pr_n_lavender_bloom", "Lavender Blossom", NEON, 0xFFD9C8FA, 0xFFF4EEFF, 0xFF8B5CF6, 0xFFC4B5FD, style = "sakura", gradient = listOf(0xFFE9DFFF, 0xFFC9B3F5), neon = 0xFFB794F6, textColor = 0xFF5B21B6),
        theme("pr_n_rgb", "RGB Gamer", NEON, 0xFF05050A, 0xFF101018, 0xFF14F1D9, 0xFFFF3DF0, style = "orb", gradient = listOf(0xFF0E0E1C, 0xFF030305), neon = 0xFFFF3DF0, rainbow = true),
        theme("pr_n_ice_crystal", "Ice Crystal", NEON, 0xFF0B3B73, 0xFF1D5FA8, 0xFF38BDF8, 0xFFE0F2FE, style = "snow", gradient = listOf(0xFF1B5FAE, 0xFF07264D), neon = 0xFFBDE6FF, textColor = 0xFFFFFFFF),
        theme("pr_n_green_neon", "Green Neon", NEON, 0xFF030C05, 0xFF0B160D, 0xFF22E55B, 0xFF86FFA8, gradient = listOf(0xFF0A2410, 0xFF010402), neon = 0xFF1EEA55),
        theme("pr_n_marble_gold", "Marble Gold", NEON, 0xFFF4F1EA, 0xFFFFFDF8, 0xFFC9A24A, 0xFFE6CF8F, gradient = listOf(0xFFFBF9F4, 0xFFE7E1D3), neon = 0xFFD4AF37, textColor = 0xFF1F1A10),
        theme("pr_n_galaxy_purple", "Galaxy Purple", NEON, 0xFF0B0623, 0xFF1A1145, 0xFF8B5CF6, 0xFF60A5FA, style = "stars", gradient = listOf(0xFF2A1466, 0xFF050214), neon = 0xFF7C5CFF)
    )

    // ==================== GEL 3D (v1.2.0 — glossy gel keys, all PRO) ====================
    private val gel3d = listOf(
        theme("pr_g_ocean_gel", "Ocean Gel 3D", GLOSSY, 0xFF081A2E, 0xFF14304F, 0xFF0EA5E9, 0xFF38BDF8, glossy = true, gradient = listOf(0xFF10304F, 0xFF050F1C)),
        theme("pr_g_carbon", "Carbon 3D", GLOSSY, 0xFF111214, 0xFF26282C, 0xFF6B7280, 0xFFD1D5DB, glossy = true, gradient = listOf(0xFF1F2124, 0xFF0A0A0B)),
        theme("pr_g_pure_white", "Pure White 3D", GLOSSY, 0xFFE6E9EE, 0xFFFFFFFF, 0xFF1A73E8, 0xFF93C5FD, glossy = true, gradient = listOf(0xFFF3F5F8, 0xFFD9DEE5)),
        theme("pr_g_purple_gel", "Purple Gel 3D", GLOSSY, 0xFF140A24, 0xFF2D1A4A, 0xFF9333EA, 0xFFE879F9, glossy = true, gradient = listOf(0xFF27134A, 0xFF0A0514)),
        theme("pr_g_green_gel", "Green Gel 3D", GLOSSY, 0xFF04200F, 0xFF0B3D1E, 0xFF22C55E, 0xFF86EFAC, style = "orb", glossy = true, gradient = listOf(0xFF0A3A1C, 0xFF021006)),
        theme("pr_g_red_gel", "Red Gel 3D", GLOSSY, 0xFF1C0607, 0xFF33100F, 0xFFEF2B2D, 0xFFFCA5A5, glossy = true, gradient = listOf(0xFF2E0B0C, 0xFF0D0303)),
        theme("pr_g_caramel", "Caramel Cream 3D", GLOSSY, 0xFFE8D3B0, 0xFFFFF4E0, 0xFF3B2A1C, 0xFFB98B54, glossy = true, gradient = listOf(0xFFF3E4C9, 0xFFDABF92)),
        theme("pr_g_graphite", "Graphite Stone 3D", GLOSSY, 0xFF1A1B1E, 0xFF34363B, 0xFF9CA3AF, 0xFFE5E7EB, glossy = true, gradient = listOf(0xFF2A2C30, 0xFF101113)),
        theme("pr_g_cosmic", "Cosmic Blue 3D", GLOSSY, 0xFF0A1240, 0xFF1A2A7A, 0xFF7C3AED, 0xFF60A5FA, style = "orb", glossy = true, gradient = listOf(0xFF1F2D8F, 0xFF3B0F5C))
    )

    val all: List<NoxThemePalette> = neon + luxe + live + glossy3d + gel3d + bangladesh + pastel

    /**
     * Pro themes: the Glossy 3D collection + a few Live favourites. They can always be previewed;
     * applying needs a Nox Pro redeem code — but only when the cloud backend is configured
     * (CLOUD_API_URL set at build time). Without a backend everything stays free.
     */
    private val proLiveIds = setOf(
        "pr_synthwave", "pr_retro_sunset", "pr_northern_lights", "pr_polar_aurora", "pr_valentine", "pr_golden_fireflies"
    )

    fun isPro(id: String): Boolean = byId[id]?.let { it.collection == GLOSSY || it.collection == NEON || it.id in proLiveIds } ?: false

    /** Every PRO theme, in a stable order (used for the free "theme of the day"). */
    val proThemes: List<NoxThemePalette> by lazy { all.filter { isPro(it.id) } }

    /**
     * One PRO theme is free for everyone each day (changes at midnight, phone time).
     * Applying it keeps it — like a gift — even after the day is over.
     */
    fun dailyFreeThemeId(nowMs: Long = System.currentTimeMillis()): String? {
        val list = proThemes
        if (list.isEmpty()) return null
        val tz = java.util.TimeZone.getDefault()
        val localDay = (nowMs + tz.getOffset(nowMs)) / 86_400_000L
        return list[(localDay % list.size).toInt()].id
    }

    val byId: Map<String, NoxThemePalette> = all.associateBy { it.id }

    fun inCollection(collection: String?): List<NoxThemePalette> =
        if (collection == null) all else all.filter { it.collection == collection }
}
