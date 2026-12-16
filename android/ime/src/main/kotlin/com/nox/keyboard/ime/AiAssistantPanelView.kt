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
import com.nox.keyboard.ai.AiActionType
import com.nox.keyboard.ai.AiWritingResult
import com.nox.keyboard.themes.NoxThemePalette

data class AiPanelState(
    val selectedAction: AiActionType? = null,
    val isProcessing: Boolean = false,
    val result: AiWritingResult? = null,
)

/**
 * Pure native Android View panel for the Patch 12 AI Writing Assistant.
 *
 * UX & privacy guarantees:
 * - Clearly discloses online external gateway processing vs offline local typing.
 * - Requires explicit user tap on an action; never sends keystrokes automatically.
 * - Never replaces user text without explicit Insert, Replace, or Copy confirmation.
 * - Supports Cancel during in-flight requests and Retry on recoverable errors.
 */
class AiAssistantPanelView(
    context: Context,
    private val callbacks: PanelCallbacks,
) : LinearLayout(context) {

    interface PanelCallbacks {
        fun onAiActionSelected(action: AiActionType)
        fun onAiCancelRequest()
        fun onAiRetryRequest()
        fun onAiInsertResult(text: String)
        fun onAiReplaceWithResult(text: String)
        fun onAiCopyResult(text: String)
        fun onAiClosePanel()
    }

    init {
        orientation = VERTICAL
    }

    fun render(state: AiPanelState, palette: NoxThemePalette) {
        removeAllViews()
        setBackgroundColor(palette.backgroundArgb.toInt())
        setPadding(dp(10), dp(8), dp(10), dp(10))

        // Header
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        val title = TextView(context).apply {
            text = "✦ AI Writing Assistant"
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = buildChip("⌨", false, palette) { callbacks.onAiClosePanel() }
        header.addView(title)
        header.addView(closeBtn)
        addView(header)

        // Offline vs Online disclosure
        val disclosure = TextView(context).apply {
            text = "Online AI Gateway · Selected text is sent only when you tap an action (offline typing stays local)"
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(0, dp(3), 0, dp(8))
        }
        addView(disclosure)

        val aiResult = state.result
        when {
            state.isProcessing -> renderProcessing(state, palette)
            aiResult is AiWritingResult.Success -> renderSuccessResult(aiResult, palette)
            aiResult != null -> renderStatusMessage(aiResult, palette)
            else -> renderActionGrid(palette)
        }
    }

    private fun renderActionGrid(palette: NoxThemePalette) {
        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(170))
        }
        val grid = LinearLayout(context).apply { orientation = VERTICAL }

        AiActionType.entries.chunked(3).forEach { chunk ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
            }
            chunk.forEach { action ->
                val btn = TextView(context).apply {
                    text = action.label
                    contentDescription = "AI ${action.label}"
                    gravity = Gravity.CENTER
                    maxLines = 1
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(palette.textPrimaryArgb.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    background = GradientDrawable().apply {
                        cornerRadius = dp(8).toFloat()
                        setColor(palette.surfaceArgb.toInt())
                        setStroke(dp(1), palette.borderSubtleArgb.toInt())
                    }
                    setPadding(dp(6), dp(10), dp(6), dp(10))
                    layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(dp(3), 0, dp(3), 0)
                    }
                    setOnClickListener { callbacks.onAiActionSelected(action) }
                }
                row.addView(btn)
            }
            grid.addView(row)
        }

        scroll.addView(grid)
        addView(scroll)
    }

    private fun renderProcessing(state: AiPanelState, palette: NoxThemePalette) {
        val box = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(160))
        }
        val label = TextView(context).apply {
            text = "Processing ${state.selectedAction?.label ?: "request"}…"
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.accentArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, 0, 0, dp(12))
        }
        val cancelBtn = buildChip("Cancel Request", false, palette) {
            callbacks.onAiCancelRequest()
        }
        box.addView(label)
        box.addView(cancelBtn)
        addView(box)
    }

    private fun renderSuccessResult(result: AiWritingResult.Success, palette: NoxThemePalette) {
        val preview = TextView(context).apply {
            text = result.outputText
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(palette.surfaceArgb.toInt())
                setStroke(dp(1), palette.borderSubtleArgb.toInt())
            }
            setPadding(dp(10), dp(10), dp(10), dp(10))
            maxLines = 4
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        }
        addView(preview)

        // Explicit confirmation buttons: Replace | Insert | Copy
        val actionsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        actionsRow.addView(buildFlexAction("Replace", true, palette) {
            callbacks.onAiReplaceWithResult(result.outputText)
        })
        actionsRow.addView(buildFlexAction("Insert", false, palette) {
            callbacks.onAiInsertResult(result.outputText)
        })
        actionsRow.addView(buildFlexAction("Copy", false, palette) {
            callbacks.onAiCopyResult(result.outputText)
        })
        addView(actionsRow)
    }

    private fun renderStatusMessage(result: AiWritingResult, palette: NoxThemePalette) {
        val (message, canRetry) = when (result) {
            AiWritingResult.BlockedSensitiveField ->
                "AI is disabled in password, PIN, and sensitive fields for your security." to false
            AiWritingResult.DisabledByPrivacy ->
                "AI Assistant is OFF. Enable it in Nox Keyboard Settings." to false
            AiWritingResult.ConsentRequired ->
                "External AI processing consent is required in Settings before sending text." to false
            AiWritingResult.GatewayNotAuthorized ->
                "AI backend gateway session is not authorized. Sign in or configure gateway in Settings." to false
            AiWritingResult.EmptyInput ->
                "Select or type text first, then tap an AI action." to false
            AiWritingResult.Cancelled ->
                "AI request cancelled." to true
            is AiWritingResult.Failure ->
                result.message to result.isRetryable
            is AiWritingResult.Success -> "" to false
        }

        val box = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(160))
        }
        val msgView = TextView(context).apply {
            text = message
            gravity = Gravity.CENTER
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(8), dp(8), dp(8), dp(12))
        }
        box.addView(msgView)

        if (canRetry) {
            box.addView(buildChip("Retry", true, palette) { callbacks.onAiRetryRequest() })
        }
        addView(box)
    }

    private fun buildChip(
        label: String,
        accent: Boolean,
        palette: NoxThemePalette,
        onClick: () -> Unit,
    ): TextView = TextView(context).apply {
        text = label
        typeface = Typeface.DEFAULT_BOLD
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setTextColor(if (accent) Color.WHITE else palette.textPrimaryArgb.toInt())
        background = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(if (accent) palette.accentArgb.toInt() else palette.keySecondaryArgb.toInt())
        }
        setPadding(dp(12), dp(8), dp(12), dp(8))
        setOnClickListener { onClick() }
    }

    private fun buildFlexAction(
        label: String,
        accent: Boolean,
        palette: NoxThemePalette,
        onClick: () -> Unit,
    ): TextView = buildChip(label, accent, palette, onClick).apply {
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(dp(3), 0, dp(3), 0)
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
