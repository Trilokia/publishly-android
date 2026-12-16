package inc.trilokia.publishly.kit.drops

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import java.util.Date
import java.util.Locale

/**
 * Every word about a drop at one moment, from the `kit_drops_*` strings, so the Compose parts, the
 * View card and a card of your own say the same.
 */
class DropText(context: Context, shown: DropNow) {
    /** The drop's own name. */
    val title: String = shown.drop.title

    /** "Starts in 02:14:05", "Any minute now", "12 of 50 codes left", "Ends in 05:12:33", "Your code is ready"… */
    val line: String

    /** Under it in the sheet: the day and time of the start, or the end when [line] says something else. Null when there is nothing to add. */
    val detail: String?

    /** The top-bar timer: "02:14:05", "Any minute", "Live". */
    val chip: String

    /** The button on the card, null without one. */
    val button: String?

    /** The button in the sheet, null without one. */
    val sheetButton: String?

    /** How to get a code, in order. Empty when they are all claimed. */
    val steps: List<String>

    /** "Couldn't get your code…" after a try that failed, else null. */
    val problem: String?

    init {
        val drop = shown.drop
        fun text(id: Int, vararg args: Any) = context.getString(id, *args)
        val total = shown.total
        val left = shown.left
        val ends = drop.end?.let { text(R.string.kit_drops_ends_in, countdown(context, it - shown.now)) }

        line = when {
            shown.code != null -> text(R.string.kit_drops_code_ready)
            shown.state == DropState.COMING -> text(R.string.kit_drops_starts_in, countdown(context, drop.start - shown.now))
            shown.anyMinute -> text(R.string.kit_drops_any_minute)
            shown.state == DropState.DUE -> text(R.string.kit_drops_starting)
            shown.state == DropState.GONE -> text(R.string.kit_drops_claimed)
            left != null && total != null && total > 0 -> text(R.string.kit_drops_left_of, left, total)
            left != null -> text(R.string.kit_drops_left, left)
            else -> ends ?: text(R.string.kit_drops_live_now)
        }
        detail = when {
            shown.code != null -> null
            shown.state == DropState.COMING -> day(context, drop.start)
            shown.state == DropState.LIVE -> ends.takeIf { it != line }
            else -> null
        }
        chip = when {
            shown.state == DropState.COMING -> countdown(context, drop.start - shown.now)
            shown.anyMinute -> text(R.string.kit_drops_any_minute_short)
            shown.state == DropState.DUE -> text(R.string.kit_drops_starting)
            else -> text(R.string.kit_drops_live)
        }
        button = when (shown.action) {
            DropAction.JOIN -> text(R.string.kit_drops_join)
            DropAction.CLAIM -> text(R.string.kit_drops_claim)
            DropAction.GET_CODE -> text(R.string.kit_drops_get_code)
            DropAction.REDEEM -> text(R.string.kit_drops_my_code)
            null -> null
        }
        sheetButton = when (shown.action) {
            DropAction.JOIN -> text(R.string.kit_drops_join_on, DropLinks.name(drop.join!!))
            DropAction.CLAIM -> text(R.string.kit_drops_claim_on, DropLinks.name(drop.claim!!))
            DropAction.GET_CODE -> text(
                when {
                    shown.claiming -> R.string.kit_drops_getting_code
                    shown.claimFailed -> R.string.kit_drops_try_again
                    else -> R.string.kit_drops_get_my_code
                },
            )
            DropAction.REDEEM -> text(R.string.kit_drops_redeem)
            null -> null
        }
        problem = if (shown.claimFailed && shown.action == DropAction.GET_CODE) text(R.string.kit_drops_failed) else null

        val join = drop.join?.let(DropLinks::name)
        val claim = drop.claim?.let(DropLinks::name)
        steps = when {
            shown.code != null -> listOf(text(R.string.kit_drops_step_yours), text(R.string.kit_drops_step_filled_in))
            shown.state == DropState.GONE || shown.state == DropState.OVER -> emptyList()
            else -> listOfNotNull(
                join?.let { text(R.string.kit_drops_step_join, it) },
                when {
                    drop.codes != null && shown.state == DropState.LIVE -> text(R.string.kit_drops_step_get)
                    drop.codes != null -> text(R.string.kit_drops_step_come_back)
                    // Only known once it is posted
                    claim == null -> text(R.string.kit_drops_step_claim_at_start)
                    claim == join -> text(R.string.kit_drops_step_claim_there)
                    else -> text(R.string.kit_drops_step_claim_on, claim)
                },
                text(R.string.kit_drops_step_redeem),
            )
        }
    }

    companion object {
        /** "02:14:05", and "1d 5h" from a day on. */
        @JvmStatic
        fun countdown(context: Context, leftMs: Long): String {
            val seconds = secondsLeft(leftMs)
            if (seconds >= 86_400) return context.getString(R.string.kit_drops_days_hours, (seconds / 86_400).toInt(), (seconds % 86_400 / 3600).toInt())
            return clockText(seconds)
        }

        /** Counts the second it is in: 00:00:01 before the start, never 00:00:00. */
        internal fun secondsLeft(leftMs: Long): Long = (leftMs.coerceAtLeast(0) + 999) / 1000

        internal fun clockText(seconds: Long): String =
            String.format(Locale.getDefault(), "%02d:%02d:%02d", seconds / 3600, seconds % 3600 / 60, seconds % 60)

        /** "Sun, 20 Dec, 7:30 pm", in the phone's own time and clock. */
        internal fun day(context: Context, at: Long): String = DateUtils.formatDateTime(
            context, at,
            DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or
                DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR or DateUtils.FORMAT_SHOW_TIME,
        )

        internal fun clock(context: Context, at: Long): String = DateFormat.getTimeFormat(context).format(Date(at))
    }
}
