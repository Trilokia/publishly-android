package inc.trilokia.publishly.kit.drops

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/**
 * The base of the View parts: follows [drops] while the view is on screen, and rests otherwise.
 * [DropCardView] is the card; extend this for a card or a top-bar timer of your own, with the words
 * from [DropText] and the buttons through [Drops.act].
 */
abstract class DropView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val scope = MainScope()
    private var job: Job? = null

    /** What to show. Set it once the view exists; the same [Drops] can feed several views. */
    var drops: Drops? = null
        set(value) {
            field = value
            follow(windowVisibility == VISIBLE && isAttachedToWindow)
        }

    /** A new moment: each second while something counts down. Null when there is no drop to show. */
    protected abstract fun onDrop(drops: Drops, shown: DropNow?)

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        follow(visibility == View.VISIBLE)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        follow(false)
    }

    private fun follow(on: Boolean) {
        job?.cancel()
        val drops = drops
        job = if (on && drops != null) scope.launch { drops.state.collect { onDrop(drops, it) } } else null
    }

    internal fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
