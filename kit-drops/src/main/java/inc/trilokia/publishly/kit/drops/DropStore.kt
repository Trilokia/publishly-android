package inc.trilokia.publishly.kit.drops

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID

/** Everything the drops remember, in one preferences file. Shared by every [Drops] of the app and the reminder. */
internal class DropStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences("kit_drops", Context.MODE_PRIVATE)

    var alerts: Boolean
        get() = prefs.getBoolean(ALERTS, true)
        set(on) = prefs.edit().putBoolean(ALERTS, on).apply()

    /** What `enabled` last said, for a reminder that goes off with no [Drops] built in the process. */
    var enabled: Boolean
        get() = prefs.getBoolean(ENABLED, true)
        set(on) {
            if (on != enabled) prefs.edit().putBoolean(ENABLED, on).apply()
        }

    var askedToNotify: Boolean
        get() = prefs.getBoolean(ASKED, false)
        set(asked) = prefs.edit().putBoolean(ASKED, asked).apply()

    /** A random number made once for this app on this phone, so the same phone gets the same code again. Nothing about the phone is in it. */
    val phone: String
        get() = prefs.getString(PHONE, null) ?: UUID.randomUUID().toString().also { prefs.edit().putString(PHONE, it).apply() }

    // ---- the file

    /** The last good file, if it came [from] the same place. */
    fun feed(from: String): String? = if (prefs.getString(FEED_FROM, null) == from) prefs.getString(FEED, null) else null

    /** When it was read, 0 for never. */
    fun fetchedAt(from: String): Long = if (feed(from) == null) 0 else prefs.getLong(FETCHED, 0)

    /**
     * Keeps a file that could be read, and forgets what is known about drops that are no longer in
     * it, so next year's "winter" isn't hidden because this year's was. Codes stay.
     */
    fun keepFeed(from: String, json: String, now: Long, ids: Set<String>) {
        val edit = prefs.edit().putString(FEED, json).putString(FEED_FROM, from).putLong(FETCHED, now)
        prefs.all.keys.forEach { key ->
            val id = PER_DROP.firstNotNullOfOrNull { if (key.startsWith(it)) key.substring(it.length) else null }
            if (id != null && id !in ids && !id.startsWith(DropSample.ID)) edit.remove(key)
        }
        edit.apply()
    }

    var sample: String?
        get() = prefs.getString(SAMPLE, null)
        set(json) {
            val edit = prefs.edit()
            prefs.all.keys.filter { DropSample.ID in it }.forEach(edit::remove)
            if (json == null) edit.remove(SAMPLE) else edit.putString(SAMPLE, json)
            edit.apply()
        }

    // ---- one drop

    fun hidden(id: String): Boolean = prefs.getBoolean(HIDDEN + id, false)

    fun hide(id: String) = prefs.edit().putBoolean(HIDDEN + id, true).remove(CODE + id).apply()

    fun sheetShown(id: String): Boolean = prefs.getBoolean(SHEET + id, false)

    fun markSheetShown(id: String) {
        if (!sheetShown(id)) prefs.edit().putBoolean(SHEET + id, true).apply()
    }

    fun count(id: String): DropCount? = json(COUNT + id)?.let {
        DropCount(it.number("total"), it.number("left"), it.optBoolean("soon"), it.optBoolean("over"), it.optLong("at"))
    }

    fun keepCount(id: String, count: DropCount) {
        val o = JSONObject().put("total", count.total).put("left", count.left).put("soon", count.soon).put("over", count.over).put("at", count.at)
        prefs.edit().putString(COUNT + id, o.toString()).apply()
    }

    // ---- codes

    fun held(): List<HeldCode> = prefs.all.keys.filter { it.startsWith(CODE) }.mapNotNull { key ->
        json(key)?.let {
            HeldCode(Drop(it.getString("id"), it.getString("title"), it.getLong("start")), it.getString("code"), it.getLong("takenAt"), it.optBoolean("opened"))
        }
    }

    /** Written at once, not in the background: a code is the one thing here that can't be made again. */
    fun keepCode(held: HeldCode) {
        val o = JSONObject().put("id", held.drop.id).put("title", held.drop.title).put("start", held.drop.start)
            .put("code", held.code).put("takenAt", held.takenAt).put("opened", held.opened)
        prefs.edit().putString(CODE + held.drop.id, o.toString()).commit()
    }

    // ---- reminders

    fun reminders(): List<Reminder> = prefs.all.keys.filter { it.startsWith(REMINDER) }.mapNotNull { reminder(it.substring(REMINDER.length)) }

    fun reminder(id: String): Reminder? = json(REMINDER + id)?.let {
        Reminder(id, it.getString("title"), it.getLong("start"), it.number64("startBy"), it.optString("link").ifEmpty { null })
    }

    fun keepReminder(r: Reminder) {
        val o = JSONObject().put("title", r.title).put("start", r.start).put("startBy", r.startBy).put("link", r.link)
        prefs.edit().putString(REMINDER + r.id, o.toString()).apply()
    }

    fun dropReminder(id: String) = prefs.edit().remove(REMINDER + id).apply()

    private fun json(key: String): JSONObject? = try {
        prefs.getString(key, null)?.let(::JSONObject)
    } catch (e: JSONException) {
        null
    }

    private fun JSONObject.number(key: String): Int? = if (isNull(key)) null else optInt(key)
    private fun JSONObject.number64(key: String): Long? = if (isNull(key)) null else optLong(key)

    private companion object {
        const val ALERTS = "alerts"
        const val ENABLED = "enabled"
        const val ASKED = "asked_to_notify"
        const val PHONE = "phone"
        const val FEED = "feed"
        const val FEED_FROM = "feed_from"
        const val FETCHED = "fetched_at"
        const val SAMPLE = "sample"
        const val HIDDEN = "hidden:"
        const val SHEET = "sheet:"
        const val COUNT = "count:"
        const val CODE = "code:"
        const val REMINDER = "reminder:"

        /** What is forgotten with its drop. Reminders follow the file on their own, codes stay until the drop is hidden. */
        val PER_DROP = listOf(HIDDEN, SHEET, COUNT)
    }
}
