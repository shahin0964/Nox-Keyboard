package com.nox.keyboard.ime

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette

/**
 * Emoji search bar (v1.1.0) that sits above the keyboard while searching.
 * Row 1: [🔍 query…] [✕]   Row 2: horizontally scrollable emoji results.
 * The keyboard keys type into the query instead of the app.
 */
class EmojiSearchBarView(context: Context) : LinearLayout(context) {

    interface Listener {
        fun onEmojiSearchPick(emoji: String)
        fun onEmojiSearchClose()
    }

    var listener: Listener? = null

    private val density = resources.displayMetrics.density
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark
    private val queryView = TextView(context)
    private val closeView = TextView(context)
    private val resultsScroll = HorizontalScrollView(context)
    private val resultsRow = LinearLayout(context)
    private val queryRow = LinearLayout(context)

    init {
        orientation = VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        setPadding(dp(8f), dp(6f), dp(8f), dp(4f))

        queryRow.apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(38f))
            setPadding(dp(12f), 0, dp(4f), 0)
        }
        queryView.apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.START
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }
        closeView.apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LayoutParams(dp(36f), dp(32f))
            setOnClickListener { listener?.onEmojiSearchClose() }
        }
        queryRow.addView(queryView)
        queryRow.addView(closeView)
        addView(queryRow)

        resultsScroll.apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(46f)).apply { topMargin = dp(4f) }
        }
        resultsRow.apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        resultsScroll.addView(resultsRow)
        addView(resultsScroll)
    }

    private fun dp(v: Float): Int = (v * density).toInt()

    fun applyTheme(newPalette: NoxThemePalette) {
        palette = newPalette
        setBackgroundColor(palette.topBarBg)
        queryRow.background = GradientDrawable().apply {
            setColor(palette.keyBg)
            cornerRadius = 19f * density
            setStroke(dp(1f).coerceAtLeast(1), palette.actionKeyBg)
        }
        closeView.setTextColor(palette.hintText)
        queryView.setTextColor(palette.keyText)
    }

    fun update(query: String, results: List<String>) {
        queryView.text = if (query.isEmpty()) "🔍  Search emoji — love, hasi, হাসি…" else "🔍  $query▏"
        queryView.alpha = if (query.isEmpty()) 0.7f else 1f
        resultsRow.removeAllViews()
        if (results.isEmpty()) {
            resultsRow.addView(TextView(context).apply {
                text = if (query.isEmpty()) "" else "No emoji found"
                setTextColor(palette.hintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(dp(12f), 0, dp(12f), 0)
            })
            return
        }
        results.forEach { emo ->
            resultsRow.addView(TextView(context).apply {
                text = emo
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
                layoutParams = LayoutParams(dp(46f), dp(44f))
                background = StateListDrawable().apply {
                    addState(intArrayOf(android.R.attr.state_pressed), GradientDrawable().apply {
                        setColor(palette.keyPressedBg)
                        cornerRadius = 14f * density
                    })
                    addState(intArrayOf(), GradientDrawable().apply { setColor(0x00000000) })
                }
                setOnClickListener { v ->
                    v.animate().cancel()
                    v.scaleX = 1.3f
                    v.scaleY = 1.3f
                    v.animate().scaleX(1f).scaleY(1f).setDuration(200L).start()
                    listener?.onEmojiSearchPick(emo)
                }
            })
        }
        resultsScroll.scrollTo(0, 0)
    }

    /** GIF / Sticker search mode: the typed query plus tappable search chips (v1.2.0). */
    fun updateMedia(query: String, placeholder: String, chips: List<String>) {
        queryView.text = if (query.isEmpty()) "🔍  $placeholder" else "🔍  $query▏"
        queryView.alpha = if (query.isEmpty()) 0.7f else 1f
        resultsRow.removeAllViews()
        if (chips.isEmpty()) {
            resultsRow.addView(TextView(context).apply {
                text = if (query.isEmpty()) "Type, then press Enter ↵" else "Press Enter ↵ to search"
                setTextColor(palette.hintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(dp(12f), 0, dp(12f), 0)
            })
            return
        }
        chips.forEach { chip ->
            resultsRow.addView(TextView(context).apply {
                text = chip
                gravity = Gravity.CENTER
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setPadding(dp(14f), 0, dp(14f), 0)
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(36f)).apply {
                    marginEnd = dp(6f)
                }
                background = StateListDrawable().apply {
                    addState(intArrayOf(android.R.attr.state_pressed), GradientDrawable().apply {
                        setColor(palette.keyPressedBg)
                        cornerRadius = 18f * density
                    })
                    addState(intArrayOf(), GradientDrawable().apply {
                        setColor(palette.functionalKeyBg)
                        cornerRadius = 18f * density
                    })
                }
                setOnClickListener { listener?.onEmojiSearchPick(chip) }
            })
        }
        resultsScroll.scrollTo(0, 0)
    }

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        if (visibility == View.VISIBLE) applyTheme(palette)
    }
}
