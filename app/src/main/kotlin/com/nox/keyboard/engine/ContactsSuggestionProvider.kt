package com.nox.keyboard.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

/**
 * Local-only Contact Name Suggestion loader (Gboard-style "Suggest Contacts").
 * Strictly opt-in: only reads display names when the user enables "Suggest Contacts"
 * and grants READ_CONTACTS permission. Names stay in memory and are never uploaded.
 */
object ContactsSuggestionProvider {

    fun hasContactsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun loadContactNames(context: Context, limit: Int = 500): List<String> {
        if (!hasContactsPermission(context)) return emptyList()
        val result = LinkedHashSet<String>()
        runCatching {
            val projection = arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} ASC"
            )?.use { cursor ->
                val colIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                if (colIdx < 0) return@use
                while (cursor.moveToNext() && result.size < limit) {
                    val full = cursor.getString(colIdx)?.trim().orEmpty()
                    if (full.length in 2..40) {
                        result.add(full)
                        val firstPart = full.substringBefore(' ').trim()
                        if (firstPart.length >= 2 && firstPart != full) {
                            result.add(firstPart)
                        }
                    }
                }
            }
        }
        return result.toList()
    }
}
