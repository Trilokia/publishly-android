package inc.trilokia.publishly.kit.drops

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** The talk with the codes address, over real HTTP against a little server that answers the way Apps Script does. */
class DropCodesTest {
    private val requests = CopyOnWriteArrayList<String>()
    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val home = "http://127.0.0.1:${server.localPort}"

    /** The request line and body in, the whole answer out. */
    private var answer: (String) -> String = { ok("{}") }

    init {
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    socket.use {
                        val input = it.getInputStream().bufferedReader()
                        val first = input.readLine() ?: return@use
                        var length = 0
                        while (true) {
                            val header = input.readLine().orEmpty()
                            if (header.isEmpty()) break
                            if (header.startsWith("Content-Length:", true)) length = header.substringAfter(':').trim().toInt()
                        }
                        val body = CharArray(length).also { b -> if (length > 0) input.read(b) }.concatToString()
                        val request = first.removeSuffix(" HTTP/1.1") + (if (body.isEmpty()) "" else " $body")
                        requests += request
                        it.getOutputStream().write(answer(request).toByteArray())
                    }
                }
            }
        }
    }

    @After
    fun close() = server.close()

    private fun ok(body: String, type: String = "application/json") = "HTTP/1.1 200 OK\r\nContent-Type: $type\r\nContent-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n$body"
    private fun redirect(location: String, status: Int = 302) = "HTTP/1.1 $status Moved\r\nLocation: $location\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"

    @Test
    fun `a claim is posted once, and its redirect is followed with GET`() = runBlocking {
        answer = { if (it.startsWith("POST")) redirect("$home/macros/echo?key=1") else ok("""{"code":"ABCD1234EFGH5678IJKL901"}""") }
        assertEquals(ClaimAnswer.Code("ABCD1234EFGH5678IJKL901"), DropCodes.claim("$home/exec", "winter & more", "phone-1"))
        assertEquals(listOf("POST /exec drop=winter+%26+more&phone=phone-1", "GET /macros/echo?key=1"), requests.toList())
    }

    @Test
    fun `the count, also at an address that has a question mark`() = runBlocking {
        answer = { ok("""{"total":50,"left":12}""") }
        assertEquals(DropCount(50, 12, at = 7), DropCodes.count("$home/exec", "winter", 7))
        DropCodes.count("$home/drops.php?app=x", "winter", 7)
        assertEquals(listOf("GET /exec?drop=winter", "GET /drops.php?app=x&drop=winter"), requests.toList())
    }

    @Test
    fun `two phones at once each get an answer of their own`() = runBlocking {
        answer = { if (it.startsWith("POST")) redirect("$home/echo?" + it.substringAfter("phone=")) else ok("""{"code":"CODE-${it.substringAfter('?')}"}""") }
        val codes = (1..8).map { async { DropCodes.claim("$home/exec", "winter", "p$it") } }.awaitAll()
        assertEquals((1..8).map { ClaimAnswer.Code("CODE-p$it") }, codes)
    }

    @Test
    fun `trouble on the way is a failed try, never a crash`() = runBlocking {
        fun fails(reply: String) {
            answer = { reply }
            val got = runBlocking { DropCodes.claim("$home/exec", "winter", "p") }
            assertTrue("$got", got is ClaimAnswer.Failed)
        }
        fails("HTTP/1.1 429 Too Many Requests\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
        fails("HTTP/1.1 500 Oops\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
        fails(redirect("/exec")) // round and round
        fails(ok("<html>Sorry, the script is busy</html>", "text/html"))
        fails(ok("x".repeat(600 * 1024)))
        fails("")
        server.close()
        assertTrue(DropCodes.claim("$home/exec", "winter", "p") is ClaimAnswer.Failed)
    }

    @Test
    fun `the file is fetched the same way`() {
        answer = { if (it == "GET /drops.json") redirect("/new.json", 301) else ok("""{"drops":[]}""") }
        assertEquals("""{"drops":[]}""", runBlocking { DropHttp.get("$home/drops.json") })
        answer = { "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n" }
        assertThrows(IOException::class.java) { runBlocking { DropHttp.get("$home/drops.json") } }
    }

    @Test
    fun `what each answer means`() {
        assertEquals(ClaimAnswer.Soon, DropCodes.answer("""{"status":"soon"}"""))
        assertEquals(ClaimAnswer.Gone, DropCodes.answer("""{"status":"gone"}"""))
        assertEquals(ClaimAnswer.Over, DropCodes.answer("""{"status":"over"}"""))
        assertEquals(ClaimAnswer.Failed("busy"), DropCodes.answer("""{"status":"busy"}"""))
        assertEquals(ClaimAnswer.Failed("unknown: no such drop"), DropCodes.answer("""{"status":"unknown","note":"no such drop"}"""))
        assertTrue(DropCodes.answer("""{"code":null}""") is ClaimAnswer.Failed)
        assertTrue(DropCodes.answer("""{"code":""}""") is ClaimAnswer.Failed)
    }

    @Test
    fun `what each count means`() {
        assertEquals(DropCount(50, 50, soon = true, at = 1), DropCodes.count("""{"total":50,"left":50,"status":"soon"}""", 1))
        assertEquals(DropCount(50, 3, over = true, at = 1), DropCodes.count("""{"total":50,"left":3,"status":"over"}""", 1))
        assertNull("An id the address doesn't know", DropCodes.count("""{"status":"unknown"}""", 1))
        assertNull(DropCodes.count("<html>", 1))
    }
}
