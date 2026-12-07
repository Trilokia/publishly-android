package inc.trilokia.publishly.kit.feedback

import java.io.File
import java.net.URLEncoder
import kotlin.random.Random

/** What a message is about. [word] goes in the mail subject in English, in every language, so mail filters work. */
enum class FeedbackKind(val word: String) { BUG("Bug"), IDEA("Idea"), QUESTION("Question"), OTHER("Other") }

/**
 * One message, as the form has it. [ticket] names it in the subject, the file name and the report:
 * make it once per form with [Feedback.newTicket], so what the preview shows is what is sent.
 */
data class FeedbackDraft(
    val ticket: String,
    val kind: FeedbackKind = FeedbackKind.BUG,
    val message: String = "",
    /** The rating that led here, 1 to 5, from the review prompt; 0 when there was none. */
    val stars: Int = 0,
    /** The user's email, for a reply. Only [FeedbackSend.Webhook] asks for it: a mail already has it. */
    val contact: String = "",
    /** Attach the device details, the last crash, the steps and the app's logcat. */
    val includeDetails: Boolean = true,
    /** A picture the user picked, already copied and shrunk by [Feedback.importScreenshot]. */
    val screenshot: File? = null,
)

/** How sending went. */
enum class FeedbackResult {
    /** The mail app or the browser opened with the message; the user sends it from there. */
    OPENED,

    /** The webhook took it. */
    SENT,

    /** No mail app (common on TVs) or no browser. */
    NO_APP,

    /** The webhook failed or there was no network. The form keeps the text, to try again. */
    FAILED,
}

/** A crash or freeze from an earlier run, read on the next start. */
data class AppProblem(
    val kind: Kind,
    /** When it happened, in epoch milliseconds. */
    val time: Long,
    /** One line: the exception, or Android's description. */
    val summary: String,
    /** The stack trace (and the logcat at the moment of a crash), or the ANR's thread dump. */
    val details: String,
) {
    enum class Kind(val label: String) { CRASH("Crash"), NATIVE_CRASH("Native crash"), ANR("App not responding") }
}

/** The text of a report, the mail subject and the ids: pure Kotlin, so all of it is tested on the JVM. */
object FeedbackReport {
    /** Ticket letters: no 0/O, 1/I/L, so a ticket read aloud or retyped stays right. */
    private const val TICKET_CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"

    /** One heading of the report, with `key: value` [rows] and/or free [text]. */
    data class Section(val title: String, val rows: List<Pair<String, String>> = emptyList(), val text: String? = null)

    /** `CP-7F3A`: [prefix], a dash and four characters. */
    fun newTicket(prefix: String, random: Random = Random.Default): String =
        prefix + "-" + (1..4).map { TICKET_CHARS[random.nextInt(TICKET_CHARS.length)] }.joinToString("")

    /** "Card Juggler" → "cardjuggler": lower-case letters and digits, for subjects and plus addresses. */
    fun appKeyOf(appName: String): String = appName.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }.ifEmpty { "app" }

    /** The initials of the app name's words: "Card Juggler" → "CJ", "TVDock" → "TD", "ScamCheck" → "SC"; one word gives two letters. */
    fun ticketPrefix(appName: String): String {
        val words = Regex("""[A-Z]+(?![a-z])|[A-Z]?[a-z]+|\d+""").findAll(appName).map { it.value }.toList()
        val prefix = if (words.size >= 2) words.take(3).joinToString("") { it.take(1) } else words.firstOrNull().orEmpty().take(2)
        return prefix.uppercase().ifEmpty { "FB" }
    }

    /** `[cardjuggler] Bug · 1.4.2 (42) · #CJ-7F3A`: the same shape for every app, for mail filters and search. */
    fun subject(appKey: String, kind: FeedbackKind, versionName: String, versionCode: Long, ticket: String): String =
        "[$appKey] ${kind.word} · $versionName ($versionCode) · #$ticket"

    /** `report-CJ-7F3A.txt` */
    fun fileName(ticket: String): String = "report-$ticket.txt"

    /** The report file: a title line, then each section as `== Title ==`, its rows lined up, then its text. */
    fun format(title: String, sections: List<Section>): String = buildString {
        append(title).append('\n')
        for (s in sections) {
            if (s.rows.isEmpty() && s.text.isNullOrBlank()) continue
            append("\n== ").append(s.title).append(" ==\n")
            val width = s.rows.maxOfOrNull { it.first.length } ?: 0
            for ((key, value) in s.rows) append(key).append(':').append(" ".repeat(width - key.length + 1)).append(value).append('\n')
            if (!s.text.isNullOrBlank()) {
                if (s.rows.isNotEmpty()) append('\n')
                append(s.text.trimEnd()).append('\n')
            }
        }
    }

    /**
     * The new-issue page of [owner]/[repo] with [title] and [body] filled in. Browsers and GitHub
     * refuse very long links, so the body is cut (with a note) until the link fits [maxLength].
     */
    fun gitHubIssueUrl(owner: String, repo: String, title: String, body: String, labels: List<String> = emptyList(), maxLength: Int = 7000): String {
        fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
        fun url(b: String) = buildString {
            append("https://github.com/").append(owner).append('/').append(repo).append("/issues/new?title=").append(enc(title))
            if (labels.isNotEmpty()) append("&labels=").append(enc(labels.joinToString(",")))
            append("&body=").append(enc(b))
        }
        var link = url(body)
        var keep = body.length
        while (link.length > maxLength && keep > 200) {
            keep = (keep * 0.85).toInt()
            link = url(body.take(keep).trimEnd() + "\n\n(cut to fit the link)")
        }
        return link
    }
}
