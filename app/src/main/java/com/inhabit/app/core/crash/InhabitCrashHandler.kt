package com.inhabit.app.core.crash

import android.content.Context
import android.os.Build
import com.inhabit.app.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight offline uncaught-exception recorder writing the most recent crash report
 * to `File(filesDir, "last_crash.txt")` so users can copy details without ADB or cloud SDKs.
 */
object InhabitCrashHandler {

    const val CRASH_FILE_NAME = "last_crash.txt"
    private const val MAX_REPORT_CHARS = 16_000

    @Volatile
    private var installed = false

    fun crashFile(context: Context): File = File(context.applicationContext.filesDir, CRASH_FILE_NAME)

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appContext = context.applicationContext
            val targetFile = crashFile(appContext)
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    writeCrashReport(
                        file = targetFile,
                        throwable = throwable,
                        threadName = thread.name,
                        appVersionName = BuildConfig.VERSION_NAME,
                        appVersionCode = BuildConfig.VERSION_CODE,
                        androidRelease = Build.VERSION.RELEASE ?: "unknown",
                        sdkInt = Build.VERSION.SDK_INT,
                        manufacturer = Build.MANUFACTURER ?: "unknown",
                        model = Build.MODEL ?: "unknown",
                    )
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    fun formatCrashReport(
        throwable: Throwable,
        threadName: String,
        appVersionName: String,
        appVersionCode: Int,
        androidRelease: String,
        sdkInt: Int,
        manufacturer: String,
        model: String,
        timestampMs: Long = System.currentTimeMillis(),
    ): String {
        val timestamp = runCatching {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(timestampMs))
        }.getOrDefault(timestampMs.toString())

        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val rawTrace = sw.toString().trim()

        val header = buildString {
            appendLine("Inhabit crash report")
            appendLine("Time: $timestamp")
            appendLine("App: v$appVersionName ($appVersionCode)")
            appendLine("Android: $androidRelease (API $sdkInt)")
            appendLine("Device: $manufacturer $model".trim())
            appendLine("Thread: $threadName")
            appendLine()
            appendLine("Stack trace:")
        }
        val remaining = (MAX_REPORT_CHARS - header.length).coerceAtLeast(256)
        val body = if (rawTrace.length > remaining) {
            rawTrace.take(remaining) + "\n... (truncated)"
        } else {
            rawTrace
        }
        return header + body
    }

    fun writeCrashReport(
        file: File,
        throwable: Throwable,
        threadName: String,
        appVersionName: String,
        appVersionCode: Int,
        androidRelease: String,
        sdkInt: Int,
        manufacturer: String,
        model: String,
        timestampMs: Long = System.currentTimeMillis(),
    ): Boolean = runCatching {
        file.parentFile?.mkdirs()
        val report = formatCrashReport(
            throwable = throwable,
            threadName = threadName,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            androidRelease = androidRelease,
            sdkInt = sdkInt,
            manufacturer = manufacturer,
            model = model,
            timestampMs = timestampMs,
        )
        file.writeText(report, Charsets.UTF_8)
        true
    }.getOrDefault(false)

    fun readCrashReport(file: File): String? = runCatching {
        if (!file.exists() || !file.isFile || file.length() <= 0L) {
            null
        } else {
            file.readText(Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
        }
    }.getOrNull()

    fun clearCrashReport(file: File): Boolean = runCatching {
        if (file.exists()) file.delete() else true
    }.getOrDefault(false)

    fun readPendingReport(context: Context): String? = readCrashReport(crashFile(context))

    fun clearPendingReport(context: Context): Boolean = clearCrashReport(crashFile(context))
}
