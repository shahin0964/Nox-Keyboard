package com.nox.keyboard.core.media

import android.content.ClipDescription
import android.net.Uri
import android.os.Build
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat

/**
 * Inspects target application's declared MIME capabilities via [EditorInfoCompat]
 * and commits rich content (GIFs/Stickers) via [InputConnectionCompat.commitContent].
 * Never pretends unsupported apps accept image insertion.
 */
object MediaContentCapability {

    fun supportedMimeTypes(editorInfo: EditorInfo?): Array<String> {
        if (editorInfo == null) return emptyArray()
        return EditorInfoCompat.getContentMimeTypes(editorInfo)
    }

    fun supportsMimeType(editorInfo: EditorInfo?, mimeType: String): Boolean {
        val supported = supportedMimeTypes(editorInfo)
        return supported.any { pattern ->
            ClipDescription.compareMimeTypes(mimeType, pattern)
        }
    }

    fun commitRichMedia(
        inputConnection: InputConnection?,
        editorInfo: EditorInfo?,
        contentUri: Uri,
        mimeType: String,
        description: String,
        linkUri: Uri? = null,
    ): Boolean {
        val ic = inputConnection ?: return false
        val info = editorInfo ?: return false
        if (!supportsMimeType(info, mimeType)) {
            return false
        }

        val contentInfo = InputContentInfoCompat(
            contentUri,
            ClipDescription(description, arrayOf(mimeType)),
            linkUri,
        )
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
        } else {
            0
        }
        return InputConnectionCompat.commitContent(ic, info, contentInfo, flags, null)
    }
}
