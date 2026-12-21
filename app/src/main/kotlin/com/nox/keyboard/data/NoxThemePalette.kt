package com.nox.keyboard.data

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build

data class NoxThemePalette(
    val id: String,
    val name: String,
    val keyboardBg: Int,
    val topBarBg: Int,
    val keyBg: Int,
    val keyPressedBg: Int,
    val functionalKeyBg: Int,
    val actionKeyBg: Int,
    val actionKeyText: Int,
    val keyText: Int,
    val hintText: Int,
    val dividerColor: Int,
    val popupBg: Int,
    val popupText: Int,
    val suggestionPrimaryBg: Int,
    val keyBorders: Boolean = true,
    val isDark: Boolean = false,
    val animatedStyle: String? = null, // "aurora", "cyber", "sunset", "emerald", "crystal", "gold", "ruby", "pearl"
    val is3d: Boolean = false,
    val isPure3dGlossy: Boolean = false,
    /** Optional static gradient drawn behind the keys (premium themes). */
    val bgGradient: List<Int>? = null,
    /** Premium collection name ("Luxe", "Live", "Glossy 3D", "Bangladesh", "Pastel", "Neon Glow"). */
    val collection: String? = null,
    /** Neon themes: glowing colored outline around every key + a glowing frame around the keyboard. */
    val neonGlow: Int? = null,
    /** Neon RGB theme: the glow slowly cycles through the rainbow. */
    val neonRainbow: Boolean = false
)

object NoxThemeCatalog {

    val classicLight = NoxThemePalette(
        id = "light",
        name = "Classic Light",
        keyboardBg = 0xFFEAECEF.toInt(),
        topBarBg = 0xFFE2E6EB.toInt(),
        keyBg = 0xFFFFFFFF.toInt(),
        keyPressedBg = 0xFFD5DCE4.toInt(),
        functionalKeyBg = 0xFFD5DBE3.toInt(),
        actionKeyBg = 0xFF0D9488.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFF181C20.toInt(),
        hintText = 0xFF6B7280.toInt(),
        dividerColor = 0xFFCBD2D9.toInt(),
        popupBg = 0xFFFFFFFF.toInt(),
        popupText = 0xFF111827.toInt(),
        suggestionPrimaryBg = 0xFFD8E4E2.toInt(),
        isDark = false
    )

    val classicDark = NoxThemePalette(
        id = "dark",
        name = "Ridmik Dark",
        keyboardBg = 0xFF1B1E23.toInt(),
        topBarBg = 0xFF15181C.toInt(),
        keyBg = 0xFF2B2F36.toInt(),
        keyPressedBg = 0xFF3E444F.toInt(),
        functionalKeyBg = 0xFF23272D.toInt(),
        actionKeyBg = 0xFF14B8A6.toInt(),
        actionKeyText = 0xFF062320.toInt(),
        keyText = 0xFFF1F5F9.toInt(),
        hintText = 0xFF94A3B8.toInt(),
        dividerColor = 0xFF323741.toInt(),
        popupBg = 0xFF3B4252.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF263837.toInt(),
        isDark = true
    )

    val amoledBlack = NoxThemePalette(
        id = "amoled",
        name = "AMOLED Black",
        keyboardBg = 0xFF000000.toInt(),
        topBarBg = 0xFF090B0E.toInt(),
        keyBg = 0xFF16181D.toInt(),
        keyPressedBg = 0xFF292E38.toInt(),
        functionalKeyBg = 0xFF101217.toInt(),
        actionKeyBg = 0xFF14B8A6.toInt(),
        actionKeyText = 0xFF041D1A.toInt(),
        keyText = 0xFFF8FAFC.toInt(),
        hintText = 0xFF8892A0.toInt(),
        dividerColor = 0xFF232730.toInt(),
        popupBg = 0xFF222630.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF162B2A.toInt(),
        isDark = true
    )

    val noxTeal = NoxThemePalette(
        id = "nox_teal",
        name = "Nox Teal",
        keyboardBg = 0xFF0F1F24.toInt(),
        topBarBg = 0xFF0B171B.toInt(),
        keyBg = 0xFF183139.toInt(),
        keyPressedBg = 0xFF244954.toInt(),
        functionalKeyBg = 0xFF13272E.toInt(),
        actionKeyBg = 0xFF2DD4BF.toInt(),
        actionKeyText = 0xFF042F2E.toInt(),
        keyText = 0xFFECFEFF.toInt(),
        hintText = 0xFF89B4BC.toInt(),
        dividerColor = 0xFF1F3E48.toInt(),
        popupBg = 0xFF224652.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF1A3F45.toInt(),
        isDark = true
    )

    val oceanBlue = NoxThemePalette(
        id = "ocean",
        name = "Ocean",
        keyboardBg = 0xFFDCEBFF.toInt(),
        topBarBg = 0xFFD0E3FC.toInt(),
        keyBg = 0xFFF4F9FF.toInt(),
        keyPressedBg = 0xFFBCD8FA.toInt(),
        functionalKeyBg = 0xFFC5DCFA.toInt(),
        actionKeyBg = 0xFF1D4ED8.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFF0F172A.toInt(),
        hintText = 0xFF4B6488.toInt(),
        dividerColor = 0xFFB0CCF0.toInt(),
        popupBg = 0xFFFFFFFF.toInt(),
        popupText = 0xFF0F172A.toInt(),
        suggestionPrimaryBg = 0xFFC7DEFA.toInt(),
        isDark = false
    )

    val midnight = NoxThemePalette(
        id = "midnight",
        name = "Midnight",
        keyboardBg = 0xFF0A102E.toInt(),
        topBarBg = 0xFF080D26.toInt(),
        keyBg = 0xFF1B244D.toInt(),
        keyPressedBg = 0xFF2E3B78.toInt(),
        functionalKeyBg = 0xFF141B3D.toInt(),
        actionKeyBg = 0xFF0EA5E9.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFFF8FAFC.toInt(),
        hintText = 0xFF93A8E8.toInt(),
        dividerColor = 0xFF2A366E.toInt(),
        popupBg = 0xFF28346B.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF1E2D63.toInt(),
        isDark = true
    )

    val lavender = NoxThemePalette(
        id = "lavender",
        name = "Lavender",
        keyboardBg = 0xFFEAD4FF.toInt(),
        topBarBg = 0xFFE2C6FF.toInt(),
        keyBg = 0xFFF7ECFF.toInt(),
        keyPressedBg = 0xFFD8B4FE.toInt(),
        functionalKeyBg = 0xFFDDC0FC.toInt(),
        actionKeyBg = 0xFF3B82F6.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFF1E1038.toInt(),
        hintText = 0xFF6B4E9B.toInt(),
        dividerColor = 0xFFCEAAFA.toInt(),
        popupBg = 0xFFFFFFFF.toInt(),
        popupText = 0xFF1E1038.toInt(),
        suggestionPrimaryBg = 0xFFD9B8FE.toInt(),
        isDark = false
    )

    val forest = NoxThemePalette(
        id = "forest",
        name = "Forest",
        keyboardBg = 0xFF061E14.toInt(),
        topBarBg = 0xFF04170F.toInt(),
        keyBg = 0xFF103524.toInt(),
        keyPressedBg = 0xFF1A5238.toInt(),
        functionalKeyBg = 0xFF0B2A1C.toInt(),
        actionKeyBg = 0xFF10B981.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFFECFDF5.toInt(),
        hintText = 0xFF6EE7B7.toInt(),
        dividerColor = 0xFF14452E.toInt(),
        popupBg = 0xFF164730.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF123F2B.toInt(),
        isDark = true
    )

    val neonAurora3d = NoxThemePalette(
        id = "anim_aurora",
        name = "3D Neon Aurora",
        keyboardBg = 0xFF0A0F2C.toInt(),
        topBarBg = 0xFF0B1338.toInt(),
        keyBg = 0xCC1E295E.toInt(),
        keyPressedBg = 0xFF3B4CA8.toInt(),
        functionalKeyBg = 0xCC161E4A.toInt(),
        actionKeyBg = 0xFF06B6D4.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFFF8FAFC.toInt(),
        hintText = 0xFF93C5FD.toInt(),
        dividerColor = 0xFF38BDF8.toInt(),
        popupBg = 0xFF312E81.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF28357A.toInt(),
        isDark = true,
        animatedStyle = "aurora",
        is3d = true
    )

    val cyberPulse3d = NoxThemePalette(
        id = "anim_cyber",
        name = "3D Cyber Pulse",
        keyboardBg = 0xFF140726.toInt(),
        topBarBg = 0xFF1A0930.toInt(),
        keyBg = 0xCC2A124C.toInt(),
        keyPressedBg = 0xFF5B21B6.toInt(),
        functionalKeyBg = 0xCC200D3B.toInt(),
        actionKeyBg = 0xFFD946EF.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFFFDF4FF.toInt(),
        hintText = 0xFFF0ABFC.toInt(),
        dividerColor = 0xFFE879F9.toInt(),
        popupBg = 0xFF4C1D95.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF3B176E.toInt(),
        isDark = true,
        animatedStyle = "cyber",
        is3d = true
    )

    val sunsetGlow3d = NoxThemePalette(
        id = "anim_sunset",
        name = "3D Sunset Glow",
        keyboardBg = 0xFF240B1C.toInt(),
        topBarBg = 0xFF2B0E21.toInt(),
        keyBg = 0xCC451A36.toInt(),
        keyPressedBg = 0xFF831843.toInt(),
        functionalKeyBg = 0xCC351329.toInt(),
        actionKeyBg = 0xFFF59E0B.toInt(),
        actionKeyText = 0xFF1C1917.toInt(),
        keyText = 0xFFFFF7ED.toInt(),
        hintText = 0xFFFDBA74.toInt(),
        dividerColor = 0xFFFB7185.toInt(),
        popupBg = 0xFF6B1D3E.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF5A2143.toInt(),
        isDark = true,
        animatedStyle = "sunset",
        is3d = true
    )

    val emeraldWave3d = NoxThemePalette(
        id = "anim_emerald",
        name = "3D Emerald Wave",
        keyboardBg = 0xFF041C16.toInt(),
        topBarBg = 0xFF06231C.toInt(),
        keyBg = 0xCC0D3B2E.toInt(),
        keyPressedBg = 0xFF0F766E.toInt(),
        functionalKeyBg = 0xCC092D23.toInt(),
        actionKeyBg = 0xFF10B981.toInt(),
        actionKeyText = 0xFF022C22.toInt(),
        keyText = 0xFFECFDF5.toInt(),
        hintText = 0xFF6EE7B7.toInt(),
        dividerColor = 0xFF2DD4BF.toInt(),
        popupBg = 0xFF115E59.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF134E4A.toInt(),
        isDark = true,
        animatedStyle = "emerald",
        is3d = true
    )

    // ==================== PURE 3D FLOATING GLOSSY THEMES ====================
    val spiderVerse3d = NoxThemePalette(
        id = "pure3d_spider",
        name = "Spider-Verse 3D",
        keyboardBg = 0xFF070914.toInt(),
        topBarBg = 0xFF0A0D1E.toInt(),
        keyBg = 0xCC182040.toInt(),
        keyPressedBg = 0xFFE11D48.toInt(),
        functionalKeyBg = 0xCC21122E.toInt(),
        actionKeyBg = 0xFFE11D48.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFFF8FAFC.toInt(),
        hintText = 0xFF38BDF8.toInt(),
        dividerColor = 0xFFFB7185.toInt(),
        popupBg = 0xFFBE123C.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF2B173D.toInt(),
        isDark = true,
        animatedStyle = "spider",
        is3d = true,
        isPure3dGlossy = true
    )

    val galaxyMatrix3d = NoxThemePalette(
        id = "pure3d_matrix",
        name = "Galaxy Matrix 3D",
        keyboardBg = 0xFF030D0A.toInt(),
        topBarBg = 0xFF051410.toInt(),
        keyBg = 0xCC0A281E.toInt(),
        keyPressedBg = 0xFF10B981.toInt(),
        functionalKeyBg = 0xCC071E17.toInt(),
        actionKeyBg = 0xFF22C55E.toInt(),
        actionKeyText = 0xFF022C22.toInt(),
        keyText = 0xFFECFDF5.toInt(),
        hintText = 0xFF34D399.toInt(),
        dividerColor = 0xFF10B981.toInt(),
        popupBg = 0xFF047857.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF0B3527.toInt(),
        isDark = true,
        animatedStyle = "matrix",
        is3d = true,
        isPure3dGlossy = true
    )

    val sakuraBreeze3d = NoxThemePalette(
        id = "pure3d_sakura",
        name = "Sakura Breeze 3D",
        keyboardBg = 0xFF240F1F.toInt(),
        topBarBg = 0xFF2C1226.toInt(),
        keyBg = 0xCC4A1E3E.toInt(),
        keyPressedBg = 0xFFF472B6.toInt(),
        functionalKeyBg = 0xCC3A1630.toInt(),
        actionKeyBg = 0xFFEC4899.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFFFFF1F7.toInt(),
        hintText = 0xFFFBCFE8.toInt(),
        dividerColor = 0xFFF472B6.toInt(),
        popupBg = 0xFFDB2777.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF5B224B.toInt(),
        isDark = true,
        animatedStyle = "sakura",
        is3d = true,
        isPure3dGlossy = true
    )

    val lightningStorm3d = NoxThemePalette(
        id = "pure3d_lightning",
        name = "Lightning Storm 3D",
        keyboardBg = 0xFF080A1C.toInt(),
        topBarBg = 0xFF0C0F28.toInt(),
        keyBg = 0xCC19214A.toInt(),
        keyPressedBg = 0xFF38BDF8.toInt(),
        functionalKeyBg = 0xCC121738.toInt(),
        actionKeyBg = 0xFF0EA5E9.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFFF0F9FF.toInt(),
        hintText = 0xFF7DD3FC.toInt(),
        dividerColor = 0xFF38BDF8.toInt(),
        popupBg = 0xFF0284C7.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF1F2B5C.toInt(),
        isDark = true,
        animatedStyle = "lightning",
        is3d = true,
        isPure3dGlossy = true
    )

    val pure3dCrystal = NoxThemePalette(
        id = "pure3d_crystal",
        name = "3D Crystal Glass",
        keyboardBg = 0xFF060E24.toInt(),
        topBarBg = 0xFF07122E.toInt(),
        keyBg = 0xFF1A3A7A.toInt(),
        keyPressedBg = 0xFF2563EB.toInt(),
        functionalKeyBg = 0xFF132959.toInt(),
        actionKeyBg = 0xFF06B6D4.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFFF0F9FF.toInt(),
        hintText = 0xFF7DD3FC.toInt(),
        dividerColor = 0xFF38BDF8.toInt(),
        popupBg = 0xFF1D4ED8.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF1E3A8A.toInt(),
        isDark = true,
        animatedStyle = "crystal",
        is3d = true,
        isPure3dGlossy = true
    )

    val pure3dGold = NoxThemePalette(
        id = "pure3d_gold",
        name = "3D Liquid Gold",
        keyboardBg = 0xFF120D06.toInt(),
        topBarBg = 0xFF181108.toInt(),
        keyBg = 0xFF382A14.toInt(),
        keyPressedBg = 0xFF854D0E.toInt(),
        functionalKeyBg = 0xFF281E0E.toInt(),
        actionKeyBg = 0xFFF59E0B.toInt(),
        actionKeyText = 0xFF1C1408.toInt(),
        keyText = 0xFFFEF3C7.toInt(),
        hintText = 0xFFFCD34D.toInt(),
        dividerColor = 0xFFFBBF24.toInt(),
        popupBg = 0xFF713F12.toInt(),
        popupText = 0xFFFFFBEB.toInt(),
        suggestionPrimaryBg = 0xFF453214.toInt(),
        isDark = true,
        animatedStyle = "gold",
        is3d = true,
        isPure3dGlossy = true
    )

    val pure3dRuby = NoxThemePalette(
        id = "pure3d_ruby",
        name = "3D Ruby Gloss",
        keyboardBg = 0xFF1D0614.toInt(),
        topBarBg = 0xFF240819.toInt(),
        keyBg = 0xFF5A1238.toInt(),
        keyPressedBg = 0xFFBE185D.toInt(),
        functionalKeyBg = 0xFF420D29.toInt(),
        actionKeyBg = 0xFFEC4899.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFFFFF1F2.toInt(),
        hintText = 0xFFFDA4AF.toInt(),
        dividerColor = 0xFFFB7185.toInt(),
        popupBg = 0xFF9D174D.toInt(),
        popupText = 0xFFFFFFFF.toInt(),
        suggestionPrimaryBg = 0xFF6B1642.toInt(),
        isDark = true,
        animatedStyle = "ruby",
        is3d = true,
        isPure3dGlossy = true
    )

    val pure3dPearl = NoxThemePalette(
        id = "pure3d_pearl",
        name = "3D Pearl Frost",
        keyboardBg = 0xFFDCE7F7.toInt(),
        topBarBg = 0xFFD2E0F5.toInt(),
        keyBg = 0xFFFFFFFF.toInt(),
        keyPressedBg = 0xFFDBEAFE.toInt(),
        functionalKeyBg = 0xFFE6EEFA.toInt(),
        actionKeyBg = 0xFF4F46E5.toInt(),
        actionKeyText = 0xFFFFFFFF.toInt(),
        keyText = 0xFF0F172A.toInt(),
        hintText = 0xFF64748B.toInt(),
        dividerColor = 0xFF93C5FD.toInt(),
        popupBg = 0xFFFFFFFF.toInt(),
        popupText = 0xFF0F172A.toInt(),
        suggestionPrimaryBg = 0xFFCBDDF7.toInt(),
        isDark = false,
        animatedStyle = "pearl",
        is3d = true,
        isPure3dGlossy = true
    )

    val animated3dPresets: List<NoxThemePalette> = listOf(
        spiderVerse3d,
        galaxyMatrix3d,
        sakuraBreeze3d,
        lightningStorm3d,
        pure3dCrystal,
        pure3dGold,
        pure3dRuby,
        pure3dPearl,
        neonAurora3d,
        cyberPulse3d,
        sunsetGlow3d,
        emeraldWave3d
    )

    val presets: List<NoxThemePalette> = listOf(
        midnight,
        oceanBlue,
        lavender,
        forest,
        classicLight,
        classicDark,
        amoledBlack,
        noxTeal
    )

    /** Big-contrast colours for Senior mode (black keyboard, white keys edge, yellow action). */
    val seniorHighContrast = NoxThemePalette(
        id = "senior_contrast",
        name = "High Contrast",
        keyboardBg = 0xFF000000.toInt(),
        topBarBg = 0xFF000000.toInt(),
        keyBg = 0xFF1A1A1A.toInt(),
        keyPressedBg = 0xFF5C5C5C.toInt(),
        functionalKeyBg = 0xFF333333.toInt(),
        actionKeyBg = 0xFFFFD600.toInt(),
        actionKeyText = 0xFF000000.toInt(),
        keyText = 0xFFFFFFFF.toInt(),
        hintText = 0xFFFFE680.toInt(),
        dividerColor = 0xFFFFFFFF.toInt(),
        popupBg = 0xFFFFFFFF.toInt(),
        popupText = 0xFF000000.toInt(),
        suggestionPrimaryBg = 0xFF3A3300.toInt(),
        keyBorders = true,
        isDark = true
    )

    fun resolve(context: Context, settings: NoxSettings, forPreview: Boolean = false): NoxThemePalette {
        if (!forPreview && settings.seniorMode && settings.seniorHighContrast) return seniorHighContrast
        val isNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val base = when (settings.themeId) {
            "pure3d_spider" -> spiderVerse3d
            "pure3d_matrix" -> galaxyMatrix3d
            "pure3d_sakura" -> sakuraBreeze3d
            "pure3d_lightning" -> lightningStorm3d
            "pure3d_crystal" -> pure3dCrystal
            "pure3d_gold" -> pure3dGold
            "pure3d_ruby" -> pure3dRuby
            "pure3d_pearl" -> pure3dPearl
            "anim_aurora" -> neonAurora3d
            "anim_cyber" -> cyberPulse3d
            "anim_sunset" -> sunsetGlow3d
            "anim_emerald" -> emeraldWave3d
            "midnight" -> midnight
            "lavender" -> lavender
            "forest" -> forest
            "light" -> classicLight
            "dark" -> classicDark
            "amoled" -> amoledBlack
            "nox_teal" -> noxTeal
            "ocean" -> oceanBlue
            "material_you" -> resolveDynamic(context, isNight)
            in NoxPremiumThemes.byId -> {
                // Pro theme whose trial / plan ended → fall back to a free theme
                if (forPreview || CloudThemeRepository.canUseProTheme(context, settings.themeId)) {
                    NoxPremiumThemes.byId.getValue(settings.themeId)
                } else {
                    if (isNight) midnight else classicLight
                }
            }
            "custom" -> buildCustom(settings)
            else -> {
                if (settings.themeId.startsWith("cloud_")) {
                    CloudThemeRepository.findCachedThemeById(context, settings.themeId)
                        ?: if (isNight) midnight else classicLight
                } else {
                    if (isNight) midnight else classicLight
                }
            }
        }
        return base.copy(keyBorders = settings.keyBorders)
    }

    private fun resolveDynamic(context: Context, isNight: Boolean): NoxThemePalette {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return if (isNight) {
                classicDark.copy(
                    id = "material_you",
                    name = "Material You",
                    keyboardBg = context.getColor(android.R.color.system_neutral1_900),
                    topBarBg = context.getColor(android.R.color.system_neutral1_900),
                    keyBg = context.getColor(android.R.color.system_neutral1_800),
                    functionalKeyBg = context.getColor(android.R.color.system_neutral2_800),
                    actionKeyBg = context.getColor(android.R.color.system_accent1_200),
                    actionKeyText = context.getColor(android.R.color.system_accent1_900)
                )
            } else {
                classicLight.copy(
                    id = "material_you",
                    name = "Material You",
                    keyboardBg = context.getColor(android.R.color.system_neutral1_100),
                    topBarBg = context.getColor(android.R.color.system_neutral1_100),
                    keyBg = context.getColor(android.R.color.system_neutral1_0),
                    functionalKeyBg = context.getColor(android.R.color.system_neutral2_200),
                    actionKeyBg = context.getColor(android.R.color.system_accent1_600),
                    actionKeyText = Color.WHITE
                )
            }
        }
        return if (isNight) classicDark else classicLight
    }

    private fun buildCustom(settings: NoxSettings): NoxThemePalette {
        val bg = settings.customBgColor
        val key = settings.customKeyColor
        val accent = settings.customAccentColor
        val luminance = (0.299 * Color.red(key) + 0.587 * Color.green(key) + 0.114 * Color.blue(key)) / 255.0
        val darkKey = luminance < 0.52
        val text = if (darkKey) 0xFFF8FAFC.toInt() else 0xFF111827.toInt()
        val hint = if (darkKey) 0xFFA3B1C6.toInt() else 0xFF5A6577.toInt()
        val pressed = blendColor(key, accent, 0.25f)
        val func = blendColor(bg, key, 0.65f)
        val accentLum = (0.299 * Color.red(accent) + 0.587 * Color.green(accent) + 0.114 * Color.blue(accent)) / 255.0
        val actionText = if (accentLum < 0.55) Color.WHITE else 0xFF0A1414.toInt()
        val effect = settings.customEffect.takeIf { it.isNotBlank() && it != "none" }
        val translucent = effect != null
        fun withA(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)

        return NoxThemePalette(
            id = "custom",
            name = "Custom Theme",
            keyboardBg = bg,
            topBarBg = blendColor(bg, Color.BLACK, 0.12f),
            keyBg = key,
            keyPressedBg = pressed,
            functionalKeyBg = func,
            actionKeyBg = accent,
            actionKeyText = actionText,
            keyText = text,
            hintText = hint,
            dividerColor = blendColor(bg, text, 0.18f),
            popupBg = pressed,
            popupText = text,
            suggestionPrimaryBg = blendColor(bg, accent, 0.22f),
            keyBorders = settings.keyBorders,
            isDark = darkKey
        ).let { p ->
            if (!translucent && !settings.customGlossy && settings.customBg2Color == 0) p
            else p.copy(
                keyBg = if (translucent) withA(key, 0xCC) else key,
                functionalKeyBg = if (translucent) withA(func, 0xCC) else func,
                dividerColor = blendColor(accent, Color.WHITE, 0.35f),
                animatedStyle = effect,
                is3d = translucent || settings.customGlossy,
                isPure3dGlossy = settings.customGlossy,
                bgGradient = if (settings.customBg2Color != 0) listOf(bg, settings.customBg2Color) else null
            )
        }
    }

    private fun blendColor(from: Int, to: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(from) * inv + Color.red(to) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(from) * inv + Color.green(to) * ratio).toInt().coerceIn(0, 255)
        val b = (Color.blue(from) * inv + Color.blue(to) * ratio).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
