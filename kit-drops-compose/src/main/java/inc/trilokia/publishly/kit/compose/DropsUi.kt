package inc.trilokia.publishly.kit.compose

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import inc.trilokia.publishly.kit.drops.DropNow
import inc.trilokia.publishly.kit.drops.DropState
import inc.trilokia.publishly.kit.drops.DropText
import inc.trilokia.publishly.kit.drops.Drops
import inc.trilokia.publishly.kit.drops.R

/** How the drops are drawn. Start from [DropDefaults.style] and change only what you want. */
@Immutable
class DropStyle(
    /** The card. */
    val containerColor: Color,
    val contentColor: Color,
    /** The line under the name. */
    val lineColor: Color,
    /** The button, the bell, and the timer while a drop is live. */
    val accentColor: Color,
    val onAccentColor: Color,
    val shape: Shape,
    val title: TextStyle,
    val line: TextStyle,
    /** The top-bar timer before the start. */
    val chipColor: Color,
    val onChipColor: Color,
    val chipText: TextStyle,
    val sheetColor: Color,
    val onSheetColor: Color,
    val sheetShape: Shape,
    val sheetTitle: TextStyle,
    val sheetText: TextStyle,
)

object DropDefaults {
    /** Everything from the app's MaterialTheme. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun style(
        containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor: Color = contentColorFor(containerColor),
        lineColor: Color = contentColor.copy(alpha = 0.8f),
        accentColor: Color = MaterialTheme.colorScheme.primary,
        onAccentColor: Color = contentColorFor(accentColor),
        shape: Shape = RoundedCornerShape(20.dp),
        title: TextStyle = MaterialTheme.typography.titleMedium,
        line: TextStyle = MaterialTheme.typography.bodyMedium,
        chipColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        onChipColor: Color = contentColorFor(chipColor),
        chipText: TextStyle = MaterialTheme.typography.labelLarge,
        sheetColor: Color = BottomSheetDefaults.ContainerColor,
        onSheetColor: Color = MaterialTheme.colorScheme.onSurface,
        sheetShape: Shape = BottomSheetDefaults.ExpandedShape,
        sheetTitle: TextStyle = MaterialTheme.typography.titleLarge,
        sheetText: TextStyle = MaterialTheme.typography.bodyLarge,
    ): DropStyle = DropStyle(
        containerColor, contentColor, lineColor, accentColor, onAccentColor, shape, title, line, chipColor, onChipColor, chipText,
        sheetColor, onSheetColor, sheetShape, sheetTitle, sheetText,
    )
}

/**
 * The drop of this moment for a part drawn by you (the `content` lambdas): [now] is where it stands,
 * [text] every word about it, and the functions are what the kit's own buttons do.
 */
@Stable
class DropPart internal constructor(
    val now: DropNow,
    val text: DropText,
    private val drops: Drops,
    private val context: Context,
    private val open: () -> Unit,
    private val close: () -> Unit,
) {
    /** The main button, [DropText.button] on the card: joins, claims, or opens the sheet when the code comes inside the app. */
    fun press() = if (now.opensSheet) open() else act()

    /** The main button in the sheet, [DropText.sheetButton]: like [press], but gets the code or redeems it at once. */
    fun act() = drops.act(context, now)

    /** The bell, for [DropNow.canRemind]. Asks for the notification permission when it is needed. */
    fun toggleReminder() = drops.toggleReminder(context, now)

    fun openSheet() = open()
    fun closeSheet() = close()

    /** Copies [DropNow.code]. */
    fun copyCode() {
        now.code?.let { drops.copyCode(context, it) }
    }

    /** Hides this drop on this phone for good, with its code: ask first when there is one. */
    fun hide() = drops.hide(now.drop)

    fun turnOffAlerts() = drops.turnOffAlerts()
}

/**
 * The drop as one compact card: its name, a countdown or the codes left, a bell and one button.
 * Draws nothing while there is no drop. A tap opens the sheet with the steps, which this card brings
 * along. [content] draws the card your way instead; the sheet stays the kit's, unless your card
 * never calls [DropPart.openSheet].
 */
@Composable
fun DropCard(drops: Drops, modifier: Modifier = Modifier, style: DropStyle = DropDefaults.style(), content: (@Composable (DropPart) -> Unit)? = null) {
    val part = rememberPart(drops, style) ?: return
    if (content != null) content(part) else DropCardContent(part, modifier, style)
}

/**
 * A small timer for the top bar (a TopAppBar's `actions`) while a drop is coming or live; nothing
 * otherwise. A tap opens the sheet.
 */
@Composable
fun DropChip(drops: Drops, modifier: Modifier = Modifier, style: DropStyle = DropDefaults.style(), content: (@Composable (DropPart) -> Unit)? = null) {
    val part = rememberPart(drops, style) ?: return
    if (!part.now.inTopBar) return
    if (content != null) {
        content(part)
        return
    }
    val live = part.now.state == DropState.LIVE
    val label = "${part.text.title}, ${part.text.line}"
    Surface(
        onClick = part::openSheet,
        modifier = modifier.semantics { contentDescription = label },
        shape = CircleShape,
        color = if (live) style.accentColor else style.chipColor,
        contentColor = if (live) style.onAccentColor else style.onChipColor,
    ) {
        Text(
            part.text.chip,
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = style.chipText.copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
        )
    }
}

/**
 * Brings the sheet up by itself, once per live drop. Put it where the app is quiet, after your other
 * prompts: `if (updatesSettled) DropSheet(drops)`. The sheet of a tap on [DropCard] or [DropChip]
 * needs none of this. [content] draws the sheet your way (wrap it in your own dialog or sheet); the
 * kit calls it while the sheet is up.
 */
@Composable
fun DropSheet(drops: Drops, style: DropStyle = DropDefaults.style(), content: (@Composable (DropPart) -> Unit)? = null) {
    val shown by drops.state.collectAsStateWithLifecycle()
    // By id, so a sheet that is up stays with its drop when the phone turns
    var upFor by rememberSaveable { mutableStateOf<String?>(null) }
    val due = drops.sheetDue(shown)
    LaunchedEffect(shown?.drop?.id, due) {
        if (due) upFor = shown?.drop?.id
    }
    val now = shown ?: return
    if (upFor != now.drop.id) return
    val context = LocalContext.current
    val part = DropPart(now, rememberText(now), drops, context, open = {}, close = { upFor = null })
    LaunchedEffect(now.drop.id, now.state) { drops.markSheetShown(now) }
    if (content != null) content(part) else DropSheetContent(part, style)
}

/**
 * Two rows for your Settings screen: "Code drop alerts" on or off, and "I have a code", which opens
 * Google Play's redeem page. Nothing while drops aren't for this user (`enabled`). [content] draws
 * them your way.
 */
@Composable
fun DropSettings(drops: Drops, modifier: Modifier = Modifier, content: (@Composable (DropSettingsState) -> Unit)? = null) {
    val s = rememberDropSettingsState(drops)
    if (!s.visible) return
    if (content != null) {
        content(s)
        return
    }
    val colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    Column(modifier) {
        ListItem(
            modifier = Modifier.toggleable(value = s.alertsOn, role = Role.Switch, onValueChange = s::setAlerts),
            headlineContent = { Text(stringResource(R.string.kit_drops_alerts)) },
            supportingContent = { Text(stringResource(R.string.kit_drops_alerts_help)) },
            trailingContent = { Switch(checked = s.alertsOn, onCheckedChange = null) },
            colors = colors,
        )
        ListItem(
            modifier = Modifier.clickable(role = Role.Button, onClick = s::redeem),
            headlineContent = { Text(stringResource(R.string.kit_drops_have_code)) },
            supportingContent = { Text(stringResource(R.string.kit_drops_have_code_help)) },
            colors = colors,
        )
    }
}

/** What [DropSettings] shows, for rows of your own. */
@Stable
class DropSettingsState internal constructor(
    /** Drops are for this user: Pro isn't unlocked, or whatever your `enabled` says. */
    val visible: Boolean,
    val alertsOn: Boolean,
    private val set: (Boolean) -> Unit,
    private val open: () -> Unit,
) {
    fun setAlerts(on: Boolean) = set(on)

    /** "I have a code": Google Play's redeem page. */
    fun redeem() = open()
}

@Composable
fun rememberDropSettingsState(drops: Drops): DropSettingsState {
    val context = LocalContext.current
    val shown by drops.state.collectAsStateWithLifecycle()
    var turned by remember { mutableIntStateOf(0) }
    // Read again after a tap here, and when the sheet's "Turn off alerts" took the drop away
    val on = remember(drops, turned, shown == null) { drops.alertsOn }
    return DropSettingsState(
        visible = drops.isEnabled(),
        alertsOn = on,
        set = {
            drops.alertsOn = it
            turned++
        },
        open = { drops.openRedeem(context) },
    )
}

// ---- the kit's own look

/** The drop with its words, and the sheet a tap opens. Null while there is no drop. */
@Composable
private fun rememberPart(drops: Drops, style: DropStyle): DropPart? {
    val shown by drops.state.collectAsStateWithLifecycle()
    // The drop whose sheet is open, not a yes or no: when it is hidden or over, the next one doesn't open in its place
    var openFor by rememberSaveable { mutableStateOf<String?>(null) }
    val now = shown ?: return null
    val part = DropPart(now, rememberText(now), drops, LocalContext.current, open = { openFor = now.drop.id }, close = { openFor = null })
    if (openFor == now.drop.id) {
        LaunchedEffect(now.drop.id, now.state) { drops.markSheetShown(now) }
        DropSheetContent(part, style)
    }
    return part
}

@Composable
private fun rememberText(now: DropNow): DropText {
    val context = LocalContext.current
    // The configuration, so the words follow a change of language
    return remember(now, LocalConfiguration.current) { DropText(context, now) }
}

@Composable
private fun DropCardContent(part: DropPart, modifier: Modifier, style: DropStyle) {
    Surface(
        onClick = part::openSheet,
        modifier = modifier.fillMaxWidth(),
        shape = style.shape,
        color = style.containerColor,
        contentColor = style.contentColor,
    ) {
        // Beside the button the words get too narrow at a large font size, so the button goes under them
        if (LocalDensity.current.fontScale > 1.3f) {
            Column(Modifier.padding(16.dp)) {
                DropWords(part, Modifier.fillMaxWidth(), style)
                Row(Modifier.align(Alignment.End).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { DropButtons(part, style) }
            }
        } else {
            Row(
                Modifier.heightIn(min = 72.dp).padding(start = 16.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DropWords(part, Modifier.weight(1f), style)
                Spacer(Modifier.width(4.dp))
                DropButtons(part, style)
            }
        }
    }
}

@Composable
private fun DropWords(part: DropPart, modifier: Modifier, style: DropStyle) {
    Column(modifier) {
        Text(part.text.title, style = style.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
        // Digits of one width, so the line doesn't shake each second
        Text(part.text.line, style = style.line.copy(fontFeatureSettings = "tnum"), color = style.lineColor)
    }
}

@Composable
private fun DropButtons(part: DropPart, style: DropStyle) {
    if (part.now.canRemind) {
        val on = part.now.reminding
        IconToggleButton(
            checked = on,
            onCheckedChange = { part.toggleReminder() },
            colors = IconButtonDefaults.iconToggleButtonColors(contentColor = style.contentColor, checkedContentColor = style.accentColor),
        ) {
            Icon(
                painterResource(if (on) R.drawable.kit_drops_bell_on else R.drawable.kit_drops_bell),
                contentDescription = stringResource(if (on) R.string.kit_drops_remind_on else R.string.kit_drops_remind),
            )
        }
        Spacer(Modifier.width(4.dp))
    }
    part.text.button?.let { label ->
        Button(
            onClick = part::press,
            colors = ButtonDefaults.buttonColors(containerColor = style.accentColor, contentColor = style.onAccentColor),
        ) { Text(label, maxLines = 1) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropSheetContent(part: DropPart, style: DropStyle) {
    var askToHide by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = part::closeSheet,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = style.sheetColor,
        contentColor = style.onSheetColor,
        shape = style.sheetShape,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 16.dp)) {
            val soft = style.onSheetColor.copy(alpha = 0.75f)
            Text(part.text.title, style = style.sheetTitle)
            Text(part.text.line, Modifier.padding(top = 2.dp), style = style.line.copy(fontFeatureSettings = "tnum"), color = soft)
            part.text.detail?.let { Text(it, style = style.line.copy(fontFeatureSettings = "tnum"), color = soft) }
            part.now.code?.let { code -> CodeBox(code, part, style) }
            if (part.text.steps.isNotEmpty()) {
                Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    part.text.steps.forEachIndexed { i, step ->
                        Row {
                            Text("${i + 1}.", Modifier.width(24.dp), style = style.sheetText)
                            Text(step, style = style.sheetText)
                        }
                    }
                }
            }
            part.text.problem?.let { Text(it, Modifier.padding(top = 12.dp), style = style.line, color = MaterialTheme.colorScheme.error) }
            part.text.sheetButton?.let { label ->
                Button(
                    onClick = part::act,
                    enabled = !part.now.claiming,
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = style.accentColor, contentColor = style.onAccentColor),
                ) { Text(label, textAlign = TextAlign.Center) }
            }
            val quiet = ButtonDefaults.textButtonColors(contentColor = style.accentColor)
            TextButton(
                onClick = { if (part.now.code != null) askToHide = true else part.hide() },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = quiet,
            ) { Text(stringResource(R.string.kit_drops_hide)) }
            TextButton(onClick = part::turnOffAlerts, modifier = Modifier.fillMaxWidth(), colors = quiet) { Text(stringResource(R.string.kit_drops_turn_off)) }
        }
    }
    if (askToHide) {
        AlertDialog(
            onDismissRequest = { askToHide = false },
            title = { Text(stringResource(R.string.kit_drops_hide_code_title)) },
            text = { Text(stringResource(R.string.kit_drops_hide_code)) },
            confirmButton = {
                TextButton(onClick = {
                    askToHide = false
                    part.hide()
                }) { Text(stringResource(R.string.kit_drops_hide_yes)) }
            },
            dismissButton = { TextButton(onClick = { askToHide = false }) { Text(stringResource(R.string.kit_drops_cancel)) } },
        )
    }
}

@Composable
private fun CodeBox(code: String, part: DropPart, style: DropStyle) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        contentColor = style.onSheetColor,
        border = BorderStroke(2.dp, style.accentColor),
    ) {
        Column(Modifier.padding(start = 12.dp, top = 14.dp, end = 12.dp, bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            SelectionContainer {
                Text(
                    code,
                    style = style.sheetTitle.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
                    textAlign = TextAlign.Center,
                )
            }
            TextButton(onClick = part::copyCode, colors = ButtonDefaults.textButtonColors(contentColor = style.accentColor)) {
                Text(stringResource(R.string.kit_drops_copy))
            }
        }
    }
}
