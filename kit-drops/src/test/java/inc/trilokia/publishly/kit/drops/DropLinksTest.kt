package inc.trilokia.publishly.kit.drops

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DropLinksTest {
    @Test
    fun `names the places people know, and the website otherwise`() {
        assertEquals("Telegram", DropLinks.name("https://t.me/trilokiainc_apps/20"))
        assertEquals("Discord", DropLinks.name("https://discord.gg/x"))
        assertEquals("Discord", DropLinks.name("https://www.discord.com/invite/x"))
        assertEquals("WhatsApp", DropLinks.name("https://chat.whatsapp.com/AbC"))
        assertEquals("WhatsApp", DropLinks.name("https://wa.me/123"))
        assertEquals("Reddit", DropLinks.name("https://old.reddit.com/r/androidapps"))
        assertEquals("example.com", DropLinks.name("https://www.example.com:8443/giveaway?x=1"))
        assertEquals("docs.google.com", DropLinks.name("https://docs.google.com/forms/d/x"))
        // Only the real address, not one that looks like it
        assertEquals("not-t.me.example.com", DropLinks.name("https://not-t.me.example.com/x"))
        assertEquals("mydiscord.gg", DropLinks.name("https://mydiscord.gg/x"))
        assertEquals("example.com", DropLinks.name("https://t.me@example.com/x"))
    }

    @Test
    fun `telegram links in telegram's own form`() {
        assertEquals("tg://resolve?domain=trilokiainc_apps", DropLinks.telegramUri("https://t.me/trilokiainc_apps"))
        assertEquals("tg://resolve?domain=trilokiainc_apps&post=20", DropLinks.telegramUri("https://t.me/trilokiainc_apps/20?single"))
        assertEquals("tg://resolve?domain=trilokiainc_apps", DropLinks.telegramUri("https://t.me/s/trilokiainc_apps"))
        assertEquals("tg://resolve?domain=MyDropBot&start=winter-1", DropLinks.telegramUri("https://t.me/MyDropBot?start=winter-1"))
        assertEquals("tg://join?invite=AbC_d-1", DropLinks.telegramUri("https://t.me/+AbC_d-1"))
        assertEquals("tg://join?invite=AbC", DropLinks.telegramUri("https://t.me/joinchat/AbC"))
        assertEquals("tg://privatepost?channel=123&post=4", DropLinks.telegramUri("https://t.me/c/123/4"))
    }

    @Test
    fun `anything else goes to the browser`() {
        for (link in listOf(
            "https://t.me/", "https://t.me/share/url?url=x", "https://t.me/addstickers/Cats", "https://t.me/name/12/34",
            "https://t.me/name/about", "https://t.me/a&b=c", "https://discord.gg/x", "https://example.com/t.me/name",
        )) assertNull(link, DropLinks.telegramUri(link))
    }
}
