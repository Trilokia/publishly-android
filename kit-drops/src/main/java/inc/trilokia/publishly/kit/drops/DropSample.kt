package inc.trilokia.publishly.kit.drops

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * A made-up drop for every state, to look at each one in your own app without a file or a server:
 * `drops.sample = DropSample.LIVE`. Debug builds only; a release build ignores it.
 */
enum class DropSample {
    /** In two days: the day and the time, the bell, Join. */
    IN_DAYS,

    /** In two minutes, so the reminder and the change to live can be watched. */
    SOON,

    /** A random time within the hour: "Any minute now". */
    ANY_MINUTE,

    /** Its time has come and there is no link yet: "Starting…". */
    STARTING,

    /** Live with a link and codes left. */
    LIVE,

    /** Live with an end and no count. */
    ENDING,

    /** Live, claimed inside the app: "Get my code" gives a made-up code. */
    LIVE_IN_APP,

    /** The same, but the address is busy: "Try again". */
    BUSY,

    /** The same, but the last code goes to someone else first. */
    LAST_CODE_GONE,

    /** All claimed. */
    CLAIMED;

    internal fun json(now: Long): String {
        val utc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        fun at(ms: Long) = utc.format(Date(now + ms))
        val group = "https://t.me/telegram"
        val drop = JSONObject().put("id", ID + name.lowercase(Locale.ROOT)).put("title", "Winter codes").put("total", 50)
        when (this) {
            IN_DAYS -> drop.put("start", at(2 * DropRules.DAY + 3 * DropRules.HOUR)).put("join", group)
            SOON -> drop.put("start", at(2 * DropRules.MINUTE)).put("join", group).put("claim", group).put("left", 50)
            ANY_MINUTE -> drop.put("start", at(-DropRules.MINUTE)).put("startBy", at(DropRules.HOUR)).put("join", group)
            STARTING -> drop.put("start", at(0)).put("join", group)
            LIVE -> drop.put("start", at(-DropRules.HOUR)).put("end", at(DropRules.DAY)).put("join", group).put("claim", "$group/12").put("left", 12)
            ENDING -> drop.put("start", at(-DropRules.HOUR)).put("end", at(3 * DropRules.HOUR)).put("claim", "https://example.com/giveaway").put("total", JSONObject.NULL)
            LIVE_IN_APP, BUSY -> drop.put("start", at(-DropRules.HOUR)).put("end", at(DropRules.DAY)).put("codes", "https://example.com/$name").put("left", 12)
            LAST_CODE_GONE -> drop.put("start", at(-DropRules.HOUR)).put("end", at(DropRules.DAY)).put("codes", "https://example.com/$name").put("left", 1)
            CLAIMED -> drop.put("start", at(-DropRules.HOUR)).put("end", at(DropRules.DAY)).put("join", group).put("claim", "$group/12").put("left", 0)
        }
        return JSONObject().put("community", "https://t.me/durov").put("drops", JSONArray().put(drop)).toString()
    }

    internal companion object {
        /** In front of every sample's id, so nothing of a sample mixes with a real drop. */
        const val ID = "kit-sample-"

        fun isSample(drop: Drop) = drop.id.startsWith(ID)

        /** What the `codes` address of a sample would answer. */
        fun answer(drop: Drop): ClaimAnswer = when (drop.id) {
            ID + "busy" -> ClaimAnswer.Failed("the sample is always busy")
            ID + "last_code_gone" -> ClaimAnswer.Gone
            else -> ClaimAnswer.Code("SAMPLE7K2Q9XWINTER50CODE")
        }
    }
}
