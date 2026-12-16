package inc.trilokia.publishly.kit.drops

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import inc.trilokia.publishly.kit.KitNetwork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONException
import java.lang.ref.WeakReference
import kotlin.random.Random

/**
 * Promo code drops: "50 codes on Sunday at 7:30 pm, first come, first served". One small public
 * file says when and where ([DropFeed] has the format); this class reads it, picks the one drop to
 * show, and does what its buttons say. The codes are never in the file or the app: people claim
 * them at a link (`claim`), or here in the app from an address that gives one code per phone
 * (`codes`, for example the ready Google Sheet in `drops-sheet/`).
 *
 * ```kotlin
 * val drops = Drops(context, url = "https://example.com/drops.json", enabled = { !isPro })
 * DropCard(drops)            // Compose (kit-drops-compose)
 * dropCardView.drops = drops // View
 * ```
 *
 * The last good file is kept, so the card works offline, and a file that can't be read changes
 * nothing. The file is read again only while something of the drops is on screen: every 5 minutes,
 * 2 while a drop is live, 1 when its start is due.
 *
 * Build it once, best in your `Application`: a reminder then asks [enabled] itself. Built in an
 * activity it works too, and a reminder goes by what [enabled] said last.
 */
class Drops @JvmOverloads constructor(
    context: Context,
    /** Where the file is. */
    private val url: String? = null,
    /**
     * Whether this user should see drops at all, usually "Pro isn't unlocked". While it says false,
     * nothing is shown, fetched or notified. Asked about once a second on the main thread, so it
     * should read a value, not work one out.
     */
    private val enabled: () -> Boolean = { true },
    /** Instead of [url]: returns the same JSON text from Remote Config or your own server, null when there is none. */
    private val source: (suspend () -> String?)? = null,
    /** The user is back from Google Play's redeem page: ask Play again whether Pro is owned. */
    private val onBackFromPlay: () -> Unit = {},
) {
    private val app = context.applicationContext
    private val store = DropStore(app)
    private val scope: CoroutineScope = MainScope()
    private val fetching = Mutex()
    private val debuggable = app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    // Names the place the kept file came from, so a new address doesn't show the old one's drops
    private val from = if (source != null) "source" else url.orEmpty()

    /** This phone's share of the first 20 seconds of a drop, see [DropRules.countDue]. */
    private val spread = Random.nextLong(20_000)
    private var triedFeedAt = 0L
    private var triedCountAt = 0L
    private var lastJson: String? = null
    private var lastFeed: DropFeed? = null

    init {
        if (url == null && source == null) Log.w(TAG, "Drops has neither a url nor a source: there will be nothing to show")
        current = this
    }

    // ---------------------------------------------------------------- what is shown

    /**
     * The drop to show at this moment, or null. Moves every second while it counts down, and only
     * works while someone collects it: use `collectAsStateWithLifecycle()` or `repeatOnLifecycle`, so
     * it rests while the app is not on screen.
     */
    val state: StateFlow<DropNow?> by lazy { beats().stateIn(scope, SharingStarted.WhileSubscribed(), look()) }

    private fun beats() = flow {
        DropReminders.restore(app, store)
        while (true) {
            val seen = changes.value
            val shown = look()
            emit(shown)
            refreshWhenOld(shown)
            withTimeoutOrNull(DropRules.nextBeat(shown, System.currentTimeMillis())) { changes.first { it != seen } }
        }
    }

    /** [state] worked out now, for a moment when nobody collects it. */
    fun now(): DropNow? = look()

    /**
     * The link for your "Community" or "Join us" button. While a drop is shown: where to join it,
     * and its post or page while it is live. Otherwise the file's `community`. Null when the file
     * names none, or was never read.
     */
    fun communityLink(): String? = DropRules.communityLink(feed()?.community, look())

    /** "Code drop alerts": off means no card, no timer, no sheet and no reminder. On until the user turns it off. */
    var alertsOn: Boolean
        get() = store.alerts
        set(on) {
            store.alerts = on
            changed()
        }

    /** Whether drops are for this user at all: what the `enabled` you gave says now. */
    fun isEnabled(): Boolean = checkEnabled()

    internal fun checkEnabled(): Boolean = enabled().also { store.enabled = it }

    private fun look(): DropNow? {
        if (!checkEnabled() || !store.alerts) return null
        val now = System.currentTimeMillis()
        val held = store.held()
        val drop = DropRules.choose(feed()?.drops.orEmpty(), now, held, store::hidden, store::count) ?: return null
        val count = if (drop.codes != null) store.count(drop.id) else null
        val state = DropRules.state(drop, now, count)
        val claim = claims.value[drop.id]
        return DropNow(
            drop = drop,
            state = state,
            now = now,
            total = count?.total ?: drop.total,
            left = count?.left ?: drop.left,
            code = held.firstOrNull { it.drop.id == drop.id }?.code,
            canRemind = state == DropState.COMING && DropReminders.supported(app),
            reminding = state == DropState.COMING && store.reminder(drop.id) != null && DropReminders.allowed(app),
            claiming = claim == Claim.ASKING,
            claimFailed = claim == Claim.FAILED,
        )
    }

    private fun feed(): DropFeed? {
        val json = (if (debuggable) store.sample else null) ?: store.feed(from) ?: return null
        if (json != lastJson) {
            lastJson = json
            lastFeed = runCatching { DropFeed.parse(json) }.getOrNull()
        }
        return lastFeed
    }

    // ---------------------------------------------------------------- reading the file

    private fun refreshWhenOld(shown: DropNow?) {
        // The file isn't asked for someone who gets nothing from it
        if (!store.enabled || !store.alerts || (debuggable && store.sample != null)) return
        val now = System.currentTimeMillis()
        val up = SystemClock.elapsedRealtime()
        val age = now - store.fetchedAt(from)
        // A clock that was set back must not stop it; without a network, one try a minute is enough
        if ((age < 0 || age >= DropRules.refreshEvery(shown)) && rested(triedFeedAt, up)) {
            triedFeedAt = up
            scope.launch { readFile() }
        }
        if (shown != null && DropRules.countDue(shown, store.count(shown.drop.id), now, spread) && rested(triedCountAt, up)) {
            triedCountAt = up
            scope.launch { readCount(shown.drop) }
        }
    }

    private fun rested(triedAt: Long, up: Long) = triedAt == 0L || up - triedAt >= DropRules.MINUTE

    /**
     * Reads the file now, whatever its age, and returns whether a good one came. The parts on
     * screen do this by themselves; use it for a pull to refresh.
     */
    suspend fun refresh(): Boolean {
        triedFeedAt = SystemClock.elapsedRealtime()
        return readFile()
    }

    private suspend fun readFile(): Boolean {
        if (!fetching.tryLock()) return false
        try {
            val json = try {
                when {
                    source != null -> source.invoke()
                    url == null || !KitNetwork.permitted(app) -> null
                    else -> DropHttp.get(url)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Drops not fetched, the last file stays: $e")
                null
            } ?: return false
            val feed = try {
                withContext(Dispatchers.Default) { DropFeed.parse(json) }
            } catch (e: JSONException) {
                Log.w(TAG, "The drops file can't be read, the last good one stays: ${e.message}")
                return false
            }
            if (feed.problems.isNotEmpty()) Log.w(TAG, "The drops file: ${feed.problems.joinToString("; ")}")
            store.keepFeed(from, json, System.currentTimeMillis(), feed.drops.mapTo(HashSet()) { it.id })
            DropReminders.follow(app, store, feed.drops)
            changed()
            return true
        } finally {
            fetching.unlock()
        }
    }

    private suspend fun readCount(drop: Drop) {
        if (!KitNetwork.permitted(app)) return
        val count = runCatching { DropCodes.count(drop.codes!!, drop.id, System.currentTimeMillis()) }
            .onFailure { Log.w(TAG, "Codes left not fetched: $it") }
            .getOrNull() ?: return
        store.keepCount(drop.id, count)
        changed()
    }

    // ---------------------------------------------------------------- what the buttons do

    /** Does what the main button of [shown] says: see [DropNow.action]. */
    fun act(context: Context, shown: DropNow) {
        when (shown.action) {
            DropAction.JOIN -> shown.drop.join?.let { DropLinks.open(context, it) }
            DropAction.CLAIM -> shown.drop.claim?.let { DropLinks.open(context, it) }
            DropAction.GET_CODE -> getCode(shown.drop)
            DropAction.REDEEM -> openRedeem(context, shown.code)
            null -> {}
        }
    }

    /**
     * Asks the `codes` address for this phone's code. [state] says how it goes: `claiming`, then
     * `code`, or `claimFailed`. It goes on when the sheet is closed, and asking twice is safe: the
     * same phone gets the same code.
     */
    private fun getCode(drop: Drop) {
        val address = drop.codes ?: return
        if (claims.value[drop.id] == Claim.ASKING) return
        claim(drop.id, Claim.ASKING)
        scope.launch {
            val answer = when {
                DropSample.isSample(drop) -> DropSample.answer(drop).also { delay(1200) }
                !KitNetwork.permitted(app) -> ClaimAnswer.Failed("no INTERNET permission")
                else -> ask(address, drop.id)
            }
            val now = System.currentTimeMillis()
            when (answer) {
                is ClaimAnswer.Code -> store.keepCode(HeldCode(drop, answer.code, now))
                ClaimAnswer.Soon -> store.keepCount(drop.id, DropCount(drop.total, drop.left, soon = true, at = now))
                ClaimAnswer.Gone -> store.keepCount(drop.id, DropCount(drop.total, 0, at = now))
                ClaimAnswer.Over -> {
                    store.keepCount(drop.id, DropCount(drop.total, null, over = true, at = now))
                    toast(app.getString(R.string.kit_drops_over))
                }
                is ClaimAnswer.Failed -> Log.w(TAG, "No code this time: ${answer.why}")
            }
            claim(drop.id, if (answer is ClaimAnswer.Failed) Claim.FAILED else null)
        }
    }

    /** A busy Sheet is asked again twice, after a moment that differs per phone, before the user is. */
    private suspend fun ask(address: String, dropId: String): ClaimAnswer {
        val began = SystemClock.elapsedRealtime()
        var answer = DropCodes.claim(address, dropId, store.phone)
        repeat(2) {
            if (answer !is ClaimAnswer.Failed || SystemClock.elapsedRealtime() - began > 30_000) return answer
            delay(Random.nextLong(1000, 3000))
            answer = DropCodes.claim(address, dropId, store.phone)
        }
        return answer
    }

    /**
     * The bell: on, off, or on and asking for the notification permission it needs. [context] must
     * lead to an activity, which every view's and every composable's does.
     */
    fun toggleReminder(context: Context, shown: DropNow) {
        val drop = shown.drop
        when {
            shown.reminding -> {
                DropReminders.cancel(app, store, drop.id)
                toast(app.getString(R.string.kit_drops_reminder_off))
            }
            drop.start <= System.currentTimeMillis() || !DropReminders.supported(app) -> return
            else -> {
                // Set now, lit once the phone allows it: the bell looks at both
                DropReminders.set(app, store, Reminder.of(drop))
                val activity = context.findActivity()
                if (DropReminders.allowed(app)) {
                    toast(app.getString(R.string.kit_drops_reminder_on, DropText.day(context, drop.start)))
                } else if (activity != null) {
                    DropReminders.ask(activity, store)
                }
            }
        }
        changed()
    }

    /**
     * Google Play's redeem page, with [code] filled in when there is one. For an "I have a code" row
     * too. `onBackFromPlay` runs when the user is back in the app.
     */
    @JvmOverloads
    fun openRedeem(context: Context, code: String? = null) {
        val page = Uri.parse(REDEEM + if (code == null) "" else "?code=" + Uri.encode(code))
        val opened = DropLinks.start(context, Intent(Intent.ACTION_VIEW, page).setPackage("com.android.vending")) ||
            DropLinks.start(context, Intent(Intent.ACTION_VIEW, page))
        if (!opened) {
            Log.w(TAG, "Nothing can open $REDEEM")
            return
        }
        store.held().firstOrNull { it.code == code && !it.opened }?.let { store.keepCode(it.copy(opened = true)) }
        callWhenBack()
        changed()
    }

    private var waitingForPlay = false

    private fun callWhenBack() {
        if (waitingForPlay) return
        waitingForPlay = true
        (app as? Application)?.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            private var left = false
            override fun onActivityPaused(activity: Activity) {
                left = true
            }

            override fun onActivityResumed(activity: Activity) {
                if (!left) return
                app.unregisterActivityLifecycleCallbacks(this)
                waitingForPlay = false
                onBackFromPlay()
                changed()
            }

            override fun onActivityCreated(activity: Activity, state: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    /** Puts the code on the clipboard. */
    fun copyCode(context: Context, code: String) {
        context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(app.getString(R.string.kit_drops_code_label), code))
        // Android 13 and up show what was copied by themselves
        if (android.os.Build.VERSION.SDK_INT < 33) toast(app.getString(R.string.kit_drops_copied))
    }

    /** "Hide this drop": it stays away on this phone for good, with its reminder and its code. */
    fun hide(drop: Drop) {
        DropReminders.cancel(app, store, drop.id)
        store.hide(drop.id)
        changed()
    }

    /** "Turn off alerts", with a word that it worked. [alertsOn] turns them back on. */
    fun turnOffAlerts() {
        alertsOn = false
        toast(app.getString(R.string.kit_drops_alerts_off))
    }

    /** The sheet for View apps: the steps, the code once there is one, and the button. Compose apps have `DropSheet`. */
    fun showSheet(activity: Activity) {
        if (!activity.isFinishing && !activity.isDestroyed && look() != null) DropSheetDialog(activity, this).show()
    }

    /**
     * Shows the sheet when a drop is live and its sheet was never up: once per drop. Call it at a
     * quiet moment, for example with each value of [state]. True when it came up.
     */
    fun showSheetIfDue(activity: Activity): Boolean {
        val shown = look()
        if (shown == null || !sheetDue(shown) || activity.isFinishing) return false
        markSheetShown(shown)
        showSheet(activity)
        return true
    }

    /** A live drop whose sheet wasn't shown yet, so the sheet may come up by itself once ([markSheetShown]). */
    fun sheetDue(shown: DropNow?): Boolean =
        shown != null && DropRules.sheetDue(shown, counted = store.count(shown.drop.id) != null) && !store.sheetShown(shown.drop.id)

    /** The sheet was shown, by itself or because the card was tapped. Counts only while the drop is live. */
    fun markSheetShown(shown: DropNow) {
        if (shown.state == DropState.LIVE) store.markSheetShown(shown.drop.id)
    }

    // ---------------------------------------------------------------- debug builds only

    /**
     * Shows a made-up drop instead of the file's, to look at every state in your own app. Null for
     * the file again. Does nothing in a release build. Setting one starts it afresh: not hidden, no
     * code, no reminder.
     */
    var sample: DropSample?
        get() = if (!debuggable) null else store.sample?.let { json -> DropSample.entries.firstOrNull { DropSample.ID + it.name.lowercase() + "\"" in json } }
        set(which) {
            if (!debuggable) return
            store.reminders().filter { it.id.startsWith(DropSample.ID) }.forEach { DropReminders.cancel(app, store, it.id) }
            store.sample = which?.json(System.currentTimeMillis())
            claims.value = emptyMap()
            store.alerts = true
            changed()
        }

    // ----------------------------------------------------------------

    private enum class Claim { ASKING, FAILED }

    private fun claim(id: String, how: Claim?) {
        claims.update { if (how == null) it - id else it + (id to how) }
        changed()
    }

    private fun toast(text: String) = Toast.makeText(app, text, Toast.LENGTH_LONG).show()

    private fun changed() = changes.update { it + 1 }

    internal companion object {
        private const val TAG = "PublishlyKit.Drops"
        private const val REDEEM = "https://play.google.com/redeem"

        // For the whole app: two screens may each have built their own Drops
        private val changes = MutableStateFlow(0)
        private val claims = MutableStateFlow(emptyMap<String, Claim>())

        private var currentRef = WeakReference<Drops>(null)

        /** The one built last, if it is still around: the reminder asks it. Weak, as `enabled` may hold an activity. */
        var current: Drops?
            get() = currentRef.get()
            set(drops) {
                currentRef = WeakReference(drops)
            }

        private tailrec fun Context.findActivity(): Activity? = when (this) {
            is Activity -> this
            is ContextWrapper -> baseContext.findActivity()
            else -> null
        }
    }
}
