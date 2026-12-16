package inc.trilokia.publishly.kit.drops

/** Where a drop stands at a moment, worked out on the phone from its times and links. */
enum class DropState {
    /** Before its start. */
    COMING,

    /** Its time has come, but there is nothing to claim yet: "Any minute now" or "Starting…". */
    DUE,

    /** Codes can be claimed. */
    LIVE,

    /** Every code is claimed. */
    GONE,

    /** Nothing to show (it ended, or its time passed and it never came). A code from it is still kept. */
    OVER,
}

/** What the `codes` address last said about a drop. It knows better than the file. */
internal data class DropCount(
    val total: Int?,
    val left: Int?,
    /** "soon": it hands out nothing yet, whatever the file's `start` says. */
    val soon: Boolean = false,
    val over: Boolean = false,
    /** When it said so. */
    val at: Long = 0,
)

/** A code this phone was given, kept until its drop is hidden. The drop may be long gone from the file. */
internal data class HeldCode(
    val drop: Drop,
    val code: String,
    val takenAt: Long,
    /** "Redeem on Google Play" was tapped with it, so it no longer goes before a new drop. */
    val opened: Boolean = false,
)

/** The decisions, with no Android in them. Times are epoch milliseconds. */
internal object DropRules {
    const val SECOND = 1000L
    const val MINUTE = 60 * SECOND
    const val HOUR = 60 * MINUTE
    const val DAY = 24 * HOUR

    /** A coming drop shows from this long before its start. */
    const val SHOW_COMING_WITHIN = 7 * DAY

    /** A drop that never came goes this long after its time. */
    const val GIVE_UP_AFTER = HOUR

    /** "All claimed" without an `end` in the file goes this long after the start. */
    const val SHOW_GONE_FOR = 12 * HOUR

    fun state(drop: Drop, now: Long, count: DropCount?): DropState {
        if (drop.end != null && now >= drop.end || count?.over == true) return DropState.OVER
        val left = count?.left ?: drop.left
        if (left == 0 && count?.soon != true) {
            return if (drop.end != null || now - drop.start < SHOW_GONE_FOR) DropState.GONE else DropState.OVER
        }
        if (now < drop.start) return DropState.COMING
        val open = when {
            // A random time in the file: only the codes address knows whether it has come
            drop.codes != null -> count?.soon != true && (count != null || drop.startBy == null || now >= drop.startBy)
            else -> drop.claim != null
        }
        if (open) return DropState.LIVE
        // The codes address says it will come: wait for it until the end
        val promised = count?.soon == true && drop.end != null
        return if (promised || now - (drop.startBy ?: drop.start) <= GIVE_UP_AFTER) DropState.DUE else DropState.OVER
    }

    /**
     * The one drop to show: a code still to be redeemed; else a live drop, the newest; else the
     * soonest coming within a week; else a code that was taken to Google Play already; else the
     * newest one whose codes are all claimed.
     */
    fun choose(drops: List<Drop>, now: Long, held: List<HeldCode>, hidden: (String) -> Boolean, count: (String) -> DropCount?): Drop? {
        val codes = held.filter { !hidden(it.drop.id) }.sortedByDescending { it.takenAt }
        fun HeldCode.current() = drops.firstOrNull { it.id == drop.id } ?: drop
        codes.firstOrNull { !it.opened }?.let { return it.current() }

        val open = drops.filter { d -> !hidden(d.id) && codes.none { it.drop.id == d.id } }.groupBy { state(it, now, count(it.id)) }
        val coming = open[DropState.COMING].orEmpty() + open[DropState.DUE].orEmpty()
        return open[DropState.LIVE]?.maxByOrNull { it.start }
            ?: coming.filter { it.start - now <= SHOW_COMING_WITHIN }.minByOrNull { it.start }
            ?: codes.firstOrNull()?.current()
            ?: open[DropState.GONE]?.maxByOrNull { it.start }
    }

    /** How old the file may be while the app is on screen: less while codes go or the start is due. */
    fun refreshEvery(shown: DropNow?): Long = when {
        shown == null || shown.code != null -> 5 * MINUTE
        shown.state == DropState.DUE -> MINUTE
        shown.state == DropState.LIVE -> 2 * MINUTE
        else -> 5 * MINUTE
    }

    /**
     * Whether to ask the `codes` address how many are left: only once the drop has started, and not
     * by every phone in the first second of it ([spread] is this phone's share of the first
     * moments), when people are trying to get their codes.
     */
    fun countDue(shown: DropNow, count: DropCount?, now: Long, spread: Long): Boolean {
        if (shown.drop.codes == null || shown.code != null) return false
        if (shown.state != DropState.DUE && shown.state != DropState.LIVE) return false
        if (count == null) return now >= shown.drop.start + spread
        val age = now - count.at
        return age < 0 || age >= refreshEvery(shown)
    }

    /**
     * Whether the sheet may come up by itself for a live drop. Past its first minute it waits until
     * the `codes` address has said how many are left ([counted]), so it never comes up only to say
     * that they are all claimed.
     */
    fun sheetDue(shown: DropNow, counted: Boolean): Boolean {
        if (shown.state != DropState.LIVE || shown.code != null) return false
        return shown.drop.codes == null || counted || shown.left != null || shown.now - shown.drop.start < MINUTE
    }

    /** See [Drops.communityLink]. */
    fun communityLink(community: String?, shown: DropNow?): String? = when {
        shown == null -> community
        shown.state == DropState.LIVE -> shown.drop.claim ?: shown.drop.join ?: community
        else -> shown.drop.join ?: community
    }

    /** How long until what is on screen changes: every second, in step with the clock, while something counts down. */
    fun nextBeat(shown: DropNow?, now: Long): Long {
        val slow = 15 * SECOND
        val ahead = when {
            shown == null || shown.code != null -> return slow
            shown.state == DropState.COMING -> shown.drop.start - now
            shown.state == DropState.LIVE && shown.drop.end != null -> shown.drop.end - now
            else -> return slow
        }
        // "1d 5h" has no seconds to count
        return if (ahead > DAY + slow) slow else SECOND - now % SECOND
    }

    /**
     * When to wake up for a start. The exact alarm is a permission Play keeps for clocks and
     * calendars, and Android may hold any other alarm back by three quarters of the time it was
     * set ahead. So this one is set such that its latest moment is the start; one that goes off
     * early is set again for what is left.
     */
    fun wakeAt(now: Long, start: Long): Long {
        val left = start - now
        return if (left <= MINUTE) start else now + left * 4 / 7
    }
}
