package inc.trilokia.publishly.kit.feedback

/**
 * Takes personal details out of technical text (logcat, steps, crash traces) before it leaves the
 * phone: email addresses, phone numbers, the query part of web links (where tokens, search words
 * and session ids live) and long random-looking tokens. The user's own message is never touched:
 * they wrote it and they see it.
 *
 * Pure Kotlin, so it is tested on real log lines in the JVM tests. It leaves logcat's own columns
 * (date, time, process and thread ids) alone.
 */
object Scrub {
    private val urlQuery = Regex("""(\b(?:https?|intent|market)://[^\s?#"'<>]*)\?[^\s#"'<>]*""")
    private val email = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val phone = Regex(
        """(?<![\w.:/+-])(?:\+\d{1,3}[ -]?\d{4,5}[ -]?\d{5,6}|\d{10}|\(?\d{3}\)?[ -]\d{3}[ -]\d{4})(?![\w:-]|\.\d)""",
    )
    private val token = Regex("""[A-Za-z0-9_+\-]{32,}={0,2}""")

    /** [text] with the details above replaced by `[email]`, `[phone]`, `?…` and `[token]`. */
    fun text(text: String): String {
        var s = urlQuery.replace(text) { it.groupValues[1] + "?…" }
        s = email.replace(s, "[email]")
        s = token.replace(s) { m -> if (m.value.any(Char::isDigit) && m.value.any(Char::isLetter)) "[token]" else m.value }
        s = phone.replace(s, "[phone]")
        return s
    }
}
