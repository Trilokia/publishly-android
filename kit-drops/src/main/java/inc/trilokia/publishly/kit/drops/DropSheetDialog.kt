package inc.trilokia.publishly.kit.drops

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.style.LeadingMarginSpan
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import inc.trilokia.publishly.kit.KitTheme
import inc.trilokia.publishly.kit.drops.DropCardView.Companion.paintPill
import inc.trilokia.publishly.kit.drops.DropCardView.Companion.show

/** The sheet for View apps: the steps, the code once there is one, and the one button. Opened with [Drops.showSheet]. */
internal class DropSheetDialog(private val activity: Activity, private val drops: Drops) :
    Dialog(activity, KitTheme.dialogStyle ?: inc.trilokia.publishly.kit.R.style.Theme_PublishlyKit_Dialog) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        val sheet = Sheet(activity)
        // Scrolls at a large font size or in landscape
        val scroll = ScrollView(activity).apply { addView(sheet) }
        setContentView(scroll)
        sheet.drops = drops
        val c = KitTheme.colors(activity)
        window?.run {
            // Down to the edge of the screen, under the navigation bar; the padding below keeps the buttons above it
            WindowCompat.setDecorFitsSystemWindows(this, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) attributes = attributes.apply { fitInsetsTypes = 0 }
            val round = 28 * activity.resources.displayMetrics.density
            setBackgroundDrawable(GradientDrawable().apply {
                setColor(c.surface)
                cornerRadii = floatArrayOf(round, round, round, round, 0f, 0f, 0f, 0f)
            })
            setGravity(Gravity.BOTTOM)
            val most = (640 * activity.resources.displayMetrics.density).toInt()
            val wide = activity.resources.displayMetrics.widthPixels > most
            setLayout(if (wide) most else ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setWindowAnimations(android.R.style.Animation_InputMethod)
        }
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { v, insets ->
            v.setPadding(0, 0, 0, insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom)
            insets
        }
    }

    private inner class Sheet(context: Context) : DropView(context) {
        private val c = KitTheme.colors(context)
        private var built: List<Any?>? = null
        private lateinit var line: TextView
        private var detail: TextView? = null

        init {
            orientation = VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(12))
        }

        override fun onDrop(drops: Drops, shown: DropNow?) {
            if (shown == null) {
                dismiss()
                return
            }
            drops.markSheetShown(shown)
            val text = DropText(context, shown)
            // Built again only when more than the clock changed
            val parts = listOf(shown.drop, shown.state, shown.anyMinute, shown.code, shown.claiming, shown.claimFailed, text.detail == null)
            if (parts != built) {
                built = parts
                build(drops, shown, text)
            }
            line.show(text.line)
            detail?.show(text.detail.orEmpty())
        }

        private fun build(drops: Drops, shown: DropNow, text: DropText) {
            removeAllViews()
            words(text.title, 22f, c.text, bold = true)
            line = words(text.line, 15f, c.textSecondary, top = 2)
            detail = text.detail?.let { words(it, 14f, c.textSecondary, top = 2) }
            shown.code?.let { code ->
                addView(TextView(context).apply {
                    this.text = code
                    textSize = 20f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    gravity = Gravity.CENTER
                    setTextColor(c.text)
                    setTextIsSelectable(true)
                    contentDescription = context.getString(R.string.kit_drops_code_label) + ": " + code.toList().joinToString(" ")
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        setStroke(dp(2), c.accent, dp(6).toFloat(), dp(4).toFloat())
                    }
                    setPadding(dp(12), dp(14), dp(12), dp(14))
                }, row(16))
                addView(link(R.string.kit_drops_copy) { drops.copyCode(context, code) }, row(4))
            }
            text.steps.forEachIndexed { i, step -> step("${i + 1}.  ", step, top = if (i == 0) 16 else 8) }
            text.problem?.let { words(it, 14f, c.text, top = 12) }
            text.sheetButton?.let { label ->
                addView(DropCardView.pill(context).apply {
                    this.text = label
                    textSize = 16f
                    maxLines = 2
                    paintPill(c)
                    isEnabled = !shown.claiming
                    alpha = if (shown.claiming) 0.6f else 1f
                    setOnClickListener { drops.act(activity, shown) }
                }, row(20))
            }
            addView(link(R.string.kit_drops_hide) { hide(drops, shown) }, row(4))
            addView(link(R.string.kit_drops_turn_off) { drops.turnOffAlerts() }, row(0))
        }

        private fun hide(drops: Drops, shown: DropNow) {
            if (shown.code == null) return drops.hide(shown.drop)
            KitTheme.show(
                KitTheme.dialog(activity)
                    .setTitle(R.string.kit_drops_hide_code_title)
                    .setMessage(R.string.kit_drops_hide_code)
                    .setPositiveButton(R.string.kit_drops_hide_yes) { _, _ -> drops.hide(shown.drop) }
                    .setNegativeButton(R.string.kit_drops_cancel, null),
            )
        }

        private fun words(text: String, size: Float, color: Int, bold: Boolean = false, top: Int = 0): TextView = TextView(context).apply {
            this.text = text
            textSize = size
            fontFeatureSettings = "tnum"
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            this@Sheet.addView(this, row(top))
        }

        /** A second line starts under the first word, not under the number. */
        private fun step(number: String, step: String, top: Int) {
            val view = words("", 16f, c.text, top = top)
            view.text = SpannableString(number + step).apply {
                setSpan(LeadingMarginSpan.Standard(0, view.paint.measureText(number).toInt()), 0, length, 0)
            }
        }

        private fun link(label: Int, onClick: () -> Unit) = Button(context, null, android.R.attr.borderlessButtonStyle).apply {
            setText(label)
            isAllCaps = false
            textSize = 14f
            setTextColor(ColorStateList.valueOf(c.accent))
            setOnClickListener { onClick() }
        }

        private fun row(top: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(top) }
    }
}
