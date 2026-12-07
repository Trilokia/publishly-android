package inc.trilokia.publishly.kit.feedback

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.text.format.DateUtils
import android.util.Base64
import android.util.Log
import androidx.core.content.FileProvider
import inc.trilokia.publishly.kit.KitNetwork
import inc.trilokia.publishly.kit.KitTheme
import inc.trilokia.publishly.kit.R
import inc.trilokia.publishly.kit.update.JsonUpdates
import inc.trilokia.publishly.kit.whatsnew.WhatsNew
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Feedback and bug reports. The flow:
 *
 * ```
 * "Send feedback" row, a low rating, or the crash prompt on the next start
 *   ─► the form: Problem / Idea / Question / Other, a message, an optional screenshot,
 *      "Include technical details" (on), "See what's sent"
 *   ─► Email:   the mail app, to you (or you+appkey), subject "[appkey] Bug · 1.4.2 (42) · #CJ-7F3A",
 *               the report attached as report-CJ-7F3A.txt
 *      Webhook: a JSON POST to your server
 *      GitHub:  a filled-in new-issue page, without the logs
 * ```
 *
 * The report holds the app (version, where it was installed from, how long it has run), the
 * device (model, Android, memory, storage, screen, WebView), [extras] from the app, the last crash
 * or freeze, the steps written with [log], and the app's own logcat. Emails, phone numbers, link
 * queries and tokens are taken out of the technical parts ([Scrub]); the user can read all of it
 * before sending. No permission is needed beyond what the kit already has.
 *
 * Build one in `Application.onCreate`, so crashes are caught from the first screen on and the
 * View screen ([open]) finds it after the process was restarted. The last one built is [current].
 *
 * @param appKey the app's short name in subjects and plus addresses; by default the app name in
 *   lower case without spaces ("Card Juggler" → "cardjuggler").
 * @param ticketPrefix the letters before a ticket number; by default the app name's initials ("CJ").
 * @param extras your own facts for the report, read when one is written: `{ mapOf("Cards" to "3") }`.
 * @param logcatLines how many of the app's latest logcat lines go in.
 * @param stepLines how many steps ([log]) are kept.
 * @param catchCrashes write uncaught exceptions to a file (with the logcat of that moment), then
 *   hand them on to the handler that was there before, Crashlytics included.
 * @param problemWindowMs a crash or freeze older than this is left out of reports and prompts.
 */
class Feedback(
    context: Context,
    val send: FeedbackSend,
    appKey: String? = null,
    ticketPrefix: String? = null,
    private val extras: () -> Map<String, String> = { emptyMap() },
    private val logcatLines: Int = 500,
    stepLines: Int = 200,
    catchCrashes: Boolean = true,
    private val problemWindowMs: Long = TimeUnit.DAYS.toMillis(3),
) {
    private val app = context.applicationContext
    private val dir = File(app.filesDir, DIR)
    private val shareDir = File(app.cacheDir, DIR)
    private val crashFile = File(dir, "last_crash.txt")
    private val prefs = app.getSharedPreferences("kit_feedback", Context.MODE_PRIVATE)

    val appName: String = app.applicationInfo.loadLabel(app.packageManager).toString()
    val appKey: String = appKey ?: FeedbackReport.appKeyOf(appName)
    val ticketPrefix: String = ticketPrefix ?: FeedbackReport.ticketPrefix(appName)
    val versionName: String = WhatsNew.currentVersionName(app)
    val versionCode: Long = JsonUpdates.currentVersionCode(app).toLong()

    /** The steps written with [log]. */
    val steps = FeedbackSteps(File(dir, "steps.log"), stepLines)

    /** The system's exit records don't change while this process lives: read once. */
    @Volatile
    private var exitsCache: List<AppProblem>? = null

    init {
        // Problems from before the app had the kit's feedback aren't this version's to report
        if (!prefs.contains(KEY_SEEN)) prefs.edit().putLong(KEY_SEEN, System.currentTimeMillis()).apply()
        if (catchCrashes) CrashCatcher.install(crashFile, this)
        current = this
    }

    /** One step for the report: "Opened Shop tab". Cheap; call it as often as is useful. Keep personal details out. */
    fun log(message: String) = steps.add(message)

    /** A new ticket, `CJ-7F3A`. One per form. */
    fun newTicket(): String = FeedbackReport.newTicket(ticketPrefix)

    /** True when the form should ask for the user's email: only a webhook has no other way to reply. */
    val asksForContact: Boolean get() = send is FeedbackSend.Webhook

    /** Opens the kit's own feedback screen (plain Views, in the [KitTheme] colours). [stars] shows "My rating: 2 / 5". */
    fun open(context: Context, kind: FeedbackKind = FeedbackKind.BUG, stars: Int = 0) {
        current = this
        val intent = Intent(context, FeedbackActivity::class.java)
            .putExtra(FeedbackActivity.EXTRA_KIND, kind.name)
            .putExtra(FeedbackActivity.EXTRA_STARS, stars)
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    // ---- Crashes and freezes from earlier runs ----

    /** The newest crash or freeze inside [problemWindowMs], reported or not. Reports include it. */
    suspend fun lastProblem(now: Long = System.currentTimeMillis()): AppProblem? = withContext(Dispatchers.IO) {
        Problems.pick(CrashCatcher.read(crashFile), exits(), now - problemWindowMs)
    }

    /** The newest crash or freeze the user hasn't been asked about yet: what the crash prompt shows. */
    suspend fun pendingProblem(now: Long = System.currentTimeMillis()): AppProblem? = withContext(Dispatchers.IO) {
        Problems.pick(CrashCatcher.read(crashFile), exits(), maxOf(prefs.getLong(KEY_SEEN, now), now - problemWindowMs))
    }

    /** The user saw the problems so far (answered the prompt, or sent a report): [pendingProblem] stays quiet until the next one. */
    fun dismissProblem(now: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_SEEN, now).apply()
    }

    /**
     * View apps: if the app crashed or froze since the last ask, a dialog "Sorry, the app closed
     * unexpectedly" with "Send report" (opens [open]) and "Not now". Call it from the first
     * screen's `onCreate`. Compose apps use `CrashReportPrompt(feedback)`.
     */
    fun askAboutLastProblem(activity: Activity) {
        MainScope().launch {
            val problem = pendingProblem() ?: return@launch
            if (activity.isFinishing || activity.isDestroyed) return@launch
            dismissProblem()
            KitTheme.show(
                KitTheme.dialog(activity)
                    .setTitle(problemTitle(activity, problem))
                    .setMessage(R.string.kit_feedback_crash_message)
                    .setPositiveButton(R.string.kit_feedback_crash_report) { _, _ -> open(activity, FeedbackKind.BUG) }
                    .setNegativeButton(R.string.kit_not_now, null),
            )
        }
    }

    private fun exits(): List<AppProblem> = exitsCache ?: Problems.exits(app).also { exitsCache = it }

    // ---- The report ----

    /**
     * The full text report for [draft], exactly as it is attached or posted: the preview ("See
     * what's sent") shows this. Without [FeedbackDraft.includeDetails], only the message section.
     */
    suspend fun report(draft: FeedbackDraft): String = withContext(Dispatchers.IO) {
        val sections = mutableListOf(messageSection(draft))
        if (draft.includeDetails) {
            sections += DeviceReport.app(app, this@Feedback)
            sections += DeviceReport.device(app)
            val own = runCatching { extras() }.onFailure { Log.w(TAG, "extras failed", it) }.getOrDefault(emptyMap())
            if (own.isNotEmpty()) sections += FeedbackReport.Section("From the app", own.toList())
            lastProblem()?.let { p ->
                sections += FeedbackReport.Section(
                    "Last problem",
                    listOf("What" to p.kind.label, "When" to DeviceReport.date(p.time)),
                    Scrub.text(p.details),
                )
            }
            sections += FeedbackReport.Section("Steps, most recent last", text = Scrub.text(steps.snapshot().joinToString("\n")))
            sections += FeedbackReport.Section("Logcat, this app only", text = Logcat.read(logcatLines)?.let(Scrub::text) ?: "(not available)")
        }
        FeedbackReport.format("Feedback report ${draft.ticket} for $appName ${versionName} (${versionCode}), ${DeviceReport.date(System.currentTimeMillis())}", sections)
    }

    private fun messageSection(draft: FeedbackDraft): FeedbackReport.Section {
        val rows = mutableListOf("Type" to draft.kind.word)
        if (draft.stars > 0) rows += "Rating" to "${draft.stars} / 5"
        if (draft.contact.isNotBlank()) rows += "Reply to" to draft.contact.trim()
        if (draft.screenshot != null) rows += "Screenshot" to "attached"
        return FeedbackReport.Section("Message", rows, draft.message.trim().ifEmpty { "(no message)" })
    }

    /** The mail subject for [draft]. */
    fun subject(draft: FeedbackDraft): String = FeedbackReport.subject(appKey, draft.kind, versionName, versionCode, draft.ticket)

    // ---- Sending ----

    /**
     * Sends [draft] the [send] way. [context] should be the screen's activity. After an
     * [FeedbackResult.OPENED] or [FeedbackResult.SENT], the last problem counts as reported.
     */
    suspend fun send(context: Context, draft: FeedbackDraft): FeedbackResult {
        val result = when (val to = send) {
            is FeedbackSend.Email -> sendEmail(context, to, draft)
            is FeedbackSend.Webhook -> postWebhook(to, draft)
            is FeedbackSend.GitHub -> openGitHub(context, to, draft)
        }
        if (result == FeedbackResult.OPENED || result == FeedbackResult.SENT) dismissProblem()
        return result
    }

    private suspend fun sendEmail(context: Context, to: FeedbackSend.Email, draft: FeedbackDraft): FeedbackResult {
        val reportFile = if (draft.includeDetails) withContext(Dispatchers.IO) {
            cleanShareDir()
            File(shareDir, FeedbackReport.fileName(draft.ticket)).apply { writeText(report(draft)) }
        } else null
        fun share(f: File?): Uri? = f?.let { runCatching { uriFor(it) }.onFailure { e -> Log.w(TAG, "No share URI for $it", e) }.getOrNull() }
        val reportUri = share(reportFile)
        val uris = listOfNotNull(reportUri, share(draft.screenshot))
        val intent = if (uris.size > 1) {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        } else {
            Intent(Intent.ACTION_SEND).apply { uris.firstOrNull()?.let { putExtra(Intent.EXTRA_STREAM, it) } }
        }
        intent.putExtra(Intent.EXTRA_EMAIL, arrayOf(to.addressFor(appKey)))
            .putExtra(Intent.EXTRA_SUBJECT, subject(draft))
            // The body names the file only when it really is attached
            .putExtra(Intent.EXTRA_TEXT, mailBody(draft, reportFile?.name?.takeIf { reportUri != null }))
        if (uris.isNotEmpty()) {
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.clipData = ClipData.newRawUri("", uris.first()).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        }
        // SEND carries attachments; the mailto selector keeps the list to mail apps
        intent.selector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            FeedbackResult.OPENED
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No mail app for feedback")
            FeedbackResult.NO_APP
        }
    }

    /** The mail's text: the message, the rating, then one line naming the ticket, the version and the phone. */
    internal fun mailBody(draft: FeedbackDraft, attachment: String?): String = buildString {
        append(draft.message.trim()).append("\n\n")
        if (draft.stars > 0) append(app.getString(R.string.kit_feedback_rating, draft.stars)).append("\n\n")
        append("--\n")
        append("#${draft.ticket} · $appName $versionName ($versionCode) · ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}\n")
        if (attachment != null) append(app.getString(R.string.kit_feedback_mail_details, attachment)).append('\n')
    }

    private suspend fun postWebhook(to: FeedbackSend.Webhook, draft: FeedbackDraft): FeedbackResult {
        if (!KitNetwork.permitted(app)) return FeedbackResult.FAILED
        val reportText = if (draft.includeDetails) report(draft) else null
        return withContext(Dispatchers.IO) {
            runCatching {
                val json = JSONObject()
                    .put("app", appKey)
                    .put("package", app.packageName)
                    .put("version", versionName)
                    .put("versionCode", versionCode)
                    .put("ticket", draft.ticket)
                    .put("kind", draft.kind.word.lowercase())
                    .put("message", draft.message.trim())
                    .put("rating", draft.stars)
                    .put("contact", draft.contact.trim())
                    .put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
                    .put("android", Build.VERSION.SDK_INT)
                if (reportText != null) json.put("report", reportText)
                draft.screenshot?.takeIf { it.exists() }?.let {
                    json.put("screenshot", JSONObject().put("type", "image/jpeg").put("base64", Base64.encodeToString(it.readBytes(), Base64.NO_WRAP)))
                }
                val connection = (URL(to.url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    to.headers.forEach { (k, v) -> setRequestProperty(k, v) }
                }
                try {
                    connection.outputStream.use { it.write(json.toString().toByteArray()) }
                    if (connection.responseCode in 200..299) FeedbackResult.SENT else FeedbackResult.FAILED.also { Log.w(TAG, "Webhook answered ${connection.responseCode}") }
                } finally {
                    connection.disconnect()
                }
            }.getOrElse {
                Log.w(TAG, "Webhook failed", it)
                FeedbackResult.FAILED
            }
        }
    }

    private suspend fun openGitHub(context: Context, to: FeedbackSend.GitHub, draft: FeedbackDraft): FeedbackResult {
        val body = withContext(Dispatchers.IO) {
            val sections = mutableListOf(FeedbackReport.Section("Message", text = draft.message.trim()))
            if (draft.stars > 0) sections[0] = sections[0].copy(rows = listOf("Rating" to "${draft.stars} / 5"))
            if (draft.includeDetails) {
                sections += DeviceReport.app(app, this@Feedback)
                sections += DeviceReport.device(app)
                lastProblem()?.let { p ->
                    sections += FeedbackReport.Section(
                        "Last problem",
                        listOf("What" to p.kind.label, "When" to DeviceReport.date(p.time)),
                        // Public page: the trace's first lines only, no logcat
                        Scrub.text(p.details.substringBefore("\n--- Logcat").lines().take(30).joinToString("\n")),
                    )
                }
            }
            FeedbackReport.format("Ticket ${draft.ticket}", sections)
        }
        val title = draft.message.trim().lineSequence().firstOrNull().orEmpty().take(80).ifEmpty { "${draft.kind.word} in $versionName" }
        val url = FeedbackReport.gitHubIssueUrl(to.owner, to.repo, "${draft.kind.word}: $title", "```\n$body```", to.labels)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            FeedbackResult.OPENED
        } catch (e: ActivityNotFoundException) {
            FeedbackResult.NO_APP
        }
    }

    // ---- Screenshots and files ----

    /**
     * Copies the picture at [uri] (from the photo picker) into the app's cache, at most 1600 px on
     * its long side as a JPEG, so it can be attached and shared. Null when it can't be read.
     */
    suspend fun importScreenshot(uri: Uri): File? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = app.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SHOT) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
                ?: return@runCatching null
            val scale = MAX_SHOT.toFloat() / maxOf(decoded.width, decoded.height)
            val bitmap = if (scale < 1f) Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true) else decoded
            shareDir.mkdirs()
            shareDir.listFiles { f -> f.name.startsWith("screenshot-") }?.forEach { it.delete() }
            File(shareDir, "screenshot-${System.currentTimeMillis()}.jpg").also { out ->
                out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            }
        }.onFailure { Log.w(TAG, "Couldn't read the screenshot", it) }.getOrNull()
    }

    private fun uriFor(file: File): Uri = FileProvider.getUriForFile(app, "${app.packageName}$AUTHORITY_SUFFIX", file)

    /** Reports older than a day go: the mail app has long since read them. */
    private fun cleanShareDir() {
        shareDir.mkdirs()
        val old = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
        shareDir.listFiles { f -> f.name.startsWith("report-") && f.lastModified() < old }?.forEach { it.delete() }
    }

    companion object {
        private const val TAG = "PublishlyKit.Feedback"
        private const val DIR = "publishly_feedback"
        private const val KEY_SEEN = "problems_seen_until"
        private const val MAX_SHOT = 1600

        /** Matches the provider in the kit's manifest: `${applicationId}.publishly.feedback`. */
        internal const val AUTHORITY_SUFFIX = ".publishly.feedback"

        /** The last [Feedback] built in this process: the View screen uses it. It holds the application context only, so it leaks nothing. */
        @SuppressLint("StaticFieldLeak")
        @JvmStatic
        @Volatile
        var current: Feedback? = null
            private set

        /** [log] on [current], for code that doesn't hold the instance. Does nothing before one is built. */
        @JvmStatic
        fun step(message: String) {
            current?.log(message)
        }

        /** "Sorry, the app closed unexpectedly" or "…stopped responding". */
        @JvmStatic
        fun problemTitle(context: Context, problem: AppProblem): String = context.getString(
            if (problem.kind == AppProblem.Kind.ANR) R.string.kit_feedback_crash_title_anr else R.string.kit_feedback_crash_title,
        )

        /** "Dec 7, 2:02 PM", in the user's own format: when the problem happened. */
        @JvmStatic
        fun problemTime(context: Context, problem: AppProblem): String =
            DateUtils.formatDateTime(context, problem.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH)
    }
}

/**
 * The kit's own FileProvider, under its own name so it never clashes with the app's
 * `androidx.core.content.FileProvider`. Its paths (`kit_feedback_paths`) are in the manifest.
 */
class FeedbackFileProvider : FileProvider()
