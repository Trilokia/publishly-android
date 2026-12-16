package inc.trilokia.publishly.kit.drops

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** English and Hindi have the same strings with the same gaps to fill in, and neither promises what Play forbids. */
class DropStringsTest {
    private fun strings(folder: String): Map<String, String> =
        Regex("<string name=\"(\\w+)\">(.*?)</string>").findAll(File("src/main/res/$folder/strings.xml").readText()).associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun `the same strings in both languages`() {
        val english = strings("values")
        val hindi = strings("values-hi")
        assertTrue(english.size > 40)
        assertEquals(english.keys, hindi.keys)
        fun gaps(text: String) = Regex("%\\d\\$[sd]").findAll(text).map { it.value }.toSortedSet()
        for ((name, text) in english) assertEquals(name, gaps(text), gaps(hindi.getValue(name)))
    }

    @Test
    fun `no code for a rating, a review or an install`() {
        for ((name, text) in strings("values")) assertTrue(name, Regex("\\b(rat(e|ing)|review|install|star)s?\\b", RegexOption.IGNORE_CASE).find(text) == null)
    }
}
