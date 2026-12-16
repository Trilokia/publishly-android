package inc.trilokia.publishly.kit.drops

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The file: the README's example, and what Trilokia's own server writes for 1Index (drops.php, its real output). */
class DropFeedTest {
    /** 2026-12-20T14:00:00Z */
    private val at = 1797775200000L
    private val hour = DropRules.HOUR

    private fun file(name: String) = javaClass.getResource("/drops/$name")!!.readText()
    private fun one(fields: String) = DropFeed.parse("""{"drops":[{"id":"a","title":"A","start":"2026-12-20T14:00:00Z"$fields}]}""")

    @Test
    fun `the example of the README`() {
        val feed = DropFeed.parse(file("readme.json"))
        assertEquals("https://discord.gg/x", feed.community)
        assertEquals(
            Drop("winter", "Winter codes", at, null, at + 24 * hour, "https://discord.gg/x", "https://discord.gg/x", null, 50, 12),
            feed.drops.single(),
        )
        assertTrue(feed.problems.isEmpty())
    }

    @Test
    fun `the server's file for one app`() {
        val feed = DropFeed.parse(file("server_oneindex.json"))
        assertEquals("https://t.me/oneindex_app", feed.community)
        assertEquals(listOf("9", "8", "7", "6"), feed.drops.map { it.id })
        assertTrue(feed.problems.isEmpty())
        val (coming, random, live, claimed) = feed.drops
        assertEquals(at, coming.start)
        assertNull(coming.claim)
        assertEquals(at + hour, random.startBy)
        assertEquals("https://t.me/trilokiainc_apps/20", live.claim)
        assertEquals(2, live.left)
        assertEquals(0, claimed.left)
    }

    @Test
    fun `times with a zone, without one, and without seconds`() {
        assertEquals(at, DropFeed.time("2026-12-20T14:00:00Z"))
        assertEquals(at, DropFeed.time("2026-12-20T19:30:00+05:30"))
        assertEquals(at, DropFeed.time("2026-12-20T14:00:00.000Z"))
        assertEquals(at, DropFeed.time("2026-12-20T14:00Z"))
        assertEquals(at, DropFeed.time("2026-12-20T14:00:00"))
        assertNull(DropFeed.time("20 December"))
        assertNull(DropFeed.time("2026-13-20T14:00:00Z"))
        assertNull(DropFeed.time("2026-12-20T14:00:00Z tomorrow"))
    }

    @Test
    fun `a file that isn't one is refused, so the last good one stays`() {
        for (broken in listOf("", "<html>Not found</html>", "{}", """{"drops":"soon"}""", """{"drops":[""", "[]")) {
            assertThrows(broken, JSONException::class.java) { DropFeed.parse(broken) }
        }
        // No drops at the moment, and a file with nothing but the community, are fine
        assertTrue(DropFeed.parse("""{"drops":[]}""").drops.isEmpty())
        assertEquals("https://t.me/x", DropFeed.parse("""{"community":"https://t.me/x"}""").community)
    }

    @Test
    fun `one bad drop doesn't take the others with it, and the log says why`() {
        val feed = DropFeed.parse(
            """{"drops":[null,{"title":"No id"},{"id":"b","start":"2026-12-20T14:00:00Z"},{"id":"c","title":"C"},
               {"id":"d","title":"D","start":"tonight"},{"id":"e","title":"E","start":"2026-12-20T14:00:00Z","end":"later"},
               {"id":"f","title":"F","start":"2026-12-20T14:00:00Z"},{"id":"f","title":"Twice","start":"2026-12-20T14:00:00Z"}]}""",
        )
        assertEquals(listOf("f"), feed.drops.map { it.id })
        assertEquals(7, feed.problems.size)
        assertTrue(feed.problems[4], "tonight" in feed.problems[4])
    }

    @Test
    fun `only https links count`() {
        val feed = one(""","claim":"http://example.com","join":"javascript:alert(1)","codes":"https://script.google.com/macros/s/x/exec"""")
        val drop = feed.drops.single()
        assertNull(drop.claim)
        assertNull(drop.join)
        assertEquals("https://script.google.com/macros/s/x/exec", drop.codes)
        assertEquals(2, feed.problems.size)
    }

    @Test
    fun `odd numbers and ids`() {
        val drop = one(""","total":-5,"left":null""").drops.single()
        assertNull(drop.total)
        assertNull(drop.left)
        assertEquals("12", DropFeed.parse("""{"drops":[{"id":12,"title":"A","start":"2026-12-20T14:00:00Z"}]}""").drops.single().id)
        // A window that ends before it begins is no window
        assertNull(one(""","startBy":"2026-12-20T13:00:00Z"""").drops.single().startBy)
    }

    @Test
    fun `every sample is a good file in the state it names`() {
        val states = mapOf(
            DropSample.IN_DAYS to DropState.COMING, DropSample.SOON to DropState.COMING, DropSample.ANY_MINUTE to DropState.DUE,
            DropSample.STARTING to DropState.DUE, DropSample.CLAIMED to DropState.GONE,
        )
        // The samples are written to the second, so look from a whole one
        for (sample in DropSample.entries) {
            val feed = DropFeed.parse(sample.json(at))
            assertTrue("$sample ${feed.problems}", feed.problems.isEmpty())
            assertEquals(sample.name, states[sample] ?: DropState.LIVE, DropRules.state(feed.drops.single(), at, null))
            assertTrue(DropSample.isSample(feed.drops.single()))
        }
    }
}
