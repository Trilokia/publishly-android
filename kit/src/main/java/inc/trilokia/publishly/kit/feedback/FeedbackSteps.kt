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
    private var fileLines = 0
    private val writer = Executors.newSingleThreadExecutor { r -> Thread(r, "PublishlyKit.Feedback").apply { isDaemon = true } }

    init {
        writer.execute { load() }
    }

    /** Adds one step, stamped with the time. Newlines become spaces; very long text is cut. */
    fun add(message: String, now: Long = System.currentTimeMillis()) {
        val line = line(message, now)
        synchronized(lines) {
            lines.addLast(line)
            while (lines.size > max) lines.removeFirst()
        }
        writer.execute { append(line) }
    }

    /** The steps, oldest first. */
    fun snapshot(): List<String> = synchronized(lines) { lines.toList() }

    /** Writes everything now, on the calling thread: the crash handler's last act. */
    internal fun flushNow() {
        runCatching { write(snapshot()) }
    }

    private fun load() {
        val old = runCatching { if (file.exists()) file.readLines() else emptyList() }.getOrDefault(emptyList())
        synchronized(lines) {
            // Steps added before the file was read come after the old ones
            val added = lines.toList()
            lines.clear()
            (old + added).takeLast(max).forEach { lines.addLast(it) }
        }
        // The file gets the old ones only; the appends already queued add the new ones
        runCatching { write(old.takeLast(max)) }
    }

    private fun append(line: String) {
        runCatching {
            file.parentFile?.mkdirs()
            file.appendText(line + "\n")
            fileLines++
            if (fileLines > max * 2) write(snapshot())
        }
    }

    private fun write(all: List<String>) {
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
