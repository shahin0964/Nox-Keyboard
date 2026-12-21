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

    val collections: List<String> = listOf(LUXE, LIVE, GLOSSY, BANGLADESH, PASTEL)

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
        gradient: List<Long>? = null
    ): NoxThemePalette {
        val bgC = bg.toInt()
        val keyC = key.toInt()
        val accentC = accent.toInt()
        val glowC = glow?.toInt() ?: blend(accentC, Color.WHITE, 0.35f)
        val darkKeys = luminance(keyC) < 0.55
        val darkBg = luminance(bgC) < 0.5
        val text = if (darkKeys) 0xFFF8FAFC.toInt() else 0xFF111827.toInt()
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
            collection = collection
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

    val all: List<NoxThemePalette> = luxe + live + glossy3d + bangladesh + pastel

    /**
     * Pro themes: the Glossy 3D collection + a few Live favourites. They can always be previewed;
     * applying needs a Nox Pro redeem code — but only when the cloud backend is configured
     * (CLOUD_API_URL set at build time). Without a backend everything stays free.
     */
    private val proLiveIds = setOf(
        "pr_synthwave", "pr_retro_sunset", "pr_northern_lights", "pr_polar_aurora", "pr_valentine", "pr_golden_fireflies"
    )

    fun isPro(id: String): Boolean = byId[id]?.let { it.collection == GLOSSY || it.id in proLiveIds } ?: false

    val byId: Map<String, NoxThemePalette> = all.associateBy { it.id }

    fun inCollection(collection: String?): List<NoxThemePalette> =
        if (collection == null) all else all.filter { it.collection == collection }
}
