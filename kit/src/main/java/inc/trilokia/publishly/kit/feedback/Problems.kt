package inc.trilokia.publishly.kit.feedback

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.os.Process
import androidx.annotation.RequiresApi
import java.io.File
import java.io.InputStream
import kotlin.math.abs
import kotlin.system.exitProcess

/** This app's own logcat. Any app may read its own process's lines; no permission, no other apps. */
internal object Logcat {
    fun read(lines: Int, pid: Int = Process.myPid()): String? = runCatching {
        val process = ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", lines.toString(), "--pid", pid.toString())
            .redirectErrorStream(true)
            .start()
        try {
            process.inputStream.bufferedReader().use { it.readText() }
        } finally {
            process.destroy()
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }

    /** [read] on its own thread, giving up after [timeoutMs]: for the crash handler, which must not hang. */
    fun readWithin(lines: Int, timeoutMs: Long): String? {
        var text: String? = null
        val t = Thread { text = read(lines) }.apply { isDaemon = true }
        t.start()
        t.join(timeoutMs)
        return text
    }
}

/**
 * Writes an uncaught exception to a file before the app dies, with the logcat of that moment
 * (lost otherwise: a new process can't read the old one's lines) and the steps. Then hands the
 * crash on to whatever handler was there before (Crashlytics, Android's own), so nothing else
 * changes. Installed once per process.
 */
internal object CrashCatcher {
    @Volatile
    private var installed = false

    fun install(file: File, feedback: Feedback) {
        if (installed) return
        installed = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                feedback.steps.flushNow()
                val logcat = Logcat.readWithin(300, 1500)
                file.parentFile?.mkdirs()
                file.writeText(
                    buildString {
                        append("time=").append(System.currentTimeMillis()).append('\n')
                        append("Thread: ").append(thread.name).append('\n')
                        append("Version: ").append(feedback.versionName).append(" (").append(feedback.versionCode).append(")\n\n")
                        append(error.stackTraceToString().trimEnd()).append('\n')
                        if (logcat != null) append("\n--- Logcat at the crash ---\n").append(logcat.trimEnd()).append('\n')
                    },
                )
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }

    /** The crash written by [install] in an earlier run, or null. */
    fun read(file: File): AppProblem? = runCatching {
        if (!file.exists()) return null
        parse(file.readText())
    }.getOrNull()

    /** The file's text back into a problem: its first line is `time=…`, the first line of the trace is the summary. */
    fun parse(text: String): AppProblem? {
        val first = text.substringBefore('\n')
        val time = first.removePrefix("time=").toLongOrNull() ?: return null
        val details = text.substringAfter('\n').trimStart('\n')
        val trace = details.substringAfter("\n\n", details)
        val summary = trace.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        return AppProblem(AppProblem.Kind.CRASH, time, summary, details.trimEnd())
    }
}

/** Crashes and freezes from earlier runs: the crash file, and on Android 11+ the system's record of how the app last died. */
internal object Problems {
    private const val MAX_TRACE = 48_000

    /**
     * The newest problem after [after]. A Java crash that the system also recorded (within ten
     * seconds of [own]) is the same crash: the kit's own record wins, as it has the stack trace.
     */
    fun pick(own: AppProblem?, exits: List<AppProblem>, after: Long): AppProblem? {
        val others = exits.filter { e -> !(e.kind == AppProblem.Kind.CRASH && own != null && abs(e.time - own.time) < 10_000) }
        return (listOfNotNull(own) + others).filter { it.time > after }.maxByOrNull { it.time }
    }

    /** What Android 11+ remembers about this app's last deaths: crashes, native crashes and ANRs, with the ANR's thread dump. */
    fun exits(context: Context): List<AppProblem> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) runCatching { exits30(context) }.getOrDefault(emptyList()) else emptyList()

    @RequiresApi(Build.VERSION_CODES.R)
    private fun exits30(context: Context): List<AppProblem> {
        val am = context.getSystemService(ActivityManager::class.java) ?: return emptyList()
        return am.getHistoricalProcessExitReasons(context.packageName, 0, 10).mapNotNull { info ->
            val kind = when (info.reason) {
                ApplicationExitInfo.REASON_ANR -> AppProblem.Kind.ANR
                ApplicationExitInfo.REASON_CRASH_NATIVE -> AppProblem.Kind.NATIVE_CRASH
                ApplicationExitInfo.REASON_CRASH -> AppProblem.Kind.CRASH
                else -> return@mapNotNull null
            }
            // The ANR's trace is text (every thread's stack, main first); a native crash's is a binary tombstone, so left out
            val trace = if (kind == AppProblem.Kind.ANR) runCatching { info.traceInputStream?.use { readCapped(it) } }.getOrNull() else null
            val description = info.description.orEmpty()
            AppProblem(
                kind = kind,
                time = info.timestamp,
                summary = description.ifBlank { kind.label },
                details = buildString {
                    append("Process: ").append(info.processName).append('\n')
                    if (description.isNotBlank()) append("Description: ").append(description).append('\n')
                    append("Memory at the time: ").append(info.pss / 1024).append(" MB PSS, ").append(info.rss / 1024).append(" MB RSS\n")
                    if (!trace.isNullOrBlank()) append('\n').append(trace.trimEnd()).append('\n')
                },
            )
        }
    }

    private fun readCapped(input: InputStream): String {
        val bytes = input.readNBytesCompat(MAX_TRACE)
        val text = String(bytes, Charsets.UTF_8)
        return if (bytes.size >= MAX_TRACE) "$text\n… (cut)" else text
    }

    private fun InputStream.readNBytesCompat(max: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (out.size() < max) {
            val n = read(buffer, 0, minOf(buffer.size, max - out.size()))
            if (n < 0) break
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }
}
