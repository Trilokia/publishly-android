package inc.trilokia.publishly.kit.feedback

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import inc.trilokia.publishly.kit.KitColors
import inc.trilokia.publishly.kit.KitScreen
import inc.trilokia.publishly.kit.KitTheme
import inc.trilokia.publishly.kit.R
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

/**
 * The feedback form for View-based apps (and the one the review prompt opens for a low rating):
 * what it's about, the message, a screenshot, "Include technical details" with "See what's sent",
 * and Send. Plain widgets in the [KitTheme] colours. Start it with [Feedback.open].
 */
class FeedbackActivity : Activity() {
    private val scope = MainScope()
    private lateinit var feedback: Feedback
    private lateinit var ticket: String
    private var stars = 0
    private var screenshot: File? = null
    private var sending = false

    private lateinit var kinds: RadioGroup
    private lateinit var message: android.widget.EditText
    private var contact: android.widget.EditText? = null
    private lateinit var details: CheckBox
    private lateinit var shotButton: Button
    private lateinit var shotView: ImageView
    private lateinit var problemNote: TextView
    private lateinit var sendButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        KitScreen.applyTheme(this)
        super.onCreate(savedInstanceState)
        feedback = Feedback.current ?: run {
            finish()
            return
        }
        ticket = savedInstanceState?.getString(STATE_TICKET) ?: feedback.newTicket()
        stars = intent.getIntExtra(EXTRA_STARS, 0)
        screenshot = savedInstanceState?.getString(STATE_SHOT)?.let(::File)?.takeIf { it.exists() }
        val startKind = runCatching { FeedbackKind.valueOf(intent.getStringExtra(EXTRA_KIND) ?: "") }.getOrDefault(FeedbackKind.BUG)

        val c = KitTheme.colors(this)
        val accent = ColorStateList.valueOf(c.accent)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(24))
        }
        fun label(text: CharSequence, top: Int = 16, small: Boolean = false) = TextView(this).apply {
            this.text = text
            setTextColor(if (small) c.textSecondary else c.text)
            textSize = if (small) 13f else 15f
            column.addView(this, params(top = top))
        }

        if (stars > 0) label(getString(R.string.kit_feedback_rating, stars), top = 0)
        label(getString(R.string.kit_feedback_kind_label), top = if (stars > 0) 12 else 0)
        kinds = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            id = ID_KINDS
            FeedbackKind.entries.forEach { kind ->
                addView(RadioButton(this@FeedbackActivity).apply {
                    id = kindId(kind)
                    text = getString(kindLabel(kind))
                    setTextColor(c.text)
                    buttonTintList = accent
                    setPadding(paddingLeft, 0, dp(12), 0)
                })
            }
            check(kindId(startKind))
            setOnCheckedChangeListener { _, _ -> message.hint = getString(kindHint(kind())) }
        }
        column.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(kinds) }, params(top = 4))

        message = android.widget.EditText(this).apply {
            id = ID_MESSAGE
            hint = getString(kindHint(startKind))
            minLines = 5
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setTextColor(c.text)
            setHintTextColor(c.textSecondary)
            background = box(c)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) = refreshSend()
            })
        }
        column.addView(message, params(top = 12))

        if (feedback.asksForContact) {
            contact = android.widget.EditText(this).apply {
                id = ID_CONTACT
                hint = getString(R.string.kit_feedback_contact_hint)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                setTextColor(c.text)
                setHintTextColor(c.textSecondary)
                background = box(c)
                setPadding(dp(12), dp(12), dp(12), dp(12))
            }
            column.addView(contact, params(top = 12))
        }

        shotView = ImageView(this).apply {
            adjustViewBounds = true
            maxHeight = dp(160)
            scaleType = ImageView.ScaleType.FIT_START
            visibility = View.GONE
        }
        shotButton = Button(this, null, android.R.attr.borderlessButtonStyle).apply {
            setTextColor(c.accent)
            isAllCaps = false
            setOnClickListener { if (screenshot == null) pickScreenshot() else setScreenshot(null) }
        }
        column.addView(shotView, params(top = 12))
        // Its own width, at the start like the text around it (a full-width button centres its label)
        column.addView(shotButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })

        details = CheckBox(this).apply {
            id = ID_DETAILS
            text = getString(R.string.kit_feedback_details)
            setTextColor(c.text)
            buttonTintList = accent
            isChecked = true
            setOnCheckedChangeListener { _, _ -> refreshProblemNote() }
        }
        column.addView(details, params(top = 12))
        label(getString(R.string.kit_feedback_details_help), top = 0, small = true)
        TextView(this).apply {
            text = getString(R.string.kit_feedback_details_see)
            setTextColor(c.accent)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(10), 0, dp(10))
            isFocusable = true
            setOnClickListener { showPreview() }
            column.addView(this, params(top = 4))
        }
        problemNote = label("", top = 4, small = true).apply { visibility = View.GONE }
        if (feedback.send is FeedbackSend.GitHub) label(getString(R.string.kit_feedback_github_note), top = 8, small = true)

        sendButton = Button(this).apply {
            text = getString(R.string.kit_feedback_send)
            isAllCaps = false
            setTextColor(KitColors.onColor(c.accent))
            backgroundTintList = accent
            setOnClickListener { send() }
        }
        column.addView(sendButton, params(top = 20))

        KitScreen.setContent(this, getString(R.string.kit_feedback_title), ScrollView(this).apply { addView(column) })
        setScreenshot(screenshot)
        refreshSend()
        scope.launch {
            lastProblem = feedback.lastProblem()
            refreshProblemNote()
            refreshSend()
        }
    }

    private var lastProblem: AppProblem? = null

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_TICKET, ticket)
        screenshot?.let { outState.putString(STATE_SHOT, it.path) }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun kind(): FeedbackKind = FeedbackKind.entries.firstOrNull { kindId(it) == kinds.checkedRadioButtonId } ?: FeedbackKind.BUG

    private fun draft() = FeedbackDraft(
        ticket = ticket,
        kind = kind(),
        message = message.text.toString(),
        stars = stars,
        contact = contact?.text?.toString().orEmpty(),
        includeDetails = details.isChecked,
        screenshot = screenshot,
    )

    /** Send needs a message, or at least a crash report to carry. */
    private fun refreshSend() {
        if (!::sendButton.isInitialized) return
        val ready = message.text.isNotBlank() || (details.isChecked && lastProblem != null)
        sendButton.isEnabled = ready && !sending
        sendButton.alpha = if (sendButton.isEnabled) 1f else 0.5f
        sendButton.text = getString(if (sending) R.string.kit_feedback_sending else R.string.kit_feedback_send)
    }

    private fun refreshProblemNote() {
        val p = lastProblem
        problemNote.visibility = if (p != null && details.isChecked) View.VISIBLE else View.GONE
        if (p != null) problemNote.text = getString(R.string.kit_feedback_problem_included, Feedback.problemTime(this, p))
        refreshSend()
    }

    private fun setScreenshot(file: File?) {
        screenshot = file
        if (file == null) {
            shotView.setImageDrawable(null)
            shotView.visibility = View.GONE
            shotButton.text = getString(R.string.kit_feedback_screenshot)
        } else {
            shotView.setImageBitmap(BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = 4 }))
            shotView.visibility = View.VISIBLE
            shotButton.text = getString(R.string.kit_feedback_screenshot_remove)
        }
    }

    private fun pickScreenshot() {
        // The photo picker where there is one: no storage permission either way
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*")
        } else {
            Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
        }
        runCatching { @Suppress("DEPRECATION") startActivityForResult(intent, REQUEST_SHOT) }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (requestCode != REQUEST_SHOT || resultCode != RESULT_OK || uri == null) return
        scope.launch { feedback.importScreenshot(uri)?.let(::setScreenshot) }
    }

    private fun showPreview() {
        scope.launch {
            val text = feedback.report(draft())
            val c = KitTheme.colors(this@FeedbackActivity)
            val body = TextView(this@FeedbackActivity).apply {
                this.text = text
                typeface = Typeface.MONOSPACE
                textSize = 11f
                setTextColor(c.text)
                setTextIsSelectable(true)
                setPadding(dp(24), dp(8), dp(24), dp(8))
            }
            KitTheme.show(
                KitTheme.dialog(this@FeedbackActivity)
                    .setTitle(R.string.kit_feedback_preview_title)
                    .setView(ScrollView(this@FeedbackActivity).apply { addView(body) })
                    .setPositiveButton(R.string.kit_ok, null),
            )
        }
    }

    private fun send() {
        if (sending) return
        sending = true
        refreshSend()
        scope.launch {
            val result = feedback.send(this@FeedbackActivity, draft())
            sending = false
            refreshSend()
            when (result) {
                FeedbackResult.OPENED -> finish()
                FeedbackResult.SENT -> {
                    Toast.makeText(this@FeedbackActivity, R.string.kit_feedback_sent, Toast.LENGTH_LONG).show()
                    finish()
                }
                FeedbackResult.FAILED -> Toast.makeText(this@FeedbackActivity, R.string.kit_feedback_failed, Toast.LENGTH_LONG).show()
                FeedbackResult.NO_APP -> {
                    val address = (feedback.send as? FeedbackSend.Email)?.addressFor(feedback.appKey)
                    KitTheme.show(
                        KitTheme.dialog(this@FeedbackActivity)
                            .setMessage(if (address != null) getString(R.string.kit_feedback_no_mail_app, address) else getString(R.string.kit_feedback_no_browser))
                            .setPositiveButton(R.string.kit_ok, null),
                    )
                }
            }
        }
    }

    private fun box(c: KitColors) = GradientDrawable().apply {
        setColor(c.surface)
        cornerRadius = dp(12).toFloat()
    }

    private fun params(top: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(top) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_KIND = "kind"
        const val EXTRA_STARS = "stars"
        private const val STATE_TICKET = "ticket"
        private const val STATE_SHOT = "screenshot"
        private const val REQUEST_SHOT = 7301
        private val ID_KINDS = View.generateViewId()
        private val ID_MESSAGE = View.generateViewId()
        private val ID_CONTACT = View.generateViewId()
        private val ID_DETAILS = View.generateViewId()
        private val KIND_IDS = FeedbackKind.entries.associateWith { View.generateViewId() }

        private fun kindId(kind: FeedbackKind) = KIND_IDS.getValue(kind)

        /** "Problem", "Idea", "Question", "Other": the words on screen. */
        @JvmStatic
        fun kindLabel(kind: FeedbackKind): Int = when (kind) {
            FeedbackKind.BUG -> R.string.kit_feedback_kind_bug
            FeedbackKind.IDEA -> R.string.kit_feedback_kind_idea
            FeedbackKind.QUESTION -> R.string.kit_feedback_kind_question
            FeedbackKind.OTHER -> R.string.kit_feedback_kind_other
        }

        /** The message box's hint for [kind]. */
        @JvmStatic
        fun kindHint(kind: FeedbackKind): Int = when (kind) {
            FeedbackKind.BUG -> R.string.kit_feedback_hint_bug
            FeedbackKind.IDEA -> R.string.kit_feedback_hint_idea
            FeedbackKind.QUESTION -> R.string.kit_feedback_hint_question
            FeedbackKind.OTHER -> R.string.kit_feedback_hint_other
        }
    }
}
