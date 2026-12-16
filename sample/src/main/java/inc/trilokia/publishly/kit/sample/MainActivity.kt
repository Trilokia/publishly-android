package inc.trilokia.publishly.kit.sample

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material3.IconButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.TextAutoSize
import inc.trilokia.publishly.kit.compose.CrashReportPrompt
import inc.trilokia.publishly.kit.compose.FeaturedPromoDialog
import inc.trilokia.publishly.kit.compose.FeedbackScreen
import inc.trilokia.publishly.kit.compose.MoreAppsLayout
import inc.trilokia.publishly.kit.compose.MoreAppsList
import inc.trilokia.publishly.kit.compose.MoreAppsRow
import inc.trilokia.publishly.kit.compose.OpenSourceLayout
import inc.trilokia.publishly.kit.compose.OpenSourceScreen
import inc.trilokia.publishly.kit.compose.Presentation
import inc.trilokia.publishly.kit.compose.ReviewPrompt
import inc.trilokia.publishly.kit.compose.UpdateFlow
import inc.trilokia.publishly.kit.compose.UpdatePrompt
import inc.trilokia.publishly.kit.compose.UpdateReadyBar
import inc.trilokia.publishly.kit.compose.WhatsNewDialog
import inc.trilokia.publishly.kit.compose.WhatsNewList
import inc.trilokia.publishly.kit.feedback.Feedback
import inc.trilokia.publishly.kit.feedback.FeedbackResult
import inc.trilokia.publishly.kit.oss.OpenSource
import inc.trilokia.publishly.kit.promo.AppPromos
import inc.trilokia.publishly.kit.review.ReviewAsk
import inc.trilokia.publishly.kit.update.UpdateInfo
import inc.trilokia.publishly.kit.update.Updates
import inc.trilokia.publishly.kit.whatsnew.WhatsNew
import inc.trilokia.publishly.kit.whatsnew.WhatsNewSource
import kotlinx.coroutines.launch

/**
 * Every feature of the library in one Material You app, laid out the Now in Android way: a top
 * app bar, bottom navigation between Home, More apps, What's new and Licences, and grouped list
 * rows on Home for the actions.
 */
class MainActivity : ComponentActivity() {
    private lateinit var updates: Updates

    private enum class Tab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
        HOME("Home", Icons.Outlined.Home, Icons.Filled.Home),
        APPS("More apps", Icons.Outlined.Apps, Icons.Filled.Apps),
        NEWS("What's new", Icons.Outlined.NewReleases, Icons.Filled.NewReleases),
        LICENCES("Licences", Icons.Outlined.Description, Icons.Filled.Description),
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // The whole update flow: Play first, the JSON file when Play can't answer. Built here because
        // it registers an activity-result launcher, which must happen before onStart. The sample
        // has no server, so it ships a sample update.json in assets/ (it offers 1.2 to this 1.1 build, so the
        // dialog shows); a real app passes jsonUrl = "https://your-site/update.json"
        updates = Updates(this, jsonUrl = null, bundledJson = asset("update.json"))

        // Built in SampleApp, so it catches crashes from the start
        val feedback = (application as SampleApp).feedback
        // Always due, so the prompt shows on every tap (a real app keeps the defaults)
        // Low ratings (1 to 3 stars) open the feedback form instead of Play
        val reviewAsk = ReviewAsk(
            this, minEvents = 1, minAgeMs = 0L, restMs = 0L, maxAsks = Int.MAX_VALUE,
            feedback = feedback,
        )
        // Your own apps: the server copy when it exists, the bundled copy until then. The bundled copy
        // (assets/promo/apps.json, the repo's promo/apps.json with the icons shipped as assets) shows
        // real icons on a new install with no network; the server feed names the web icons
        val promos = AppPromos(
            this,
            url = "https://www.trilokiainc.com/apps.json",
            bundledJson = asset("promo/apps.json"),
        )
        // "What's new": sample release notes shipped in assets/ (a real app uses WhatsNewSource.Play(packageName)
        // or a JSON file on its server), plus a public GitHub repo's commits to show that source
        val whatsNew = WhatsNew(this, WhatsNewSource.Bundled(asset("release-notes.json")))
        val whatsNewGitHub = WhatsNew(this, WhatsNewSource.GitHubCommits("mikepenz", "AboutLibraries"))
        // The "Custom look" screen's own copies, always due, so its prompts open on every tap and
        // the ones of the other screens stay closed
        val customReviewAsk = ReviewAsk(
            this, minEvents = 1, minAgeMs = 0L, restMs = 0L, maxAsks = Int.MAX_VALUE,
            feedbackEmail = "feedback@example.com",
        )
        val customPromos = AppPromos(this, url = "https://www.trilokiainc.com/apps.json", bundledJson = asset("promo/apps.json"), featuredRestMs = 0L)

        setContent {
            SampleTheme {
                var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
                var customLook by rememberSaveable { mutableStateOf(false) }
                var feedbackOpen by rememberSaveable { mutableStateOf(false) }
                var dropsOpen by rememberSaveable { mutableStateOf(false) }
                BackHandler(enabled = tab != Tab.HOME) { tab = Tab.HOME }
                // Steps for the feedback report: what the user did before writing in
                LaunchedEffect(tab) { feedback.log("Opened the ${tab.label} tab") }
                val scope = rememberCoroutineScope()
                val snackbarHost = remember { SnackbarHostState() }
                // Dialog, bottom sheet or snackbar, for the update and review prompts (the Home switch)
                var presentation by rememberSaveable { mutableIntStateOf(0) }
                val style = Presentation.entries[presentation]

                // Dialogs take turns: the update flow first, then the featured app
                var updatesSettled by remember { mutableStateOf(false) }
                UpdateFlow(updates, presentation = style, snackbarHostState = snackbarHost) { updatesSettled = true }
                if (updatesSettled) FeaturedPromoDialog(promos)
                // Shows once after a versionCode change (never on the first run); nothing otherwise
                WhatsNewDialog(whatsNew)
                // Our own "Enjoying the app?" prompt; shows itself after reviewAsk.requestIfDue()
                ReviewPrompt(reviewAsk, presentation = style, snackbarHostState = snackbarHost)
                // After a crash: "Sorry, the app closed unexpectedly", once, with Send report
                CrashReportPrompt(feedback, onReport = { feedbackOpen = true })
                // The update prompt again, on demand, to show the chosen style
                var forcedUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
                forcedUpdate?.let { UpdatePrompt(it, style, snackbarHostState = snackbarHost, onDismiss = { forcedUpdate = null }) }

                if (feedbackOpen) {
                    FeedbackPage(feedback, onClose = { result ->
                        feedbackOpen = false
                        if (result == FeedbackResult.SENT) scope.launch { snackbarHost.showSnackbar("Thanks! Your feedback was sent.") }
                    })
                } else if (dropsOpen) {
                    DropsScreen((application as SampleApp).drops, onBack = { dropsOpen = false })
                } else if (customLook) {
                    CustomLookScreen(updates, customReviewAsk, customPromos, whatsNew, onBack = { customLook = false })
                } else Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHost) },
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = { Text(if (tab == Tab.HOME) "Sample App" else tab.label) },
                            // Opaque, so the list doesn't show through the title when it scrolls under the bar
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                        )
                    },
                    bottomBar = {
                        Column {
                            UpdateReadyBar(updates)
                            NavigationBar {
                                Tab.entries.forEach { t ->
                                    NavigationBarItem(
                                        selected = tab == t,
                                        onClick = { tab = t },
                                        icon = { Icon(if (tab == t) t.selectedIcon else t.icon, contentDescription = null) },
                                        label = { Text(t.label) },
                                    )
                                }
                            }
                        }
                    },
                ) { padding ->
                    when (tab) {
                        Tab.HOME -> HomeScreen(
                            padding = padding,
                            promos = promos,
                            presentation = presentation,
                            onPresentation = { presentation = it },
                            onUpdatePrompt = { scope.launch { forcedUpdate = updates.json?.check() } },
                            onCheckUpdate = { updates.play.checkNow { toast("Play update: $it") } },
                            onReview = {
                                reviewAsk.recordEvent()
                                reviewAsk.requestIfDue()
                            },
                            // Forced for the demo: this version's notes (after a real update, pending() picks them)
                            onWhatsNewDialog = { scope.launch { whatsNew.showDialog(this@MainActivity, whatsNew.notes().take(1)) } },
                            onMoreAppsView = { promos.openList(this@MainActivity) },
                            onWhatsNewView = { whatsNew.openList(this@MainActivity) },
                            onLicencesView = { OpenSource.open(this@MainActivity) },
                            onCustomLook = { customLook = true },
                            onDrops = { dropsOpen = true },
                            onFeedback = { feedbackOpen = true },
                            onFeedbackView = { feedback.open(this@MainActivity) },
                            onCrash = {
                                feedback.log("Tapped Crash the app")
                                throw IllegalStateException("Sample crash from the Feedback demo")
                            },
                        )
                        Tab.APPS -> AppsTab(padding, promos)
                        Tab.NEWS -> WhatsNewScreen(padding, whatsNew, whatsNewGitHub)
                        Tab.LICENCES -> LicencesTab(padding)
                    }
                }
            }
        }
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun asset(name: String): String = assets.open(name).bufferedReader().use { it.readText() }
}

@Composable
private fun HomeScreen(
    padding: PaddingValues,
    promos: AppPromos,
    presentation: Int,
    onPresentation: (Int) -> Unit,
    onUpdatePrompt: () -> Unit,
    onCheckUpdate: () -> Unit,
    onReview: () -> Unit,
    onWhatsNewDialog: () -> Unit,
    onMoreAppsView: () -> Unit,
    onWhatsNewView: () -> Unit,
    onLicencesView: () -> Unit,
    onCustomLook: () -> Unit,
    onDrops: () -> Unit,
    onFeedback: () -> Unit,
    onFeedbackView: () -> Unit,
    onCrash: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The own-apps row: from the JSON feed, minus whatever this phone already has
        item { MoreAppsRow(promos, Modifier.fillMaxWidth()) }
        item {
            Section("Prompt style") {
                Choices(listOf("Dialog", "Sheet", "Snackbar"), presentation, onPresentation)
            }
        }
        item {
            Section("Updates and reviews") {
                ActionRow(Icons.Outlined.SystemUpdate, "Update available", "The JSON update prompt, in the style above", onUpdatePrompt)
                HorizontalDivider()
                ActionRow(Icons.Outlined.SystemUpdate, "Check Play for updates", "Play's in-app update; your JSON file when Play can't answer", onCheckUpdate)
                HorizontalDivider()
                ActionRow(Icons.Outlined.StarRate, "Rate this app", "Our prompt first, then Play's sheet or the Play listing", onReview)
            }
        }
        item {
            Section("What's new") {
                ActionRow(Icons.Outlined.NewReleases, "This version's notes", "The after-update dialog, forced for the demo", onWhatsNewDialog)
            }
        }
        item {
            Section("Code drops") {
                ActionRow(Icons.Outlined.CardGiftcard, "Code drops", "Every state: the card, the top-bar timer, the sheet, a code claimed in the app", onDrops)
            }
        }
        item {
            Section("Feedback and bug reports") {
                ActionRow(Icons.Outlined.Feedback, "Send feedback", "The Compose form: message, screenshot, technical details, the mail app", onFeedback)
                HorizontalDivider()
                ActionRow(Icons.Outlined.BugReport, "Crash the app", "Throws an exception; the next start offers to send the report", onCrash)
            }
        }
        item {
            Section("Draw it yourself") {
                ActionRow(Icons.Outlined.Brush, "Custom look", "The kit's dialogs in your style, or your own dialogs through the content slots", onCustomLook)
            }
        }
        item {
            Section("The same screens for View apps") {
                ActionRow(Icons.Outlined.Apps, "More apps", "A plain-View list in the app's colours", onMoreAppsView)
                HorizontalDivider()
                ActionRow(Icons.AutoMirrored.Outlined.ViewList, "What's new", "The plain-View list", onWhatsNewView)
                HorizontalDivider()
                ActionRow(Icons.Outlined.Description, "Open source licences", "The plain-View list", onLicencesView)
                HorizontalDivider()
                ActionRow(Icons.Outlined.Feedback, "Send feedback", "The plain-View form, the one a low rating opens", onFeedbackView)
            }
        }
    }
}

/** A titled group of rows on one tonal card, the way settings screens group their items. */
@Composable
private fun Section(title: String, rows: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            rows()
        }
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(title) },
        supportingContent = { Text(detail) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

/** A row of choices above a tab's content, for the layout switches below. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Choices(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val crowded = labels.size > 3
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        labels.forEachIndexed { i, label ->
            SegmentedButton(
                selected = selected == i,
                onClick = { onSelect(i) },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = labels.size),
                // With four choices the check mark leaves too little room ("By licence" broke in two at
                // a 1.15 font size); the fill colour still shows the choice
                icon = if (crowded) ({}) else ({ SegmentedButtonDefaults.Icon(selected == i) }),
                contentPadding = if (crowded) PaddingValues(horizontal = 6.dp) else SegmentedButtonDefaults.ContentPadding,
            ) {
                // One line always: the text shrinks a little rather than wrap
                Text(label, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = LocalTextStyle.current.fontSize))
            }
        }
    }
}

/** The More apps tab, with every MoreAppsLayout to pick from. */
@Composable
private fun AppsTab(padding: PaddingValues, promos: AppPromos) {
    var layout by rememberSaveable { mutableIntStateOf(0) }
    var showInstalled by rememberSaveable { mutableStateOf(true) }
    val layouts = MoreAppsLayout.entries
    Column(Modifier.padding(padding)) {
        Choices(layouts.map { it.name }, layout) { layout = it }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Show installed apps", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = showInstalled, onCheckedChange = { showInstalled = it })
        }
        MoreAppsList(promos, Modifier.fillMaxSize(), layout = layouts[layout], showInstalled = showInstalled)
    }
}

/** The Licences tab, with every OpenSourceLayout to pick from. */
@Composable
private fun LicencesTab(padding: PaddingValues) {
    var layout by rememberSaveable { mutableIntStateOf(0) }
    val layouts = OpenSourceLayout.entries
    Column(Modifier.padding(padding)) {
        Choices(listOf("List", "Compact", "Cards", "By licence"), layout) { layout = it }
        OpenSourceScreen(Modifier.fillMaxSize(), layout = layouts[layout])
    }
}

/** The What's new tab: this app's own notes, or a GitHub repo's commits to show that source. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhatsNewScreen(padding: PaddingValues, own: WhatsNew, gitHub: WhatsNew) {
    var source by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.padding(padding)) {
        Choices(listOf("This app", "GitHub commits"), source) { source = it }
        WhatsNewList(if (source == 0) own else gitHub, Modifier.fillMaxSize())
    }
}

/** The feedback form on a page of its own, with a back arrow: how an app would show it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedbackPage(feedback: Feedback, onClose: (FeedbackResult?) -> Unit) {
    BackHandler { onClose(null) }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Send feedback") },
                navigationIcon = {
                    IconButton(onClick = { onClose(null) }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        FeedbackScreen(
            feedback,
            // Above the keyboard while the message is typed
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            onDone = { onClose(it) },
        )
    }
}
