package com.nox.keyboard.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.nox.keyboard.core.media.EmojiCatalog
import com.nox.keyboard.core.media.EmojiCategory
import com.nox.keyboard.core.media.KaomojiCatalog
import com.nox.keyboard.core.media.MediaItem
import com.nox.keyboard.core.media.MediaKind
import com.nox.keyboard.core.media.MediaResult
import com.nox.keyboard.core.media.SkinToneModifier
import com.nox.keyboard.themes.NoxThemePalette

enum class MediaPanelTab(val label: String) {
    EMOJI("Emoji"),
    KAOMOJI("Kaomoji"),
    GIF("GIF"),
    STICKER("Sticker"),
}

data class EmojiMediaPanelState(
    val activeTab: MediaPanelTab = MediaPanelTab.EMOJI,
    val emojiCategory: EmojiCategory = EmojiCategory.SMILEYS,
    val skinTone: SkinToneModifier = SkinToneModifier.DEFAULT,
    val recentEmojis: List<String> = emptyList(),
    val favoriteEmojis: List<String> = emptyList(),
    val isMediaLoading: Boolean = false,
    val mediaResult: MediaResult = MediaResult.DisabledByPrivacy,
    val recentMedia: List<MediaItem> = emptyList(),
    val targetSupportsGif: Boolean = false,
    val targetSupportsSticker: Boolean = false,
    val statusBanner: String? = null,
)

/**
 * Pure native Android View panel for Emoji, Kaomoji, GIF, and Sticker input (Patch 09).
 */
class EmojiMediaPanelView(
    context: Context,
    private val callbacks: PanelCallbacks,
) : LinearLayout(context) {

    interface PanelCallbacks {
        fun onSelectTab(tab: MediaPanelTab)
        fun onSelectEmojiCategory(category: EmojiCategory)
        fun onSelectSkinTone(tone: SkinToneModifier)
        fun onInsertEmoji(unicode: String)
        fun onToggleFavoriteEmoji(unicode: String)
        fun onInsertKaomoji(text: String)
        fun onSelectMediaItem(item: MediaItem)
        fun onRetryMediaLoad(kind: MediaKind)
        fun onBackspaceFromPanel()
        fun onCloseEmojiPanel()
    }

    init {
        orientation = VERTICAL
    }

    fun render(state: EmojiMediaPanelState, palette: NoxThemePalette) {
        removeAllViews()
        setBackgroundColor(palette.backgroundArgb.toInt())
        setPadding(dp(8), dp(6), dp(8), dp(8))

        // Top tab bar: Emoji | Kaomoji | GIF | Sticker | ⌫ | ⌨
        val topBar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(36))
        }

        MediaPanelTab.entries.forEach { tab ->
            topBar.addView(
                buildTabChip(
                    label = tab.label,
                    active = state.activeTab == tab,
                    palette = palette,
                ) { callbacks.onSelectTab(tab) },
            )
        }
        topBar.addView(buildTabChip("⌫", false, palette) { callbacks.onBackspaceFromPanel() })
        topBar.addView(buildTabChip("⌨", false, palette) { callbacks.onCloseEmojiPanel() })
        addView(topBar)

        if (!state.statusBanner.isNullOrBlank()) {
            val banner = TextView(context).apply {
                text = state.statusBanner
                setTextColor(palette.accentArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                gravity = Gravity.CENTER
                setPadding(dp(6), dp(4), dp(6), dp(4))
            }
            addView(banner)
        }

        when (state.activeTab) {
            MediaPanelTab.EMOJI -> renderEmojiTab(state, palette)
            MediaPanelTab.KAOMOJI -> renderKaomojiTab(palette)
            MediaPanelTab.GIF -> renderOnlineMediaTab(state, MediaKind.GIF, palette)
            MediaPanelTab.STICKER -> renderOnlineMediaTab(state, MediaKind.STICKER, palette)
        }
    }

    private fun renderEmojiTab(state: EmojiMediaPanelState, palette: NoxThemePalette) {
        // Skin tone selector strip
        val toneRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        }
        SkinToneModifier.entries.forEach { tone ->
            val sample = if (tone == SkinToneModifier.DEFAULT) "👋" else "👋${tone.modifier}"
            val chip = TextView(context).apply {
                text = sample
                contentDescription = "Skin tone ${tone.label}"
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                background = if (state.skinTone == tone) {
                    GradientDrawable().apply {
                        cornerRadius = dp(6).toFloat()
                        setColor(palette.surfaceElevatedArgb.toInt())
                        setStroke(dp(1), palette.accentArgb.toInt())
                    }
                } else {
                    null
                }
                setPadding(dp(8), dp(3), dp(8), dp(3))
                setOnClickListener { callbacks.onSelectSkinTone(tone) }
            }
            toneRow.addView(chip)
        }
        addView(toneRow)

        // Emoji category selector
        val catRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
                bottomMargin = dp(4)
            }
        }
        listOf(
            EmojiCategory.RECENT to "🕒",
            EmojiCategory.FAVORITES to "★",
            EmojiCategory.SMILEYS to "😀",
            EmojiCategory.GESTURES to "👍",
            EmojiCategory.HEARTS to "❤️",
            EmojiCategory.ANIMALS to "🐱",
            EmojiCategory.FOOD to "🍕",
            EmojiCategory.OBJECTS to "🚀",
            EmojiCategory.SYMBOLS to "✅",
        ).forEach { (cat, icon) ->
            catRow.addView(
                buildTabChip(icon, state.emojiCategory == cat, palette) {
                    callbacks.onSelectEmojiCategory(cat)
                },
            )
        }
        addView(catRow)

        val emojisToShow: List<String> = when (state.emojiCategory) {
            EmojiCategory.RECENT -> state.recentEmojis
            EmojiCategory.FAVORITES -> state.favoriteEmojis
            else -> EmojiCatalog.byCategory(state.emojiCategory).map { it.withSkinTone(state.skinTone) }
        }

        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(154))
        }
        val grid = LinearLayout(context).apply { orientation = VERTICAL }

        if (emojisToShow.isEmpty()) {
            grid.addView(
                buildEmptyMessage(
                    if (state.emojiCategory == EmojiCategory.FAVORITES) {
                        "Long-press any emoji to add it to Favorites."
                    } else {
                        "No recently used emojis yet."
                    },
                    palette,
                ),
            )
        } else {
            emojisToShow.chunked(7).forEach { chunk ->
                val row = LinearLayout(context).apply {
                    orientation = HORIZONTAL
                    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                }
                chunk.forEach { emoji ->
                    val cell = TextView(context).apply {
                        text = emoji
                        gravity = Gravity.CENTER
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                        setPadding(0, dp(6), 0, dp(6))
                        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                        setOnClickListener { callbacks.onInsertEmoji(emoji) }
                        setOnLongClickListener {
                            callbacks.onToggleFavoriteEmoji(emoji)
                            true
                        }
                    }
                    row.addView(cell)
                }
                grid.addView(row)
            }
        }

        scroll.addView(grid)
        addView(scroll)
    }

    private fun renderKaomojiTab(palette: NoxThemePalette) {
        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(188))
        }
        val list = LinearLayout(context).apply { orientation = VERTICAL }
        KaomojiCatalog.entries.chunked(2).forEach { pair ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            }
            pair.forEach { entry ->
                val btn = TextView(context).apply {
                    text = entry.text
                    contentDescription = entry.label
                    gravity = Gravity.CENTER
                    setTextColor(palette.textPrimaryArgb.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    background = GradientDrawable().apply {
                        cornerRadius = dp(8).toFloat()
                        setColor(palette.surfaceArgb.toInt())
                        setStroke(dp(1), palette.borderSubtleArgb.toInt())
                    }
                    setPadding(dp(8), dp(10), dp(8), dp(10))
                    layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(dp(3), dp(3), dp(3), dp(3))
                    }
                    setOnClickListener { callbacks.onInsertKaomoji(entry.text) }
                }
                row.addView(btn)
            }
            list.addView(row)
        }
        scroll.addView(list)
        addView(scroll)
    }

    private fun renderOnlineMediaTab(
        state: EmojiMediaPanelState,
        kind: MediaKind,
        palette: NoxThemePalette,
    ) {
        val supported = if (kind == MediaKind.GIF) state.targetSupportsGif else state.targetSupportsSticker
        val container = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(188))
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        if (!supported) {
            container.addView(
                buildEmptyMessage(
                    "The active app does not declare support for direct ${kind.name} (${kind.mimeType}) insertion.",
                    palette,
                ),
            )
            addView(container)
            return
        }

        val mediaResult = state.mediaResult
        when {
            state.isMediaLoading -> {
                container.addView(buildEmptyMessage("Loading ${kind.name} results…", palette))
            }
            mediaResult is MediaResult.DisabledByPrivacy -> {
                container.addView(
                    buildEmptyMessage(
                        "Online ${kind.name} search is OFF for privacy. Enable it in Nox Keyboard Settings to query Tenor.",
                        palette,
                    ),
                )
            }
            mediaResult is MediaResult.ProviderNotConfigured -> {
                container.addView(
                    buildEmptyMessage(
                        "Tenor media provider API key is not configured yet. Emoji & Kaomoji work fully offline.",
                        palette,
                    ),
                )
            }
            mediaResult is MediaResult.NetworkError -> {
                container.addView(buildEmptyMessage(mediaResult.message, palette))
                val retryBtn = buildTabChip("Retry", true, palette) {
                    callbacks.onRetryMediaLoad(kind)
                }
                container.addView(retryBtn)
            }
            mediaResult is MediaResult.Success -> {
                val items = mediaResult.items.ifEmpty { state.recentMedia }
                if (items.isEmpty()) {
                    container.addView(buildEmptyMessage("No ${kind.name} items found.", palette))
                } else {
                    items.take(6).forEach { item ->
                        val row = TextView(context).apply {
                            text = "${item.title.ifBlank { item.id }} (${item.providerName})"
                            setTextColor(palette.textPrimaryArgb.toInt())
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                            setPadding(dp(8), dp(6), dp(8), dp(6))
                            setOnClickListener { callbacks.onSelectMediaItem(item) }
                        }
                        container.addView(row)
                    }
                }
            }
        }
        addView(container)
    }

    private fun buildEmptyMessage(msg: String, palette: NoxThemePalette): TextView =
        TextView(context).apply {
            text = msg
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

    private fun buildTabChip(
        label: String,
        active: Boolean,
        palette: NoxThemePalette,
        onClick: () -> Unit,
    ): TextView = TextView(context).apply {
        text = label
        gravity = Gravity.CENTER
        maxLines = 1
        typeface = Typeface.DEFAULT_BOLD
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setTextColor(if (active) Color.WHITE else palette.textPrimaryArgb.toInt())
        background = GradientDrawable().apply {
            cornerRadius = dp(6).toFloat()
            setColor(if (active) palette.accentArgb.toInt() else palette.keySecondaryArgb.toInt())
        }
        setPadding(dp(6), dp(5), dp(6), dp(5))
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(dp(2), 0, dp(2), 0)
        }
        setOnClickListener { onClick() }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }
}
