package inc.trilokia.publishly.kit.feedback

/**
 * Where feedback goes. [Email] needs no server and suits most apps; [Webhook] is for an inbox of
 * your own (and for TVs, which rarely have a mail app); [GitHub] is for open source apps.
 */
sealed class FeedbackSend {
    /**
     * The user's mail app, with the report attached as a text file (and the screenshot, if any).
     * The user sends it themselves, from their own address, so you can reply.
     *
     * @param address your feedback address.
     * @param plusTag send to `you+appkey@…` instead of `you@…`. Gmail, Outlook and most mail
     *   services deliver it to the same inbox, and one filter per app (`to:you+cardperks@gmail.com`)
     *   puts each app's mail under its own label.
     */
    data class Email(val address: String, val plusTag: Boolean = false) : FeedbackSend() {
        /** The address for [appKey]: [address], or its plus form with [plusTag]. */
        fun addressFor(appKey: String): String = if (plusTag) plusAddress(address, appKey) else address
    }

    /**
     * A JSON POST to your own server. The body has `app`, `package`, `version`, `versionCode`,
     * `ticket`, `kind`, `message`, `rating`, `contact` (the user's email, if they gave one),
     * `report` (the full text report, when the user left technical details on) and `screenshot`
     * (`{"type": "image/jpeg", "base64": "…"}`). Any 2xx answer counts as sent.
     *
     * @param headers sent with every request, such as a key your server checks. Anything inside an
     *   APK can be read by whoever unpacks it, so treat it as a rate-limit key, not a secret.
     */
    data class Webhook(val url: String, val headers: Map<String, String> = emptyMap()) : FeedbackSend()

    /**
     * Opens a new issue on a public GitHub repo in the browser, filled in. Issues are public, so the
     * logs and steps are left out: only the message, the app and device details and the last crash's
     * first lines go in.
     */
    data class GitHub(val owner: String, val repo: String, val labels: List<String> = emptyList()) : FeedbackSend()

    companion object {
        /** `you@gmail.com` + `cardperks` → `you+cardperks@gmail.com`. An existing `+tag` is replaced. */
        fun plusAddress(address: String, tag: String): String {
            val at = address.lastIndexOf('@')
            if (at <= 0 || tag.isBlank()) return address
            val local = address.substring(0, at).substringBefore('+')
            return "$local+$tag${address.substring(at)}"
        }
    }
}
