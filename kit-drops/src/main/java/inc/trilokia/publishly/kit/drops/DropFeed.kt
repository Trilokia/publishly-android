package inc.trilokia.publishly.kit.drops

import org.json.JSONException
import org.json.JSONObject
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * One drop of the file: a number of promo codes given away from a moment on. Times are epoch
 * milliseconds. Only [id], [title] and [start] are always there.
 */
data class Drop(
    /** Any name, used once: it remembers "hide", the reminder and the code. A new drop needs a new one. */
    val id: String,
    /** The name on the card. */
    val title: String,
    val start: Long,
    /** The drop comes at a random time between [start] and this one ("Any minute now"). */
    val startBy: Long? = null,
    val end: Long? = null,
    /** Where people should join before the start: the Join button, and the first step. */
    val join: String? = null,
    /** Where a code is claimed: any https link. */
    val claim: String? = null,
    /** The address that hands out one code per phone, so it is claimed inside the app ([DropCodes]). */
    val codes: String? = null,
    val total: Int? = null,
    /** Codes left; 0 when all are claimed. */
    val left: Int? = null,
)

/**
 * The whole file:
 *
 * ```json
 * { "community": "https://discord.gg/x",
 *   "drops": [ { "id": "winter", "title": "Winter codes",
 *                "start": "2026-12-20T14:00:00Z", "end": "2026-12-21T14:00:00Z",
 *                "join": "https://discord.gg/x", "claim": "https://discord.gg/x", "total": 50, "left": 12 } ] }
 * ```
 *
 * It is public, so it never holds a code.
 */
data class DropFeed(
    /** Your normal group or channel, see [Drops.communityLink]. */
    val community: String?,
    val drops: List<Drop>,
    /** What was left out and why, for the developer's log. */
    val problems: List<String> = emptyList(),
) {
    companion object {
        /**
         * Reads the file. Throws [JSONException] when it isn't one (not JSON, or neither a `drops`
         * list nor a `community`), and the last good file is kept. A drop that can't be read is left
         * out with a line in [problems]; the others still show.
         */
        @JvmStatic
        @Throws(JSONException::class)
        fun parse(json: String): DropFeed {
            val root = JSONObject(json)
            val problems = mutableListOf<String>()
            val community = root.link("community", "the file", problems)
            val list = root.optJSONArray("drops")
            if (list == null && community == null) throw JSONException("no \"drops\" list")
            val drops = LinkedHashMap<String, Drop>()
            for (i in 0 until (list?.length() ?: 0)) {
                val o = list!!.optJSONObject(i)
                val id = o?.text("id")
                val name = if (id != null) "drop \"$id\"" else "drop number ${i + 1}"
                when {
                    o == null || id == null -> problems += "$name left out: it has no \"id\""
                    drops.containsKey(id) -> problems += "$name left out: another drop has the same id"
                    else -> read(o, id, name, problems)?.let { drops[id] = it }
                }
            }
            return DropFeed(community, drops.values.toList(), problems)
        }

        private fun read(o: JSONObject, id: String, name: String, problems: MutableList<String>): Drop? {
            fun leaveOut(why: String): Drop? {
                problems += "$name left out: $why"
                return null
            }
            val title = o.text("title") ?: return leaveOut("it has no \"title\"")
            val times = listOf("start", "startBy", "end").associateWith { key ->
                o.text(key)?.let { text ->
                    time(text) ?: return leaveOut("\"$key\" is \"$text\", not a time like 2026-12-20T14:00:00Z")
                }
            }
            val start = times["start"] ?: return leaveOut("it has no \"start\"")
            return Drop(
                id = id,
                title = title,
                start = start,
                startBy = times["startBy"]?.takeIf { it > start },
                end = times["end"],
                join = o.link("join", name, problems),
                claim = o.link("claim", name, problems),
                codes = o.link("codes", name, problems),
                total = o.count("total"),
                left = o.count("left"),
            )
        }

        private fun JSONObject.text(key: String): String? = if (isNull(key)) null else optString(key).trim().ifEmpty { null }

        private fun JSONObject.count(key: String): Int? = if (isNull(key)) null else optInt(key, -1).takeIf { it >= 0 }

        /** Only https: the link is opened, or a code comes through it. */
        private fun JSONObject.link(key: String, name: String, problems: MutableList<String>): String? {
            val link = text(key) ?: return null
            if (link.startsWith("https://", ignoreCase = true) && link.length > 8) return link
            problems += "\"$key\" of $name isn't an https link: $link"
            return null
        }

        // With a zone ("Z", "+05:30"), or without one, which counts as UTC like the rest of the file
        private val FORMATS = listOf(
            "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mmXXX",
            "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd'T'HH:mm",
        )

        /** "2026-12-20T14:00:00Z" as epoch milliseconds, or null when it isn't such a time. */
        internal fun time(text: String): Long? = FORMATS.firstNotNullOfOrNull { pattern ->
            val format = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val at = ParsePosition(0)
            format.parse(text, at)?.time?.takeIf { at.index == text.length }
        }
    }
}
