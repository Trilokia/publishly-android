package inc.trilokia.publishly.kit.drops

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** What the `codes` address answered when this phone asked for a code. */
internal sealed interface ClaimAnswer {
    data class Code(val code: String) : ClaimAnswer

    /** Not started yet there. */
    data object Soon : ClaimAnswer

    data object Gone : ClaimAnswer
    data object Over : ClaimAnswer

    /** Busy, no network, or no answer the kit understands. Nothing is lost: the same phone gets the same code. */
    data class Failed(val why: String) : ClaimAnswer
}

/**
 * The talk with a `codes` address: the ready Google Sheet (`drops-sheet/` in the repo) or any
 * server that answers the same way.
 *
 * - `GET ?drop=winter` gives `{"total":50,"left":12}`, with `"status":"soon"` or `"over"` outside its times.
 * - `POST drop=winter&phone=<id>` gives `{"code":"…"}` or `{"status":"soon" | "gone" | "over"}`; any
 *   other status means "try again". The same phone gets the same code again.
 */
internal object DropCodes {
    suspend fun count(address: String, dropId: String, now: Long): DropCount? = count(DropHttp.get(withDrop(address, dropId)), now)

    suspend fun claim(address: String, dropId: String, phone: String): ClaimAnswer = try {
        answer(DropHttp.post(address, "drop=${encode(dropId)}&phone=${encode(phone)}"))
    } catch (e: IOException) {
        ClaimAnswer.Failed(e.toString())
    }

    /** Null when the answer says nothing about this drop (an unknown id, an error page). */
    fun count(body: String, now: Long): DropCount? {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val status = o.optString("status")
        val count = DropCount(
            total = o.optInt("total", -1).takeIf { it >= 0 },
            left = o.optInt("left", -1).takeIf { it >= 0 },
            soon = status == "soon",
            over = status == "over",
            at = now,
        )
        return count.takeIf { it.left != null || it.soon || it.over }
    }

    fun answer(body: String): ClaimAnswer {
        // Google answers a crashed script with a web page, and with the status of a good one
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return ClaimAnswer.Failed("not JSON: ${body.trim().take(80)}")
        val code = if (o.isNull("code")) "" else o.optString("code").trim()
        if (code.isNotEmpty() && code.length <= 100) return ClaimAnswer.Code(code)
        return when (val status = o.optString("status")) {
            "soon" -> ClaimAnswer.Soon
            "gone" -> ClaimAnswer.Gone
            "over" -> ClaimAnswer.Over
            else -> ClaimAnswer.Failed(listOf(status, o.optString("note")).filter { it.isNotEmpty() }.joinToString(": ").ifEmpty { "no code and no status" })
        }
    }

    private fun withDrop(address: String, dropId: String) = address + (if ('?' in address) "&" else "?") + "drop=" + encode(dropId)

    private fun encode(text: String): String = URLEncoder.encode(text, "UTF-8")
}

internal object DropHttp {
    private const val MAX_BYTES = 512 * 1024
    private const val MAX_HOPS = 5

    suspend fun get(url: String): String = withContext(Dispatchers.IO) { exchange(url, null, 10_000) }

    /** Waits longer: Google holds a request back while many phones ask at once. */
    suspend fun post(url: String, form: String): String = withContext(Dispatchers.IO) { exchange(url, form, 30_000) }

    /**
     * Follows redirects itself. Apps Script answers a POST with a redirect to the page that holds
     * the answer, which must be fetched with GET; and no hop may leave https once on it.
     */
    private fun exchange(url: String, form: String?, readTimeout: Int): String {
        var at = URL(url)
        var body = form
        repeat(MAX_HOPS) {
            val conn = at.openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = readTimeout
                conn.instanceFollowRedirects = false
                conn.useCaches = false
                conn.setRequestProperty("Accept", "application/json")
                // The default names the phone's model
                conn.setRequestProperty("User-Agent", "PublishlyKit")
                body?.let { text ->
                    conn.requestMethod = "POST"
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    val bytes = text.toByteArray()
                    conn.setFixedLengthStreamingMode(bytes.size)
                    conn.outputStream.use { it.write(bytes) }
                }
                when (val status = conn.responseCode) {
                    200 -> return conn.inputStream.use { it.readText(MAX_BYTES) }
                    301, 302, 303, 307, 308 -> {
                        val next = URL(at, conn.getHeaderField("Location") ?: throw IOException("HTTP $status with no Location from ${at.host}"))
                        if (at.protocol == "https" && next.protocol != "https") throw IOException("${at.host} redirects away from https")
                        if (status < 307) body = null
                        at = next
                    }
                    else -> throw IOException("HTTP $status from ${at.host}")
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IOException("Too many redirects from ${URL(url).host}")
    }

    private fun InputStream.readText(max: Int): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = read(buffer)
            if (n < 0) return out.toString("UTF-8")
            out.write(buffer, 0, n)
            if (out.size() > max) throw IOException("The answer is larger than $max bytes")
        }
    }
}
