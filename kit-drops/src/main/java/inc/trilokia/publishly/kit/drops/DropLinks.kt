package inc.trilokia.publishly.kit.drops

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

/**
 * Names and opens the links of a drop. Telegram, Discord, WhatsApp and Reddit links open in their
 * app when the phone has it, everything else (and a phone without the app) in the browser.
 */
object DropLinks {
    private const val TAG = "PublishlyKit.Drops"

    private enum class Place(val label: String, val app: String?, vararg val hosts: String) {
        TELEGRAM("Telegram", null, "t.me", "telegram.me", "telegram.dog"),
        DISCORD("Discord", "com.discord", "discord.gg", "discord.com", "discordapp.com"),
        WHATSAPP("WhatsApp", "com.whatsapp", "wa.me", "whatsapp.com"),
        REDDIT("Reddit", "com.reddit.frontpage", "reddit.com", "redd.it"),
    }

    /** "Telegram", "Discord", "WhatsApp", "Reddit", or the website's own address ("example.com"). */
    @JvmStatic
    fun name(link: String): String = place(link)?.label ?: host(link)

    /** Opens the link, in its own app first. False when nothing on the phone can open it. */
    @JvmStatic
    fun open(context: Context, link: String): Boolean {
        val opened = candidates(link).any { start(context, it) }
        if (!opened) Log.w(TAG, "Nothing can open $link")
        return opened
    }

    /** The one intent for a notification, which can't try the next one when nothing answers. */
    internal fun intent(context: Context, link: String): Intent {
        // The manifest's <queries> lets this app ask who opens tg: links
        val telegram = telegramUri(link)?.let(::view)?.takeIf { it.resolveActivity(context.packageManager) != null }
        return (telegram ?: view(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    internal fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(if (context is android.app.Activity) intent else intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    private fun candidates(link: String): List<Intent> = listOfNotNull(
        telegramUri(link)?.let(::view),
        place(link)?.app?.let { view(link).setPackage(it) },
        view(link),
    )

    private fun view(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri))

    private fun place(link: String): Place? {
        val host = host(link)
        return Place.entries.firstOrNull { p -> p.hosts.any { host == it || host.endsWith(".$it") } }
    }

    internal fun host(link: String): String =
        link.substringAfter("://").takeWhile { it != '/' && it != '?' && it != '#' }
            .substringAfterLast('@').substringBefore(':').lowercase().removePrefix("www.")

    // First parts of a t.me link that are not a channel, a group or a bot
    private val NOT_NAMES = setOf(
        "share", "addstickers", "addemoji", "addtheme", "addlist", "proxy", "socks", "iv", "login", "bg",
        "setlanguage", "invoice", "boost", "giftcode", "contact", "confirmphone",
    )

    /**
     * Telegram's own form of a t.me link, because Android gives a t.me link to the browser unless
     * the user allowed Telegram to open its links: `https://t.me/name/12` is
     * `tg://resolve?domain=name&post=12`. Null for any other link, and for a t.me link with no such
     * form.
     */
    internal fun telegramUri(link: String): String? {
        if (host(link) !in Place.TELEGRAM.hosts) return null
        val path = link.substringAfter("://").substringAfter('/', "").substringBefore('#')
        val parts = path.substringBefore('?').split('/').filter { it.isNotEmpty() }
        val query = path.substringAfter('?', "").split('&')
        val digits = Regex("\\d+")
        fun invite(hash: String) = if (hash.matches(Regex("[\\w-]+"))) "tg://join?invite=$hash" else null
        val first = parts.firstOrNull() ?: return null
        if (first.startsWith("+")) return invite(first.drop(1))
        if (first == "joinchat") return parts.getOrNull(1)?.let(::invite)
        if (first == "c") {
            // A post of a private channel, for its members
            return if (parts.size == 3 && parts[1].matches(digits) && parts[2].matches(digits)) "tg://privatepost?channel=${parts[1]}&post=${parts[2]}" else null
        }
        val rest = if (first == "s") parts.drop(1) else parts
        val name = rest.firstOrNull() ?: return null
        if (name in NOT_NAMES || !name.matches(Regex("[A-Za-z]\\w{3,}")) || rest.size > 2) return null
        val post = rest.getOrNull(1)?.let { if (it.matches(digits)) "&post=$it" else return null } ?: ""
        // A bot link carries what the bot should do: t.me/MyBot?start=winter
        val start = query.firstOrNull { it.matches(Regex("start=[\\w-]+")) }?.let { "&$it" } ?: ""
        return "tg://resolve?domain=$name$post$start"
    }
}
