package inc.trilokia.publishly.kit.feedback

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * The last few things the user did ("Opened Shop tab", "Checked offers for amazon.in"), written
 * by the app with [Feedback.log]. Unlike logcat they survive a crash and a restart, so a report
 * sent after a crash still says what led to it. Kept in memory and in a small file in the app's
 * own storage; the file is written on a background thread, and at once when the app crashes.
 */
class FeedbackSteps internal constructor(private val file: File, private val max: Int) {
    private val lines = ArrayDeque<String>()
    /** Steps the file doesn't have yet. Guarded by [lines], like the steps themselves. */
    private val unsaved = ArrayDeque<String>()

    // Only one thread at a time works on the file: the writer, or the one that crashed.
    // Taken before [lines], never after it
    private val fileLock = Any()
    private var loaded = false
    private var fileLines = 0
    private val writer = Executors.newSingleThreadExecutor { r -> Thread(r, "PublishlyKit.Feedback").apply { isDaemon = true } }

    init {
        writer.execute { synchronized(fileLock) { load() } }
    }

    /** Adds one step, stamped with the time. Newlines become spaces; very long text is cut. */
    fun add(message: String, now: Long = System.currentTimeMillis()) {
        val line = line(message, now)
        synchronized(lines) {
            lines.addLast(line)
            while (lines.size > max) lines.removeFirst()
            unsaved.addLast(line)
        }
        writer.execute { save() }
    }

    /** The steps, oldest first. */
    fun snapshot(): List<String> = synchronized(lines) { lines.toList() }

    /** Writes everything now, on the calling thread: the crash handler's last act. */
    internal fun flushNow() {
        synchronized(fileLock) {
            load()
            runCatching { writeAll() }
        }
    }

    /** Reads what the last run left, once, whoever comes first. */
    private fun load() {
        if (loaded) return
        loaded = true
        val old = runCatching { if (file.exists()) file.readLines() else emptyList() }.getOrDefault(emptyList())
        fileLines = old.size
        synchronized(lines) {
            // Steps added before the file was read come after the old ones
            val added = lines.toList()
            lines.clear()
            (old + added).takeLast(max).forEach { lines.addLast(it) }
        }
    }

    private fun save() {
        synchronized(fileLock) {
            val new = synchronized(lines) { unsaved.toList().also { unsaved.clear() } }
            // Empty when a crash, or the step before, has written it already
            if (new.isEmpty()) return
            runCatching {
                file.parentFile?.mkdirs()
                file.appendText(new.joinToString("\n", postfix = "\n"))
                fileLines += new.size
                if (fileLines > max * 2) writeAll()
            }
        }
    }

    private fun writeAll() {
        val all = synchronized(lines) {
            unsaved.clear()
            lines.toList()
        }
        file.parentFile?.mkdirs()
        file.writeText(if (all.isEmpty()) "" else all.joinToString("\n", postfix = "\n"))
        fileLines = all.size
    }

    internal companion object {
        private const val MAX_LINE = 300

        /** `12-07 14:02:11 Opened Shop tab`: logcat's date and time format, so the two line up. */
        fun line(message: String, now: Long): String {
            val text = message.replace('\n', ' ').replace('\r', ' ').trim()
            val time = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(Date(now))
            return "$time ${if (text.length > MAX_LINE) text.take(MAX_LINE) + "…" else text}"
        }
    }
}
