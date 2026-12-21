package com.nox.keyboard.diag

import android.content.Context
import android.os.Build
import android.util.Log
import com.nox.keyboard.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashReport(val file: File, val timeMs: Long, val title: String, val body: String, val fatal: Boolean)

/**
 * Built-in crash reporter (v1.1.0) — works without Firebase or any setup.
 *
 * - Fatal crashes (app or keyboard) are written to `files/crash_logs/` before Android closes the app.
 * - Handled errors (caught by our safety nets) are recorded as "non-fatal" so problems on a
 *   particular phone can still be seen.
 * - The companion app shows them in Settings → Crash Reports with Copy / Share buttons.
 */
object NoxCrashReporter {

    private const val TAG = "NoxCrash"
    private const val DIR = "crash_logs"
    private const val MAX_REPORTS = 20
    private const val MAX_NONFATAL_PER_RUN = 15

    @Volatile private var appContext: Context? = null
    @Volatile private var nonFatalThisRun = 0
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(error, fatal = true, where = "thread ${thread.name}") }
            if (previous != null) previous.uncaughtException(thread, error)
            else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    /** Records a handled error (does not crash anything). */
    fun recordNonFatal(where: String, error: Throwable) {
        Log.w(TAG, "Non-fatal in $where", error)
        if (nonFatalThisRun >= MAX_NONFATAL_PER_RUN) return
        nonFatalThisRun++
        runCatching { write(error, fatal = false, where = where) }
    }

    private fun dir(): File? = appContext?.let { File(it.filesDir, DIR).apply { mkdirs() } }

    private fun write(error: Throwable, fatal: Boolean, where: String) {
        val d = dir() ?: return
        val now = System.currentTimeMillis()
        val sw = StringWriter()
        error.printStackTrace(PrintWriter(sw))
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(now))
        val text = buildString {
            appendLine(if (fatal) "FATAL CRASH" else "Handled error (non-fatal)")
            appendLine("Time: $stamp")
            appendLine("Where: $where")
            appendLine("App: Nox Keyboard ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine()
            append(sw.toString().take(12_000))
        }
        File(d, "${if (fatal) "crash" else "error"}_$now.txt").writeText(text)
        trim(d)
    }

    private fun trim(d: File) {
        val files = d.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        files.drop(MAX_REPORTS).forEach { it.delete() }
    }

    fun reports(context: Context): List<CrashReport> {
        val d = File(context.filesDir, DIR)
        val files = d.listFiles()?.filter { it.isFile && it.name.endsWith(".txt") } ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }.mapNotNull { f ->
            runCatching {
                val body = f.readText()
                val lines = body.lines()
                val exceptionLine = lines.drop(7).firstOrNull { it.isNotBlank() }.orEmpty()
                CrashReport(
                    file = f,
                    timeMs = f.lastModified(),
                    title = exceptionLine.take(140),
                    body = body,
                    fatal = f.name.startsWith("crash_")
                )
            }.getOrNull()
        }
    }

    fun fatalCount(context: Context): Int = reports(context).count { it.fatal }

    fun clear(context: Context) {
        File(context.filesDir, DIR).listFiles()?.forEach { it.delete() }
    }
}
