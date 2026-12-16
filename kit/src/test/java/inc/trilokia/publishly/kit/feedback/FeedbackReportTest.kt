package inc.trilokia.publishly.kit.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.URLDecoder
import kotlin.random.Random

class FeedbackReportTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `app keys and ticket prefixes from the real app names`() {
        assertEquals("cardjuggler", FeedbackReport.appKeyOf("Card Juggler"))
        assertEquals("convert", FeedbackReport.appKeyOf("Convert+"))
        assertEquals("tvdock", FeedbackReport.appKeyOf("TV Dock+"))
        assertEquals("CJ", FeedbackReport.ticketPrefix("Card Juggler"))
        assertEquals("TD", FeedbackReport.ticketPrefix("TVDock"))
        assertEquals("SC", FeedbackReport.ticketPrefix("ScamCheck"))
        assertEquals("CO", FeedbackReport.ticketPrefix("Convert+"))
        assertEquals("FB", FeedbackReport.ticketPrefix("+++"))
    }

    @Test
    fun `tickets are a prefix and four easy-to-read characters`() {
        val random = Random(7)
        repeat(200) {
            val t = FeedbackReport.newTicket("CJ", random)
            assertTrue(t, Regex("CJ-[2-9A-HJKMNP-Z]{4}").matches(t))
        }
    }

    @Test
    fun `the subject has one shape for every app`() {
        assertEquals(
            "[cardjuggler] Bug · 1.4.2 (42) · #CJ-7F3A",
            FeedbackReport.subject("cardjuggler", FeedbackKind.BUG, "1.4.2", 42, "CJ-7F3A"),
        )
        assertEquals("report-CJ-7F3A.txt", FeedbackReport.fileName("CJ-7F3A"))
    }

    @Test
    fun `plus addresses`() {
        assertEquals("you+cardjuggler@gmail.com", FeedbackSend.plusAddress("you@gmail.com", "cardjuggler"))
        assertEquals("you+tvdock@gmail.com", FeedbackSend.plusAddress("you+old@gmail.com", "tvdock"))
        assertEquals("not-an-address", FeedbackSend.plusAddress("not-an-address", "x"))
        assertEquals("you@gmail.com", FeedbackSend.Email("you@gmail.com").addressFor("x"))
        assertEquals("you+x@gmail.com", FeedbackSend.Email("you@gmail.com", plusTag = true).addressFor("x"))
    }

    @Test
    fun `sections line up and empty ones are left out`() {
        val text = FeedbackReport.format(
            "Feedback report CJ-7F3A",
            listOf(
                FeedbackReport.Section("Message", listOf("Type" to "Bug", "Rating" to "2 / 5"), "Offers don't load on Flipkart"),
                FeedbackReport.Section("Empty"),
                FeedbackReport.Section("Steps", text = "12-07 14:02:11 Opened Shop tab"),
            ),
        )
        assertEquals(
            """
            Feedback report CJ-7F3A

            == Message ==
            Type:   Bug
            Rating: 2 / 5

            Offers don't load on Flipkart

            == Steps ==
            12-07 14:02:11 Opened Shop tab

            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `GitHub links are cut to fit`() {
        val body = "x".repeat(20_000)
        val url = FeedbackReport.gitHubIssueUrl("Trilokia", "publishly-android", "Bug: offers", body, listOf("bug", "from app"))
        assertTrue(url.length <= 7000)
        assertTrue(url.startsWith("https://github.com/Trilokia/publishly-android/issues/new?title=Bug%3A%20offers&labels=bug%2Cfrom%20app&body="))
        val decoded = URLDecoder.decode(url.substringAfter("&body="), "UTF-8")
        assertTrue(decoded.endsWith("(cut to fit the link)"))
        // One note, not one per round
        assertEquals(1, Regex("cut to fit").findAll(decoded).count())
        val short = FeedbackReport.gitHubIssueUrl("a", "b", "t", "hello world")
        assertEquals("https://github.com/a/b/issues/new?title=t&body=hello%20world", short)
    }

    @Test
    fun `the crash file reads back`() {
        val text = "time=1765101234567\nThread: main\nVersion: 1.1 (2)\n\njava.lang.IllegalStateException: boom\n\tat a.b.C.d(C.kt:1)\n\n--- Logcat at the crash ---\n12-07 14:02:11.123 1 1 E x: y\n"
        val p = CrashCatcher.parse(text)!!
        assertEquals(AppProblem.Kind.CRASH, p.kind)
        assertEquals(1765101234567, p.time)
        assertEquals("java.lang.IllegalStateException: boom", p.summary)
        assertTrue(p.details.startsWith("Thread: main"))
        assertTrue(p.details.contains("--- Logcat at the crash ---"))
        assertNull(CrashCatcher.parse("garbage"))
    }

    @Test
    fun `the newest problem wins and a crash isn't counted twice`() {
        val own = AppProblem(AppProblem.Kind.CRASH, 100_000, "java.lang.X", "trace")
        val sameCrash = AppProblem(AppProblem.Kind.CRASH, 103_000, "crash", "")
        val anr = AppProblem(AppProblem.Kind.ANR, 50_000, "Input dispatching timed out", "")
        val nativeLater = AppProblem(AppProblem.Kind.NATIVE_CRASH, 200_000, "signal 11", "")
        assertEquals(own, Problems.pick(own, listOf(sameCrash, anr), after = 0))
        assertEquals(nativeLater, Problems.pick(own, listOf(sameCrash, anr, nativeLater), after = 0))
        assertEquals(anr, Problems.pick(null, listOf(anr), after = 0))
        // Seen ones and old ones stay quiet
        assertNull(Problems.pick(own, listOf(sameCrash, anr), after = 150_000))
        // Without the kit's own record (crash catching off), the system's crash is reported
        assertEquals(sameCrash, Problems.pick(null, listOf(sameCrash, anr), after = 0))
    }

    @Test
    fun `steps are stamped, cut, and survive a restart`() {
        val line = FeedbackSteps.line("Opened\nShop tab", 0)
        assertTrue(line, Regex("""\d\d-\d\d \d\d:\d\d:\d\d Opened Shop tab""").matches(line))
        assertTrue(FeedbackSteps.line("x".repeat(500), 0).endsWith("x…"))

        val file = File(tmp.root, "steps.log")
        val steps = FeedbackSteps(file, max = 3)
        (1..5).forEach { steps.add("step $it", 0) }
        assertEquals(listOf("step 3", "step 4", "step 5"), steps.snapshot().map { it.substringAfterLast(' ').let { n -> "step $n" } })
        steps.flushNow()
        val again = FeedbackSteps(file, max = 3)
        again.add("step 6", 0)
        // Wait for the background load of the old file
        val deadline = System.currentTimeMillis() + 2000
        while (again.snapshot().size < 3 && System.currentTimeMillis() < deadline) Thread.sleep(10)
        assertEquals(listOf("4", "5", "6"), again.snapshot().map { it.substringAfterLast(' ') })
        assertFalse(file.readText().isBlank())
    }

    @Test
    fun `a crash writes each step once, whatever the writer is doing`() {
        repeat(300) { round ->
            val file = File(tmp.root, "steps$round.log")
            file.writeText("12-07 14:02:11 step 0\n")
            val steps = FeedbackSteps(file, max = 10)
            (1..5).forEach { steps.add("step $it", 0) }
            steps.flushNow()
            // Never empty or half written either, so it can be read at once
            assertEquals((0..5).map { "step $it" }, file.readLines().map { it.drop(15) })
            steps.add("step 6", 0)
            steps.flushNow()
            assertEquals((0..6).map { "step $it" }, file.readLines().map { it.drop(15) })
        }
    }
}
