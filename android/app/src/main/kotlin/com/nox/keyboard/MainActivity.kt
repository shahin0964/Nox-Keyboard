package com.nox.keyboard

import android.content.res.Configuration
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.nox.keyboard.core.config.NoxIdentity
import com.nox.keyboard.themes.NoxDesignTokens

/**
 * Companion host activity for Nox Keyboard (`com.nox.keyboard`).
 *
 * Provides native Android Settings integration to enable and select Nox Keyboard
 * as the active system input method, and live status verification via [NoxPlatformBridgeImpl].
 */
class MainActivity : AppCompatActivity() {

    private lateinit var statusTextView: TextView
    private lateinit var bridge: NoxPlatformBridgeImpl

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bridge = (application as NoxApplication).container.bridgeHandler

        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val palette = if (isDark) NoxDesignTokens.Dark else NoxDesignTokens.Light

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

        val title = TextView(this).apply {
            text = NoxIdentity.APPLICATION_NAME
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
        }

        val subtitle = TextView(this).apply {
            text = "${NoxIdentity.ORGANIZATION} · ${NoxIdentity.PACKAGE_NAME}"
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(4), 0, dp(16))
        }

        statusTextView = TextView(this).apply {
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, 0, 0, dp(16))
        }

        val enableButton = Button(this).apply {
            text = "1. Enable Nox Keyboard in Android Settings"
            setOnClickListener { bridge.openSystemImeSettings() }
        }

        val selectButton = Button(this).apply {
            text = "2. Select Nox Keyboard as Default"
            setOnClickListener { bridge.openInputMethodPicker() }
        }

        val testFieldLabel = TextView(this).apply {
            text = "Quick Typing Check"
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(20), 0, dp(6))
        }

        val testInput = EditText(this).apply {
            hint = "Tap here to test Nox Keyboard..."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setTextColor(palette.textPrimaryArgb.toInt())
            setHintTextColor(palette.textSecondaryArgb.toInt())
        }

        content.addView(title)
        content.addView(subtitle)
        content.addView(statusTextView)
        content.addView(enableButton)
        content.addView(selectButton)
        content.addView(testFieldLabel)
        content.addView(testInput)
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
        statusTextView.text = buildString {
            appendLine("Enabled in Android Settings: ${if (enabled) "Yes" else "No"}")
            append("Selected as Default IME: ${if (selected) "Yes" else "No"}")
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }
}
