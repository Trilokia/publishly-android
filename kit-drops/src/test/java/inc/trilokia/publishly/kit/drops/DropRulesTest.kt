package inc.trilokia.publishly.kit.drops

import inc.trilokia.publishly.kit.drops.DropRules.DAY
import inc.trilokia.publishly.kit.drops.DropRules.HOUR
import inc.trilokia.publishly.kit.drops.DropRules.MINUTE
import inc.trilokia.publishly.kit.drops.DropRules.SECOND
import inc.trilokia.publishly.kit.drops.DropState.COMING
import inc.trilokia.publishly.kit.drops.DropState.DUE
import inc.trilokia.publishly.kit.drops.DropState.GONE
import inc.trilokia.publishly.kit.drops.DropState.LIVE
import inc.trilokia.publishly.kit.drops.DropState.OVER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which drop shows, as what, and when the kit wakes up or asks again. */
class DropRulesTest {
    /** 2026-12-20T14:00:00Z */
    private val at = 1797775200000L
    private val group = "https://t.me/trilokiainc_apps"
    private val sheet = "https://script.google.com/macros/s/x/exec"

    private fun drop(id: String = "a", start: Long = at, startBy: Long? = null, end: Long? = null, join: String? = null, claim: String? = null, codes: String? = null, total: Int? = null, left: Int? = null) =
        Drop(id, "Drop $id", start, startBy, end, join, claim, codes, total, left)

    private fun choose(vararg drops: Drop, now: Long = at, held: List<HeldCode> = emptyList(), hidden: Set<String> = emptySet(), counts: Map<String, DropCount> = emptyMap()) =
        DropRules.choose(drops.toList(), now, held, { it in hidden }, counts::get)?.id

    private fun now(drop: Drop, now: Long, count: DropCount? = null, code: String? = null) =
        DropNow(drop, DropRules.state(drop, now, count), now, code = code)

    // ---- the state

    @Test
    fun `coming, live and over by the clock`() {
        val d = drop(claim = group, end = at + DAY, left = 12)
        assertEquals(COMING, DropRules.state(d, at - 1, null))
        assertEquals(LIVE, DropRules.state(d, at, null))
        assertEquals(LIVE, DropRules.state(d, at + DAY - 1, null))
        assertEquals(OVER, DropRules.state(d, at + DAY, null))
    }

    @Test
    fun `never live without something to claim`() {
        val d = drop(join = group)
        assertEquals(DUE, DropRules.state(d, at, null))
        assertFalse(now(d, at).anyMinute)
        assertEquals(DUE, DropRules.state(d, at + HOUR, null))
        assertEquals("Never posted: gone after an hour", OVER, DropRules.state(d, at + HOUR + 1, null))
    }

    @Test
    fun `a random time is any minute until it is posted`() {
        val d = drop(startBy = at + 6 * HOUR)
        assertTrue(now(d, at + 5 * HOUR).anyMinute)
        assertEquals(DUE, DropRules.state(d, at + 7 * HOUR, null))
        assertFalse("Its time is over: starting", now(d, at + 6 * HOUR).anyMinute)
        assertEquals(OVER, DropRules.state(d, at + 7 * HOUR + 1, null))
        assertEquals("Posted: the claim link is there", LIVE, DropRules.state(d.copy(claim = group), at + HOUR, null))
    }

    @Test
    fun `all claimed shows until the end, or for 12 hours without one`() {
        assertEquals(GONE, DropRules.state(drop(claim = group, left = 0, end = at + 2 * DAY), at + DAY, null))
        assertEquals(OVER, DropRules.state(drop(claim = group, left = 0, end = at + 2 * DAY), at + 2 * DAY, null))
        assertEquals(GONE, DropRules.state(drop(claim = group, left = 0), at + 12 * HOUR - 1, null))
        assertEquals(OVER, DropRules.state(drop(claim = group, left = 0), at + 12 * HOUR, null))
    }

    @Test
    fun `the codes address knows better than the file`() {
        val d = drop(codes = sheet, end = at + DAY, total = 50, left = 50)
        assertEquals("Live before it was asked", LIVE, DropRules.state(d, at, null))
        assertEquals(LIVE, DropRules.state(d, at, DropCount(50, 1)))
        assertEquals(GONE, DropRules.state(d, at, DropCount(50, 0)))
        assertEquals(DUE, DropRules.state(d, at, DropCount(50, 50, soon = true)))
        assertEquals("It said it will come, so wait longer than an hour", DUE, DropRules.state(d, at + 3 * HOUR, DropCount(50, 50, soon = true)))
        assertEquals(OVER, DropRules.state(d, at, DropCount(50, 3, over = true)))
        // A random time with codes: only the address knows when
        val random = d.copy(startBy = at + HOUR)
        assertTrue(now(random, at + MINUTE).anyMinute)
        assertTrue(now(random, at + MINUTE, DropCount(50, 50, soon = true)).anyMinute)
        assertEquals(LIVE, DropRules.state(random, at + MINUTE, DropCount(50, 50)))
        assertEquals(LIVE, DropRules.state(random, at + HOUR, null))
    }

    // ---- which one

    @Test
    fun `live first, then the soonest coming within a week, then claimed`() {
        val live = drop("live", claim = group)
        val claimed = drop("claimed", claim = group, left = 0)
        val soon = drop("soon", start = at + 2 * DAY)
        val later = drop("later", start = at + 3 * DAY)
        assertEquals("live", choose(claimed, later, soon, live))
        assertEquals("soon", choose(claimed, later, soon))
        assertEquals("claimed", choose(claimed, drop("far", start = at + 8 * DAY)))
        assertNull(choose(drop("far", start = at + 8 * DAY)))
        assertNull(choose())
    }

    @Test
    fun `the server's file through a day`() {
        val drops = DropFeed.parse(javaClass.getResource("/drops/server_oneindex.json")!!.readText()).drops.toTypedArray()
        val noon = at - 2 * HOUR
        assertEquals("Live, over coming and claimed", "7", choose(*drops, now = noon))
        assertEquals("Hidden: the random one, it started first", "8", choose(*drops, now = noon, hidden = setOf("7")))
        assertEquals("9", choose(*drops, now = noon, hidden = setOf("7", "8")))
        assertEquals("6", choose(*drops, now = noon, hidden = setOf("7", "8", "9")))
        assertNull("Nothing is left the next evening", choose(*drops, now = at + DAY))
    }

    @Test
    fun `the newest of two live drops`() {
        assertEquals("new", choose(drop("old", start = at - DAY, claim = group), drop("new", claim = group)))
    }

    @Test
    fun `a code stays until its drop is hidden, also when the drop left the file`() {
        val mine = HeldCode(drop("mine", start = at - 3 * DAY), "ABC", at - 3 * DAY)
        val live = drop("live", claim = group)
        assertEquals("Not redeemed yet: before anything else", "mine", choose(live, held = listOf(mine)))
        assertEquals("Taken to Google Play: a new drop goes first", "live", choose(live, held = listOf(mine.copy(opened = true))))
        assertEquals("live", choose(drop("live", start = at + DAY), held = listOf(mine.copy(opened = true))))
        assertEquals("mine", choose(held = listOf(mine.copy(opened = true))))
        assertNull(choose(held = listOf(mine), hidden = setOf("mine")))
    }

    @Test
    fun `a drop whose code this phone has isn't offered again`() {
        val live = drop("live", codes = sheet)
        val held = HeldCode(live, "ABC", at, opened = true)
        assertEquals("Another live one goes first", "other", choose(live, drop("other", start = at - HOUR, codes = sheet), held = listOf(held)))
        assertEquals(DropAction.REDEEM, now(live, at, code = "ABC").action)
    }

    // ---- the buttons and the links

    @Test
    fun `the button says what can be done`() {
        assertEquals(DropAction.JOIN, now(drop(join = group, claim = group), at - 1).action)
        assertNull("Nowhere to join", now(drop(claim = group), at - 1).action)
        assertEquals(DropAction.CLAIM, now(drop(join = group, claim = group), at).action)
        assertEquals(DropAction.GET_CODE, now(drop(codes = sheet), at).action)
        assertEquals("Starting: still time to join", DropAction.JOIN, now(drop(join = group), at).action)
        assertNull(now(drop(join = group, claim = group, left = 0), at).action)
    }

    @Test
    fun `the community link follows the drop`() {
        val own = "https://t.me/oneindex_app"
        val d = drop(join = group, claim = "$group/20")
        assertEquals(own, DropRules.communityLink(own, null))
        assertEquals("Join before the start", group, DropRules.communityLink(own, now(d, at - 1)))
        assertEquals("The post while it is live", "$group/20", DropRules.communityLink(own, now(d, at)))
        assertEquals(group, DropRules.communityLink(own, now(d.copy(left = 0), at)))
        assertEquals("A drop without links", own, DropRules.communityLink(own, now(drop(codes = sheet), at)))
        assertNull(DropRules.communityLink(null, null))
    }

    // ---- the clock

    @Test
    fun `asks for the file more often while it matters`() {
        assertEquals(5 * MINUTE, DropRules.refreshEvery(null))
        assertEquals(5 * MINUTE, DropRules.refreshEvery(now(drop(), at - HOUR)))
        assertEquals(MINUTE, DropRules.refreshEvery(now(drop(), at)))
        assertEquals(2 * MINUTE, DropRules.refreshEvery(now(drop(claim = group), at)))
        assertEquals("Has its code", 5 * MINUTE, DropRules.refreshEvery(now(drop(codes = sheet), at, code = "ABC")))
    }

    @Test
    fun `asks for the codes left only after the start, and spread out`() {
        val d = drop(codes = sheet)
        assertFalse(DropRules.countDue(now(d, at - 1), null, at - 1, 0))
        assertFalse("Not all phones in the first second", DropRules.countDue(now(d, at), null, at, 9 * SECOND))
        assertTrue(DropRules.countDue(now(d, at + 9 * SECOND), null, at + 9 * SECOND, 9 * SECOND))
        assertFalse(DropRules.countDue(now(d, at + HOUR), DropCount(50, 9, at = at + HOUR - MINUTE), at + HOUR, 0))
        assertTrue(DropRules.countDue(now(d, at + HOUR), DropCount(50, 9, at = at + HOUR - 2 * MINUTE), at + HOUR, 0))
        assertTrue("The clock was set back", DropRules.countDue(now(d, at + HOUR), DropCount(50, 9, at = at + DAY), at + HOUR, 0))
        assertFalse("A claim link has no count to ask for", DropRules.countDue(now(drop(claim = group), at), null, at + HOUR, 0))
        assertFalse(DropRules.countDue(now(d, at + HOUR, code = "ABC"), null, at + HOUR, 0))
    }

    @Test
    fun `the sheet does not come up only to say that all codes are gone`() {
        val d = drop(codes = sheet)
        assertFalse(DropRules.sheetDue(now(d, at - 1), counted = false))
        assertTrue("At the start itself there are codes", DropRules.sheetDue(now(d, at + SECOND), counted = false))
        assertFalse("Later it waits for the count", DropRules.sheetDue(now(d, at + HOUR), counted = false))
        assertTrue(DropRules.sheetDue(now(d, at + HOUR, DropCount(50, 9, at = at)), counted = true))
        assertFalse(DropRules.sheetDue(now(d, at + HOUR, DropCount(50, 0, at = at)), counted = true))
        assertFalse("Has a code", DropRules.sheetDue(now(d, at + HOUR, code = "ABC"), counted = true))
        assertTrue("A claim link has no count to wait for", DropRules.sheetDue(now(drop(claim = group), at + HOUR), counted = false))
    }

    @Test
    fun `the reminder is never later than the start`() {
        // Android may hold an alarm back by three quarters of the time it was set ahead
        for (left in listOf(6 * DAY, HOUR, 10 * MINUTE, 2 * MINUTE)) {
            val set = at - left
            val wake = DropRules.wakeAt(set, at)
            assertTrue(wake > set)
            assertTrue(wake + (wake - set) * 3 / 4 <= at)
        }
        assertEquals("The last minute: the start itself", at, DropRules.wakeAt(at - MINUTE, at))
    }

    @Test
    fun `the countdown moves with the clock's seconds, and rests when nothing counts`() {
        val coming = drop()
        assertEquals(300, DropRules.nextBeat(now(coming, at - HOUR - 300), at - HOUR - 300))
        assertEquals("Days and hours need no seconds", 15 * SECOND, DropRules.nextBeat(now(coming, at - 2 * DAY), at - 2 * DAY))
        assertEquals(15 * SECOND, DropRules.nextBeat(null, at))
        assertEquals(SECOND, DropRules.nextBeat(now(drop(claim = group, end = at + HOUR), at), at))
        assertEquals(15 * SECOND, DropRules.nextBeat(now(drop(claim = group), at), at))
    }

    @Test
    fun `the countdown never says zero before the start`() {
        assertEquals(1, DropText.secondsLeft(1))
        assertEquals(1, DropText.secondsLeft(1000))
        assertEquals(2, DropText.secondsLeft(1001))
        assertEquals(0, DropText.secondsLeft(-5))
        assertEquals("02:14:05", DropText.clockText(2 * 3600 + 14 * 60 + 5))
    }
}
