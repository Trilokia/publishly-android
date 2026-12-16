package inc.trilokia.publishly.kit.drops

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import inc.trilokia.publishly.kit.KitColors
import inc.trilokia.publishly.kit.KitTheme

/**
 * The drop as a card for View apps: its name, a countdown or the codes left, a bell and one button,
 * in the app's colours ([KitTheme]). Gone while there is no drop. A tap opens the sheet with the
 * steps ([Drops.showSheet]). Compose apps use `DropCard` from kit-drops-compose.
 *
 * ```xml
 * <inc.trilokia.publishly.kit.drops.DropCardView
 *     android:id="@+id/drop_card" android:layout_width="match_parent" android:layout_height="wrap_content" />
 * ```
 * ```kotlin
 * findViewById<DropCardView>(R.id.drop_card).drops = drops
 * ```
 */
class DropCardView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : DropView(context, attrs) {
    private val title = TextView(context).apply {
        textSize = 16f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }
    private val line = TextView(context).apply {
        textSize = 14f
        fontFeatureSettings = "tnum"
    }
    private val bell = ImageButton(context).apply { scaleType = android.widget.ImageView.ScaleType.CENTER }
    private val button = pill(context)
    private var painted: KitColors? = null

    init {
        minimumHeight = dp(72)
        setPaddingRelative(dp(16), dp(10), dp(10), dp(10))
        val words = LinearLayout(context).apply {
            orientation = VERTICAL
            addView(title)
            addView(line)
        }
        val buttons = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(bell, LayoutParams(dp(48), dp(48)))
            addView(button, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        }
        val wrap = ViewGroup.LayoutParams.WRAP_CONTENT
        if (resources.configuration.fontScale > 1.3f) {
            // Large text: the buttons go under the words, which would get too little room beside them
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(words, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, wrap))
            addView(buttons, LayoutParams(wrap, wrap).apply { gravity = Gravity.END })
        } else {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(words, LayoutParams(0, wrap, 1f))
            addView(buttons, LayoutParams(wrap, wrap))
        }
        visibility = GONE
    }

    override fun onDrop(drops: Drops, shown: DropNow?) {
        visibility = if (shown == null) GONE else VISIBLE
        if (shown == null) return
        paint()
        val text = DropText(context, shown)
        title.show(text.title)
        line.show(text.line)

        bell.visibility = if (shown.canRemind) VISIBLE else GONE
        bell.setImageResource(if (shown.reminding) R.drawable.kit_drops_bell_on else R.drawable.kit_drops_bell)
        bell.contentDescription = context.getString(if (shown.reminding) R.string.kit_drops_remind_on else R.string.kit_drops_remind)
        bell.setOnClickListener { drops.toggleReminder(context, shown) }

        button.visibility = if (text.button == null) GONE else VISIBLE
        button.show(text.button.orEmpty())
        val sheet = OnClickListener { activity()?.let(drops::showSheet) }
        // A code is taken and shown in the sheet, where there is room for it
        button.setOnClickListener(if (shown.opensSheet) sheet else OnClickListener { drops.act(context, shown) })
        setOnClickListener(sheet)
    }

    private fun activity(): Activity? {
        var c: Context? = context
        while (c is android.content.ContextWrapper && c !is Activity) c = c.baseContext
        return c as? Activity
    }

    private fun paint() {
        val c = KitTheme.colors(context)
        if (c == painted) return
        painted = c
        val shape = GradientDrawable().apply {
            setColor(ColorUtils.blendARGB(c.surface, c.accent, 0.08f))
            cornerRadius = dp(20).toFloat()
        }
        background = RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(c.accent, 0x30)), shape, shape)
        title.setTextColor(c.text)
        line.setTextColor(c.textSecondary)
        bell.imageTintList = ColorStateList.valueOf(c.accent)
        bell.background = RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(c.accent, 0x30)), null, null)
        button.paintPill(c)
    }

    internal companion object {
        /** A filled, round-ended button. */
        fun pill(context: Context) = Button(context).apply {
            val density = resources.displayMetrics.density
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 1
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = (48 * density).toInt()
            stateListAnimator = null
            setPadding((18 * density).toInt(), 0, (18 * density).toInt(), 0)
        }

        fun Button.paintPill(c: KitColors) {
            val density = resources.displayMetrics.density
            val on = KitColors.onColor(c.accent)
            val fill = GradientDrawable().apply {
                setColor(c.accent)
                cornerRadius = 24 * density
            }
            val ripple = RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(on, 0x40)), fill, null)
            // 40dp to see, 48dp to touch
            background = android.graphics.drawable.InsetDrawable(ripple, 0, (4 * density).toInt(), 0, (4 * density).toInt())
            setTextColor(on)
            setPadding((18 * density).toInt(), 0, (18 * density).toInt(), 0)
        }

        /** Only a text that changed: the card is drawn again every second. */
        fun TextView.show(text: String) {
            if (!text.contentEquals(this.text)) this.text = text
        }
    }
}
