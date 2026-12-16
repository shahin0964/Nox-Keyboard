package com.nox.keyboard.ime

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.nox.keyboard.R
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette
import com.nox.keyboard.engine.TranslateEngine

/**
 * Gboard-style inline Live Translate bar sitting directly above the keyboard.
 * The keyboard stays open below it: whatever you type is translated in real time
 * and inserted straight into the active app's input field!
 */
class TranslateBarView(context: Context) : LinearLayout(context) {

    interface Listener {
        fun onTranslateClose()
        fun onTranslateLanguagesChanged(sourceCode: String, targetCode: String)
        fun onTranslateCommitNow()
    }

    var listener: Listener? = null

    private val density = resources.displayMetrics.density
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark

    var sourceIndex: Int = 0 // "auto" (Detect)
        private set
    var targetIndex: Int = 1 // "en" (English)
        private set

    fun sourceCode(): String = TranslateEngine.sourceLanguages[sourceIndex].code
    fun targetCode(): String = TranslateEngine.languages[targetIndex].code

    private val sourceBtn = TextView(context)
    private val swapBtn = TextView(context)
    private val targetBtn = TextView(context)
    private val inputPreview = TextView(context)
    private val statusBadge = TextView(context)
    private val commitBtn = FrameLayout(context)
    private val closeBtn = FrameLayout(context)

    init {
        orientation = VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        setPadding((10 * density).toInt(), (6 * density).toInt(), (10 * density).toInt(), (6 * density).toInt())

        // Row 1: [✕]  [Detect ▾]  [⇄]  [English ▾]
        val langRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, (36 * density).toInt())
        }

        val closeSize = (32 * density).toInt()
        closeBtn.layoutParams = LayoutParams(closeSize, closeSize)
        closeBtn.addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_tb_close)
            scaleType = ImageView.ScaleType.FIT_CENTER
            val p = (18 * density).toInt()
            layoutParams = FrameLayout.LayoutParams(p, p, Gravity.CENTER)
        })
        closeBtn.setOnClickListener { listener?.onTranslateClose() }

        sourceBtn.apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            layoutParams = LayoutParams(0, (32 * density).toInt(), 1f).apply {
                marginStart = (8 * density).toInt()
                marginEnd = (4 * density).toInt()
            }
            setOnClickListener {
                sourceIndex = (sourceIndex + 1) % TranslateEngine.sourceLanguages.size
                refreshLabels()
                listener?.onTranslateLanguagesChanged(sourceCode(), targetCode())
            }
        }

        swapBtn.apply {
            text = "⇄"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LayoutParams((36 * density).toInt(), (32 * density).toInt())
            setOnClickListener {
                val curSrc = sourceCode()
                val curTgt = targetCode()
                if (curSrc == "auto") {
                    // Swap Auto -> English into English -> Bengali
                    sourceIndex = TranslateEngine.sourceLanguages.indexOfFirst { it.code == curTgt }.coerceAtLeast(1)
                    targetIndex = TranslateEngine.languages.indexOfFirst { it.code == if (curTgt == "bn") "en" else "bn" }.coerceAtLeast(0)
                } else {
                    val newSrcIdx = TranslateEngine.sourceLanguages.indexOfFirst { it.code == curTgt }
                    val newTgtIdx = TranslateEngine.languages.indexOfFirst { it.code == curSrc }
                    if (newSrcIdx >= 0 && newTgtIdx >= 0) {
                        sourceIndex = newSrcIdx
                        targetIndex = newTgtIdx
                    }
                }
                refreshLabels()
                listener?.onTranslateLanguagesChanged(sourceCode(), targetCode())
            }
        }

        targetBtn.apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            layoutParams = LayoutParams(0, (32 * density).toInt(), 1f).apply {
                marginStart = (4 * density).toInt()
            }
            setOnClickListener {
                targetIndex = (targetIndex + 1) % TranslateEngine.languages.size
                refreshLabels()
                listener?.onTranslateLanguagesChanged(sourceCode(), targetCode())
            }
        }

        langRow.addView(closeBtn)
        langRow.addView(sourceBtn)
        langRow.addView(swapBtn)
        langRow.addView(targetBtn)
        addView(langRow)

        // Row 2: [ Type here to translate...  |  Translating... ] [ ✓ ]
        val inputRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, (40 * density).toInt()).apply {
                topMargin = (6 * density).toInt()
            }
        }

        val inputBox = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((14 * density).toInt(), 0, (10 * density).toInt(), 0)
            layoutParams = LayoutParams(0, (36 * density).toInt(), 1f).apply {
                marginEnd = (8 * density).toInt()
            }
        }
        inputPreview.apply {
            text = "Type here to translate..."
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.START
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }
        statusBadge.apply {
            text = ""
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((6 * density).toInt(), 0, 0, 0)
        }
        inputBox.addView(inputPreview)
        inputBox.addView(statusBadge)

        val commitSize = (36 * density).toInt()
        commitBtn.layoutParams = LayoutParams(commitSize, commitSize)
        commitBtn.addView(TextView(context).apply {
            text = "✓"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        })
        commitBtn.setOnClickListener { listener?.onTranslateCommitNow() }

        inputRow.addView(inputBox)
        inputRow.addView(commitBtn)
        addView(inputRow)

        refreshLabels()
    }

    fun applyTheme(newPalette: NoxThemePalette) {
        palette = newPalette
        setBackgroundColor(palette.topBarBg)

        closeBtn.background = makePillBg(palette.functionalKeyBg, palette.keyPressedBg, 16f)
        (closeBtn.getChildAt(0) as? ImageView)?.setColorFilter(palette.keyText, PorterDuff.Mode.SRC_IN)

        sourceBtn.setTextColor(palette.keyText)
        sourceBtn.background = makePillBg(palette.keyBg, palette.keyPressedBg, 16f)

        swapBtn.setTextColor(palette.actionKeyBg)

        targetBtn.setTextColor(palette.actionKeyText)
        targetBtn.background = makePillBg(palette.actionKeyBg, palette.keyPressedBg, 16f)

        (inputPreview.parent as? LinearLayout)?.background = GradientDrawable().apply {
            setColor(palette.keyBg)
            cornerRadius = 18f * density
            setStroke((1f * density).toInt(), palette.dividerColor)
        }
        inputPreview.setTextColor(palette.keyText)
        statusBadge.setTextColor(palette.actionKeyBg)

        commitBtn.background = makePillBg(palette.actionKeyBg, palette.keyPressedBg, 18f)
        (commitBtn.getChildAt(0) as? TextView)?.setTextColor(palette.actionKeyText)
    }

    fun updateBuffer(rawInput: String, status: String = "") {
        if (rawInput.isEmpty()) {
            inputPreview.text = "Type here to translate..."
            inputPreview.setTextColor(palette.hintText)
        } else {
            inputPreview.text = rawInput
            inputPreview.setTextColor(palette.keyText)
        }
        statusBadge.text = status
    }

    private fun refreshLabels() {
        sourceBtn.text = "${TranslateEngine.sourceLanguages[sourceIndex].label} ▾"
        targetBtn.text = "${TranslateEngine.languages[targetIndex].label} ▾"
    }

    private fun makePillBg(normal: Int, pressed: Int, radiusDp: Float): StateListDrawable {
        val r = radiusDp * density
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), GradientDrawable().apply {
                setColor(pressed)
                cornerRadius = r
            })
            addState(intArrayOf(), GradientDrawable().apply {
                setColor(normal)
                cornerRadius = r
            })
        }
    }
}
