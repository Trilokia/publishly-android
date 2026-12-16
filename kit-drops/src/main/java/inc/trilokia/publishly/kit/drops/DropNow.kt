package inc.trilokia.publishly.kit.drops

/** What the main button of a drop does, see [Drops.act]. */
enum class DropAction {
    /** Opens `join`, so people are in before the start. */
    JOIN,

    /** Opens `claim`. */
    CLAIM,

    /** Asks the `codes` address for this phone's code. */
    GET_CODE,

    /** Opens Google Play with the code this phone was given filled in. */
    REDEEM,
}

/** The one drop to show and where it stands at [now], from [Drops.state]. [DropText] has the words for it. */
data class DropNow(
    val drop: Drop,
    val state: DropState,
    val now: Long,
    /** From the `codes` address when there is one, else from the file. */
    val total: Int? = null,
    val left: Int? = null,
    /** The code this phone was given, kept until the drop is hidden. */
    val code: String? = null,
    /** A bell makes sense: before the start, in an app that kept the notification permission in its manifest. */
    val canRemind: Boolean = false,
    /** The bell is lit: asked for, and the phone lets the app notify. */
    val reminding: Boolean = false,
    /** Asking for a code right now. */
    val claiming: Boolean = false,
    /** The last try for a code didn't get through. Nothing is lost, the user can try again. */
    val claimFailed: Boolean = false,
) {
    /** Between `start` and `startBy`: it may come at any minute. */
    val anyMinute: Boolean get() = state == DropState.DUE && drop.startBy != null && now < drop.startBy

    /** The main button, or null when there is nothing to do but wait. */
    val action: DropAction? get() = when {
        code != null -> DropAction.REDEEM
        state == DropState.LIVE -> if (drop.codes != null) DropAction.GET_CODE else DropAction.CLAIM
        (state == DropState.COMING || state == DropState.DUE) && drop.join != null -> DropAction.JOIN
        else -> null
    }

    /** The card's button opens the sheet: a code is taken and shown there, where there is room for it. */
    val opensSheet: Boolean get() = action == DropAction.GET_CODE || action == DropAction.REDEEM

    /** The top-bar timer is there for a drop that is coming or live, not for one that is gone. */
    val inTopBar: Boolean get() = state == DropState.COMING || state == DropState.DUE || state == DropState.LIVE
}
