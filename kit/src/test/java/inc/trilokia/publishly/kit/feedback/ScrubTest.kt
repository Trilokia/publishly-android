package inc.trilokia.publishly.kit.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrubTest {
    @Test
    fun `logcat columns are left alone`() {
        // threadtime format, five-digit process and thread ids (a pair of them looks like "98765 43210")
        val lines = listOf(
            "12-07 14:02:11.123 14521 14538 I ActivityTaskManager: Displayed inc.trilokia.cardjuggler/.MainActivity for user 0: +412ms",
            "12-07 14:02:11.456  4521  4521 D CardPerks: Loaded 12 offers in 85 ms",
            "12-07 14:02:12.001 14521 14600 W System.err: \tat inc.trilokia.cardjuggler.offers.OfferRepo.load(OfferRepo.kt:120)",
        )
        for (line in lines) assertEquals(line, Scrub.text(line))
    }

    @Test
    fun `emails go`() {
        val out = Scrub.text("12-07 14:02:11.123 14521 14538 I Auth: signed in as ravi.kumar+test@gmail.com ok")
        assertEquals("12-07 14:02:11.123 14521 14538 I Auth: signed in as [email] ok", out)
    }

    @Test
    fun `Indian and international phone numbers go`() {
        assertEquals("call [phone] now", Scrub.text("call +91 98765 43210 now"))
        assertEquals("call [phone] now", Scrub.text("call +919876543210 now"))
        assertEquals("otp to [phone]", Scrub.text("otp to 9876543210"))
        assertEquals("US [phone].", Scrub.text("US (555) 123-4567."))
    }

    @Test
    fun `long numbers that are not phones stay`() {
        // Millisecond timestamps (13 digits) and order ids with letters are not phone numbers
        assertEquals("at 1765101234567 order OD3301234567890", Scrub.text("at 1765101234567 order OD3301234567890"))
    }

    @Test
    fun `link queries go, the host and path stay`() {
        val out = Scrub.text("Loading https://www.flipkart.com/apple-iphone-16/p/itm123?pid=MOBH&affid=me&token=abc then done")
        assertEquals("Loading https://www.flipkart.com/apple-iphone-16/p/itm123?… then done", out)
    }

    @Test
    fun `tokens go, long words and class names stay`() {
        val out = Scrub.text("Authorization: Bearer eyJhbGciOiJIUzI1NiJ9eyJzdWIiOiIxMjM0NTY3ODkwIn0 sent")
        assertEquals("Authorization: Bearer [token] sent", out)
        val trace = "at androidx.compose.runtime.internal.ComposableLambdaImpl.invoke(ComposableLambda.jvm.kt:121)"
        assertEquals(trace, Scrub.text(trace))
        val word = "Pneumonoultramicroscopicsilicovolcanoconiosis"
        assertEquals(word, Scrub.text(word))
    }

    @Test
    fun `a real crash trace keeps its meaning`() {
        val trace = """
            java.lang.IllegalStateException: Sample crash from the Feedback demo
            	at inc.trilokia.publishly.kit.sample.MainActivityKt${'$'}HomeScreen${'$'}1.invoke(MainActivity.kt:301)
            	at androidx.compose.foundation.ClickableNode${'$'}clickPointerInput${'$'}3.invoke-k-4lQ0M(Clickable.kt:639)
        """.trimIndent()
        val out = Scrub.text(trace)
        assertEquals(trace, out)
        assertFalse(out.contains("[phone]"))
        assertTrue(out.startsWith("java.lang.IllegalStateException"))
    }
}
