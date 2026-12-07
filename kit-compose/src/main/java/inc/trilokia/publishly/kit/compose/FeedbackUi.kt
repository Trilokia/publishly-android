package inc.trilokia.publishly.kit.compose

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import inc.trilokia.publishly.kit.R
import inc.trilokia.publishly.kit.feedback.AppProblem
import inc.trilokia.publishly.kit.feedback.Feedback
import inc.trilokia.publishly.kit.feedback.FeedbackActivity
import inc.trilokia.publishly.kit.feedback.FeedbackDraft
import inc.trilokia.publishly.kit.feedback.FeedbackKind
import inc.trilokia.publishly.kit.feedback.FeedbackResult
import inc.trilokia.publishly.kit.feedback.FeedbackSend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The feedback form's state and actions, for drawing the form yourself ([FeedbackScreen] draws
 * the kit's own). Make one with [rememberFeedbackState]. The kit keeps the logic: the ticket, the
 * report, the screenshot copy, the last crash, and sending the [Feedback] way.
 */
@Stable
class FeedbackState internal constructor(
    val feedback: Feedback,
    private val context: Context,
    private val scope: CoroutineScope,
    /** The rating that led here (1 to 5), 0 for none. */
    val stars: Int,
    val ticket: String,
    private val kindState: MutableState<String>,
    private val messageState: MutableState<String>,
    private val contactState: MutableState<String>,
    private val detailsState: MutableState<Boolean>,
    private val shotState: MutableState<String?>,
) {
    var kind: FeedbackKind
        get() = runCatching { FeedbackKind.valueOf(kindState.value) }.getOrDefault(FeedbackKind.BUG)
        set(value) {
            kindState.value = value.name
        }
    var message: String by messageState
    var contact: String by contactState
    var includeDetails: Boolean by detailsState

    /** The attached picture, already shrunk, or null. */
    val screenshot: File? get() = shotState.value?.let(::File)?.takeIf { it.exists() }

    /** True while [send] runs. */
    var sending by mutableStateOf(false)
        private set

    /** The last send's result while it needs showing: [FeedbackResult.FAILED] or [FeedbackResult.NO_APP]. */
    var problemResult by mutableStateOf<FeedbackResult?>(null)

    /** The crash or freeze the report will carry, read once when the form opens. */
    var lastProblem by mutableStateOf<AppProblem?>(null)
        internal set

    /** True when the form should ask for the user's email (only a webhook has no other way to reply). */
    val asksForContact: Boolean get() = feedback.asksForContact

    /** True for GitHub: the form says the issue is public and leaves the logs out. */
    val isPublic: Boolean get() = feedback.send is FeedbackSend.GitHub

    /** Send needs a message, or at least a crash report to carry. */
    val canSend: Boolean get() = !sending && (message.isNotBlank() || (includeDetails && lastProblem != null))

    /** "Problem", "Idea", … for [k]. */
    fun kindLabel(k: FeedbackKind): String = context.getString(FeedbackActivity.kindLabel(k))

    /** The message box's hint for the chosen [kind]. */
    val hint: String get() = context.getString(FeedbackActivity.kindHint(kind))

    /** "The report of the app's last crash (Dec 7, 2:02 PM) is included.", or null. */
    val problemNote: String?
        get() = lastProblem?.takeIf { includeDetails }?.let { context.getString(R.string.kit_feedback_problem_included, Feedback.problemTime(context, it)) }

    /** Where an email-less phone should write instead, for [FeedbackResult.NO_APP]. */
    val noAppMessage: String
        get() = (feedback.send as? FeedbackSend.Email)?.addressFor(feedback.appKey)
            ?.let { context.getString(R.string.kit_feedback_no_mail_app, it) }
            ?: context.getString(R.string.kit_feedback_no_browser)

    /** The message as it stands. */
    fun draft() = FeedbackDraft(ticket, kind, message, stars, contact, includeDetails, screenshot)

    /** The exact text that is attached or posted: for "See what's sent". */
    suspend fun preview(): String = feedback.report(draft())

    /** Copies the picked picture [uri] in (shrunk) and attaches it. */
    fun attach(uri: Uri) {
        scope.launch { feedback.importScreenshot(uri)?.let { shotState.value = it.path } }
    }

    fun removeScreenshot() {
        shotState.value = null
    }

    /** Sends; [onDone] gets [FeedbackResult.OPENED] or [FeedbackResult.SENT]. The other results stay in [problemResult] for the form to show. */
    fun send(onDone: (FeedbackResult) -> Unit) {
        if (!canSend) return
        sending = true
        scope.launch {
            val result = feedback.send(context, draft())
            sending = false
            if (result == FeedbackResult.OPENED || result == FeedbackResult.SENT) onDone(result) else problemResult = result
        }
    }
}

/** The [FeedbackState] of a form for [feedback], starting on [kind] and showing [stars] when the review prompt led here. Survives rotation. */
@Composable
fun rememberFeedbackState(feedback: Feedback, kind: FeedbackKind = FeedbackKind.BUG, stars: Int = 0): FeedbackState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ticket = rememberSaveable(feedback) { feedback.newTicket() }
    val kindState = rememberSaveable(feedback) { mutableStateOf(kind.name) }
    val message = rememberSaveable(feedback) { mutableStateOf("") }
    val contact = rememberSaveable(feedback) { mutableStateOf("") }
    val details = rememberSaveable(feedback) { mutableStateOf(true) }
    val shot = rememberSaveable(feedback) { mutableStateOf<String?>(null) }
    val state = remember(feedback, context, scope) {
        FeedbackState(feedback, context, scope, stars, ticket, kindState, message, contact, details, shot)
    }
    LaunchedEffect(state) { state.lastProblem = feedback.lastProblem() }
    return state
}

/**
 * The feedback form for Compose apps: what it's about, the message, a screenshot from the photo
 * picker (no permission), "Include technical details" with "See what's sent", and Send. Only the
 * content: put it in your own screen with your own top bar ("Send feedback" is
 * `stringResource(R.string.kit_feedback_title)`). [onDone] runs once the mail app (or the browser)
 * has opened, or the webhook took it: close the screen there. Failures stay on the form.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackScreen(
    feedback: Feedback,
    modifier: Modifier = Modifier,
    kind: FeedbackKind = FeedbackKind.BUG,
    stars: Int = 0,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    state: FeedbackState = rememberFeedbackState(feedback, kind, stars),
    onDone: (FeedbackResult) -> Unit,
) {
    val s = state
    var preview by remember { mutableStateOf<String?>(null) }
    var previewOpen by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(s::attach) }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (s.stars > 0) Text(stringResource(R.string.kit_feedback_rating, s.stars), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.kit_feedback_kind_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FeedbackKind.entries.forEach { k ->
                FilterChip(selected = s.kind == k, onClick = { s.kind = k }, label = { Text(s.kindLabel(k)) })
            }
        }
        OutlinedTextField(
            value = s.message,
            onValueChange = { s.message = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(s.hint) },
            minLines = 5,
        )
        if (s.asksForContact) {
            OutlinedTextField(
                value = s.contact,
                onValueChange = { s.contact = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.kit_feedback_contact_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
        }
        val shot = s.screenshot
        if (shot != null) {
            val bitmap by produceState<ImageBitmap?>(null, shot) {
                value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(shot.path, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap() }
            }
            bitmap?.let {
                Image(it, contentDescription = null, contentScale = ContentScale.Fit, alignment = Alignment.CenterStart, modifier = Modifier.heightIn(max = 160.dp).clip(RoundedCornerShape(8.dp)))
            }
            TextButton(onClick = s::removeScreenshot) { Text(stringResource(R.string.kit_feedback_screenshot_remove)) }
        } else {
            TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Text(stringResource(R.string.kit_feedback_screenshot))
            }
        }
        Column {
            Row(Modifier.fillMaxWidth().clickable { s.includeDetails = !s.includeDetails }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = s.includeDetails, onCheckedChange = { s.includeDetails = it })
                Text(stringResource(R.string.kit_feedback_details), style = MaterialTheme.typography.bodyLarge)
            }
            Text(
                stringResource(R.string.kit_feedback_details_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 48.dp),
            )
            TextButton(onClick = { previewOpen = true }, modifier = Modifier.padding(start = 36.dp)) {
                Text(stringResource(R.string.kit_feedback_details_see))
            }
        }
        s.problemNote?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (s.isPublic) Text(stringResource(R.string.kit_feedback_github_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (s.problemResult == FeedbackResult.FAILED) Text(stringResource(R.string.kit_feedback_failed), color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.padding(top = 4.dp))
        Button(onClick = { s.send(onDone) }, enabled = s.canSend, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (s.sending) R.string.kit_feedback_sending else R.string.kit_feedback_send))
        }
    }

    if (previewOpen) {
        LaunchedEffect(Unit) { preview = s.preview() }
        AlertDialog(
            onDismissRequest = { previewOpen = false },
            title = { Text(stringResource(R.string.kit_feedback_preview_title)) },
            text = {
                Text(
                    preview ?: "…",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = { TextButton(onClick = { previewOpen = false }) { Text(stringResource(R.string.kit_ok)) } },
        )
    }
    if (s.problemResult == FeedbackResult.NO_APP) {
        AlertDialog(
            onDismissRequest = { s.problemResult = null },
            text = { Text(s.noAppMessage) },
            confirmButton = { TextButton(onClick = { s.problemResult = null }) { Text(stringResource(R.string.kit_ok)) } },
        )
    }
}

/**
 * On the start after a crash or a freeze: "Sorry, the app closed unexpectedly", with "Send report"
 * and "Not now". Asks once per problem. Put it next to your other prompts; it draws nothing
 * otherwise. [onReport] opens your feedback screen ([FeedbackScreen]); by default the kit's View screen.
 */
@Composable
fun CrashReportPrompt(
    feedback: Feedback,
    style: PromptStyle = PromptDefaults.style(),
    onReport: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var title by rememberSaveable(feedback) { mutableStateOf<String?>(null) }
    var checked by rememberSaveable(feedback) { mutableStateOf(false) }
    LaunchedEffect(feedback) {
        if (checked) return@LaunchedEffect
        checked = true
        val problem = feedback.pendingProblem() ?: return@LaunchedEffect
        // Asked: a "Not now", a rotation or a swipe away all count
        feedback.dismissProblem()
        title = Feedback.problemTitle(context, problem)
    }
    val shown = title ?: return
    AlertDialog(
        onDismissRequest = { title = null },
        title = { Text(shown, style = style.title) },
        text = { Text(stringResource(R.string.kit_feedback_crash_message), style = style.body) },
        confirmButton = {
            PromptTextButton(style, onClick = {
                title = null
                onReport?.invoke() ?: feedback.open(context, FeedbackKind.BUG)
            }) { Text(stringResource(R.string.kit_feedback_crash_report)) }
        },
        dismissButton = { PromptTextButton(style, onClick = { title = null }) { Text(stringResource(R.string.kit_not_now)) } },
        containerColor = style.containerColor,
        titleContentColor = style.titleColor,
        textContentColor = style.bodyColor,
        shape = style.shape,
        tonalElevation = style.tonalElevation,
    )
}
