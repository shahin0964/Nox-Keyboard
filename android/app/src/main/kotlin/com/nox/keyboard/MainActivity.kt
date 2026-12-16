package com.nox.keyboard

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.nox.keyboard.core.config.NoxIdentity
import com.nox.keyboard.themes.NoxDesignTokens
import com.nox.keyboard.themes.NoxThemePalette

/**
 * Redesigned minimal premium Nox Keyboard Dashboard Activity (Patch 17).
 *
 * Displays real Android IME registration state, quick setup actions,
 * live typing playground, and transparent privacy guarantees.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var bridge: NoxPlatformBridgeImpl
    private lateinit var enabledBadge: TextView
    private lateinit var defaultBadge: TextView
    private lateinit var overallBadge: TextView
    private lateinit var palette: NoxThemePalette

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bridge = (application as NoxApplication).container.bridgeHandler

        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        palette = if (isDark) NoxDesignTokens.Dark else NoxDesignTokens.Light

        val root = ScrollView(this).apply {
            setBackgroundColor(palette.backgroundArgb.toInt())
            isFillViewport = true
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(20)
            setPadding(pad, pad, pad, pad)
        }

        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val pad = dp(20)
            view.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom)
            insets
        }

        // 1. Brand Hero Card
        val heroCard = createCard().apply {
            val topRow = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val iconBox = TextView(this@MainActivity).apply {
                text = "⌨"
                gravity = Gravity.CENTER
                setTextColor(palette.accentArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                background = roundedBox(adjustAlpha(palette.accentArgb.toInt(), 0.14f), 0, 12)
                layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
            }

            val titleCol = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, dp(8), 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            titleCol.addView(TextView(this@MainActivity).apply {
                text = NoxIdentity.APPLICATION_NAME
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(palette.textPrimaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            })
            titleCol.addView(TextView(this@MainActivity).apply {
                text = "${NoxIdentity.ORGANIZATION} · ${NoxIdentity.PACKAGE_NAME}"
                setTextColor(palette.textSecondaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            })

            overallBadge = createPill("Checking", palette.textSecondaryArgb.toInt())

            topRow.addView(iconBox)
            topRow.addView(titleCol)
            topRow.addView(overallBadge)
            addView(topRow)

            addView(createDivider())

            enabledBadge = createPill("Checking", palette.textSecondaryArgb.toInt())
            defaultBadge = createPill("Checking", palette.textSecondaryArgb.toInt())
            addView(createStatusRow("System Keyboard Enabled", enabledBadge))
            addView(createStatusRow("Default Input Method", defaultBadge))

            val btnRow = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(14) }
            }
            btnRow.addView(createActionButton("1. Enable Keyboard", primary = true) {
                bridge.openSystemImeSettings()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(6) }
            })
            btnRow.addView(createActionButton("2. Set Default", primary = false) {
                bridge.openInputMethodPicker()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(6) }
            })
            addView(btnRow)
        }
        content.addView(heroCard)

        // 2. Typing Playground Card
        val playgroundCard = createCard().apply {
            addView(createSectionLabel("TYPING PLAYGROUND"))
            val input = EditText(this@MainActivity).apply {
                hint = "Tap here to test Nox Keyboard…"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                setTextColor(palette.textPrimaryArgb.toInt())
                setHintTextColor(palette.textSecondaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                background = roundedBox(palette.surfaceElevatedArgb.toInt(), palette.borderSubtleArgb.toInt(), 12)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(8) }
            }
            addView(input)
        }
        content.addView(playgroundCard)

        // 3. Architecture & Privacy Summary Card
        val infoCard = createCard().apply {
            addView(createSectionLabel("KEYBOARD CAPABILITIES & PRIVACY"))
            addView(createStatusRow("IME Engine", createPill("Native Kotlin", palette.accentArgb.toInt())))
            addView(createStatusRow("Language Packs", createPill("21 Offline", palette.accentArgb.toInt())))
            addView(createStatusRow("Toolbar Menu", createPill("Four-Square Grid", palette.accentArgb.toInt())))
            addView(createStatusRow("Password & PIN Protection", createPill("Enforced", 0xFF16A34A.toInt())))
        }
        content.addView(infoCard)

        root.addView(content)
        setContentView(root)
        refreshImeStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshImeStatus()
    }

    private fun refreshImeStatus() {
        val status = bridge.getImeRegistrationStatus()
        val enabled = status["isEnabledInSystem"] == true
        val selected = status["isSelectedAsDefault"] == true
        val green = 0xFF16A34A.toInt()
        val amber = 0xFFD97706.toInt()

        updatePill(enabledBadge, if (enabled) "Enabled" else "Not enabled", if (enabled) green else amber)
        updatePill(defaultBadge, if (selected) "Selected" else "Not selected", if (selected) green else amber)
        updatePill(overallBadge, if (enabled && selected) "Active" else "Setup", if (enabled && selected) green else amber)
    }

    private fun createCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundedBox(palette.surfaceArgb.toInt(), palette.borderSubtleArgb.toInt(), 16)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { bottomMargin = dp(14) }
    }

    private fun createSectionLabel(text: String): TextView = TextView(this).apply {
        this.text = text
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(palette.textSecondaryArgb.toInt())
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        letterSpacing = 0.08f
        setPadding(0, 0, 0, dp(6))
    }

    private fun createStatusRow(label: String, pill: TextView): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(6), 0, dp(6))
        addView(TextView(this@MainActivity).apply {
            text = label
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        addView(pill)
    }

    private fun createPill(label: String, color: Int): TextView = TextView(this).apply {
        typeface = Typeface.DEFAULT_BOLD
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setPadding(dp(10), dp(4), dp(10), dp(4))
        updatePill(this, label, color)
    }

    private fun updatePill(pill: TextView, label: String, color: Int) {
        pill.text = label
        pill.setTextColor(color)
        pill.background = roundedBox(adjustAlpha(color, 0.14f), adjustAlpha(color, 0.35f), 999)
    }

    private fun createActionButton(label: String, primary: Boolean, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(if (primary) Color.WHITE else palette.textPrimaryArgb.toInt())
            background = if (primary) {
                roundedBox(palette.accentArgb.toInt(), 0, 12)
            } else {
                roundedBox(palette.surfaceElevatedArgb.toInt(), palette.borderSubtleArgb.toInt(), 12)
            }
            setOnClickListener { onClick() }
        }

    private fun createDivider(): View = View(this).apply {
        setBackgroundColor(palette.borderSubtleArgb.toInt())
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(1),
        ).apply {
            topMargin = dp(14)
            bottomMargin = dp(8)
        }
    }

    private fun roundedBox(fillColor: Int, strokeColor: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fillColor)
            if (strokeColor != 0) setStroke(dp(1), strokeColor)
        }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }
}
