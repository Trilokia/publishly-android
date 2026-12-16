<p align="center">
  <img src="docs/icon.svg" width="88" height="88" alt="Publishly Kit">
</p>

<h1 align="center">Publishly Kit</h1>

<p align="center">
  <strong>The in-app side of <a href="https://github.com/Trilokia/publishly">Publishly</a>, for Android.</strong><br>
  In-app updates, a review prompt that asks you first, feedback with bug reports (device details, logs, the last crash), your other apps from a JSON feed, a What's new screen, an open source licence list and promo code drops, in one theme.<br>
  Plain Kotlin at the core for View apps, a Compose module for new ones. No ad SDK, no analytics, no permissions beyond <code>INTERNET</code> unless you add code drops, and no view of the phone's other apps unless you add "More apps".
</p>

<p align="center">
  <a href="#1-add-it"><strong>Add it</strong></a>
  &nbsp;·&nbsp;
  <a href="#2-quick-start-a-compose-app">Quick start</a>
  &nbsp;·&nbsp;
  <a href="#13-the-sample-app">Sample app</a>
  &nbsp;·&nbsp;
  <a href="https://publishly.trilokiainc.com">Publishly</a>
  &nbsp;·&nbsp;
  <a href="CONTRIBUTING.md">Contribute</a>
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/licence-Apache--2.0-65558f" alt="Licence: Apache-2.0"></a>
  <a href="https://github.com/Trilokia/publishly-android/actions/workflows/ci.yml"><img src="https://github.com/Trilokia/publishly-android/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://jitpack.io/#Trilokia/publishly-android"><img src="https://jitpack.io/v/Trilokia/publishly-android.svg" alt="JitPack"></a>
  <img src="https://img.shields.io/badge/minSdk-24-3ddc84?logo=android&logoColor=white" alt="minSdk 24">
  <img src="https://img.shields.io/badge/Kotlin-Compose%20%2B%20Views-7f52ff?logo=kotlin&logoColor=white" alt="Kotlin, Compose and Views">
  <img src="https://img.shields.io/badge/ad%20SDK-none-2e7d32" alt="No ad SDK">
  <a href="CONTRIBUTING.md"><img src="https://img.shields.io/badge/PRs-welcome-65558f" alt="PRs welcome"></a>
</p>

<table>
<tr>
<td align="center"><img src="docs/gif/overview.gif" width="200" alt="The sample app: home, update, featured app, review, more apps, what's new, licences, dark mode"><br><sub><b>Sample app</b>: one Material You app, every feature behind a button</sub></td>
<td align="center"><img src="docs/gif/updates.gif" width="200" alt="The update prompt as a dialog, a bottom sheet and a snackbar"><br><sub><b>Updates</b>: dialog, bottom sheet, snackbar</sub></td>
<td align="center"><img src="docs/gif/review.gif" width="200" alt="The review prompt: stars, feedback for low ratings, Play for high ones, sheet, snackbar"><br><sub><b>Review</b>: stars, feedback or Play, sheet, snackbar</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/gif/more-apps.gif" width="200" alt="Your other apps: home row, featured dialog, list, grid, cards, compact"><br><sub><b>Your other apps</b>: row, featured dialog, list, grid, cards, compact</sub></td>
<td align="center"><img src="docs/gif/whats-new.gif" width="200" alt="What's new: the list, GitHub commits, the View screen, the after-update dialog"><br><sub><b>What's new</b>: list, GitHub commits, View screen, dialog</sub></td>
<td align="center"><img src="docs/gif/licences.gif" width="200" alt="Open source licences: list, compact, cards, grouped by licence, the licence text"><br><sub><b>Licences</b>: list, compact, cards, by licence</sub></td>
</tr>
</table>

Recorded from the sample app in [`sample/`](sample) (section 13) on an API 33 emulator; the colours are the emulator's wallpaper, through Material You. Stills of every screen are in [docs/screenshots](docs/screenshots). Each section below has the flow it follows and the same recording.

| Module | What's in it |
| --- | --- |
| `kit` | `Updates` (`PlayUpdates` + `JsonUpdates`), `AppReview`, `ReviewAsk`, `Feedback`, `WhatsNew`, `KitTheme`, with plain-View screens and dialogs for each. No Compose dependency, and no package visibility: an app with only `kit` can't see the phone's other apps. |
| `kit-compose` | `SyncKitTheme()`, `UpdateFlow()`, `UpdatePrompt()`, `UpdateReadyBar()`, `ReviewPrompt()`, `StarRating()`, `FeedbackScreen()`, `CrashReportPrompt()`, `WhatsNewList()`, `WhatsNewDialog()`, each prompt with a slot to draw it yourself and a `remember…State()` behind it. Depends on `kit`. |
| `kit-promo` | "More apps" for View apps: `AppPromos` (the feed, `openList()`, `showFeaturedDialog()`), `PromoIcons`, `MoreAppsActivity`. The one module that adds a `<queries>` block for launcher apps, so it can tell which of your apps are installed; that also lets the app see most of the phone's apps, which is why it's separate. Depends on `kit`. |
| `kit-promo-compose` | `MoreAppsRow()`, `MoreAppsList()`, `FeaturedPromoDialog()`, `rememberFeaturedPromoState()`, `PromoIcon()`. Depends on `kit-promo` and `kit-compose`. |
| `kit-oss` | The open source licence list for View apps: `OpenSource` (the data, `open()`) and `OpenSourceActivity`, on [AboutLibraries](https://github.com/mikepenz/AboutLibraries) core. Separate, so an app with its own licence screen doesn't carry it, and with no Compose in it, so a View app's licence list doesn't name Compose. Depends on `kit`. |
| `kit-oss-compose` | `OpenSourceScreen()`, the licence list for Compose apps (list, compact, cards, by licence). Depends on `kit-oss`. |
| `kit-drops` | Promo code drops for View apps: `Drops` (the file, the reminder, claiming a code), `DropCardView`, `DropLinks`. Separate, because the reminder adds the notification and boot permissions. Depends on `kit`. |
| `kit-drops-compose` | `DropCard()`, `DropChip()`, `DropSheet()`, `DropSettings()`. Depends on `kit-drops`. |
| `sample` | "Sample App": a Material You app with every feature behind a button, sample update and release-notes text, the real Trilokia promo feed. |

Kotlin, minSdk 24, built with AGP 9.0.1 / compileSdk 36.

## Contents

1. [Add it](#1-add-it)
2. [Quick start: a Compose app](#2-quick-start-a-compose-app)
3. [Quick start: a View app](#3-quick-start-a-view-app)
4. [In-app updates](#4-in-app-updates)
5. [In-app review](#5-in-app-review)
6. [Feedback and bug reports](#6-feedback-and-bug-reports-feedback)
7. [Your own apps' promo](#7-your-own-apps-promo-apppromos)
8. [What's new](#8-whats-new-whatsnew)
9. [Open source licences](#9-open-source-licences)
10. [Code drops](#10-code-drops-drops)
11. [Theme](#11-theme-one-look-for-every-element-kittheme), [customising each element](#customise-each-element), [drawing the prompts yourself](#draw-the-prompts-yourself), [changing the words](#change-the-words)
12. [Before you ship](#12-before-you-ship)
13. [The sample app](#13-the-sample-app)
14. [Build and test](#14-build-and-test)

## 1. Add it

Through [JitPack](https://jitpack.io). In `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

In the app module (the latest release is `v3.2.1`; [CHANGELOG.md](CHANGELOG.md) lists what changed, and the one Gradle line 3.0 asks of an app that shows "More apps"):

```kotlin
dependencies {
    implementation("com.github.Trilokia.publishly-android:kit:v3.2.1")
    implementation("com.github.Trilokia.publishly-android:kit-compose:v3.2.1")         // Compose apps only
    implementation("com.github.Trilokia.publishly-android:kit-promo:v3.2.1")           // "More apps", View apps (AppPromos), see section 7
    implementation("com.github.Trilokia.publishly-android:kit-promo-compose:v3.2.1")   // "More apps" for Compose apps (MoreAppsRow, ...); brings kit-promo with it
    implementation("com.github.Trilokia.publishly-android:kit-oss:v3.2.1")             // the open source licence list, View apps (OpenSource.open), see section 9
    implementation("com.github.Trilokia.publishly-android:kit-oss-compose:v3.2.1")     // the licence list for Compose apps (OpenSourceScreen); brings kit-oss with it
    implementation("com.github.Trilokia.publishly-android:kit-drops:v3.2.1")           // promo code drops, View apps (Drops, DropCardView), see section 10
    implementation("com.github.Trilokia.publishly-android:kit-drops-compose:v3.2.1")   // code drops for Compose apps (DropCard, ...); brings kit-drops with it
}
```

Take only what the app shows. A View app takes `kit`, plus `kit-promo`, `kit-oss` and `kit-drops` for those features; a Compose app takes `kit` and `kit-compose`, plus `kit-promo-compose`, `kit-oss-compose` and `kit-drops-compose`.

Working on the library itself: `./gradlew publishToMavenLocal`, then `mavenLocal()` in the repositories and `inc.trilokia:kit:3.2.1`, and the same for `kit-compose`, `kit-promo`, `kit-promo-compose`, `kit-oss`, `kit-oss-compose`, `kit-drops` and `kit-drops-compose`.

`kit` declares the `INTERNET` permission and nothing else. `kit-drops` adds two more for its reminder ([section 10](#10-code-drops-drops)). Only `kit-promo` (also through `kit-promo-compose`) adds package visibility: a `<queries>` block for apps with a launcher icon. Android 11+ hides other apps unless asked, and "More apps" needs to know which of your apps are installed (to list them last, with Open) and to open them. That query also lets the app see most of the phone's other apps, so an app that promises to stay private shouldn't take `kit-promo` unless it shows "More apps". Nothing is read or sent either way, and nothing else needs adding to the manifest.

### An app without the INTERNET permission

An offline app (a converter, a calculator) may want no network permission at all. Take it out of the merged manifest, and the kit notices once per process and never fetches: no update file, no promo feed, no icons, no what's-new source, and no warnings in the log. Everything then comes from what the app carries, as it does offline: `bundledJson` on `Updates` and `AppPromos`, `asset:` icons, a `WhatsNewSource.Bundled`. Play's in-app update and review sheet still work; they talk to the Play Store app, not the network.

```xml
<!-- app/src/main/AndroidManifest.xml -->
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">
    <uses-permission android:name="android.permission.INTERNET" tools:node="remove" />
```

## 2. Quick start: a Compose app

Everything wired into one activity. Each piece is optional; delete what you don't need. The promo lines need `kit-promo-compose`, the licence screen `kit-oss-compose`.

```kotlin
class MainActivity : ComponentActivity() {
    private lateinit var updates: Updates

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Updates: Play first, your JSON file when Play can't answer (side-loads, other stores,
        // no Play). Build it here: it registers an activity-result launcher
        updates = Updates(this, jsonUrl = "https://www.example.com/update.json")
        // Your other apps, from a JSON feed on your server
        val promos = AppPromos(this, url = "https://www.example.com/apps.json")
        // "What's new", from this app's Play listing
        val whatsNew = WhatsNew(this, WhatsNewSource.Play(packageName))
        // Ask for a review after 3 good moments, not in the first 2 days, at most once per 60 days
        val reviewAsk = ReviewAsk(this)

        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                SyncKitTheme()   // the View screens and dialogs take these colours too

                // Dialogs, in turn: the update flow first, then the featured app, then what's new
                var updatesSettled by remember { mutableStateOf(false) }
                UpdateFlow(updates) { updatesSettled = true }
                if (updatesSettled) FeaturedPromoDialog(promos)
                WhatsNewDialog(whatsNew)

                Scaffold(bottomBar = { UpdateReadyBar(updates) }) { padding ->
                    Column(Modifier.padding(padding)) {
                        MoreAppsRow(promos)                      // draws nothing when there is nothing to show
                        Button(onClick = {
                            doTheThingYourAppIsFor()
                            reviewAsk.recordEvent()              // a good moment
                            reviewAsk.askIfDue(this@MainActivity)
                        }) { Text("Do the thing") }
                        // Settings rows: WhatsNewList(whatsNew), MoreAppsList(promos), OpenSourceScreen()
                    }
                }
            }
        }
    }
}
```

## 3. Quick start: a View app

The same features without Compose. Every screen has a plain-View version that takes the app's colours (see [Theme](#11-theme-one-look-for-every-element-kittheme)). The promo lines need `kit-promo`, the licence screen `kit-oss`.

```kotlin
class MainActivity : AppCompatActivity() {   // ComponentActivity or AppCompatActivity, for Play updates
    private lateinit var updates: Updates

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        updates = Updates(this, jsonUrl = "https://www.example.com/update.json")
        lifecycleScope.launch {
            updates.downloaded.collect { if (it) showRestartSnackbar { updates.complete() } }
        }

        val promos = AppPromos(this, url = "https://www.example.com/apps.json")
        val whatsNew = WhatsNew(this, WhatsNewSource.Play(packageName))
        val reviewAsk = ReviewAsk(this)

        lifecycleScope.launch {
            val outcome = updates.check()
            if (outcome is Updates.Outcome.JsonUpdate) {
                updates.showDialog(this@MainActivity, outcome.info)
            } else {
                promos.featured()?.let { promos.showFeaturedDialog(this@MainActivity, it) }
                whatsNew.showDialog(this@MainActivity, whatsNew.pending())
            }
        }

        findViewById<View>(R.id.more_apps).setOnClickListener { promos.openList(this) }
        findViewById<View>(R.id.whats_new).setOnClickListener { whatsNew.openList(this) }
        findViewById<View>(R.id.licences).setOnClickListener { OpenSource.open(this) }
        findViewById<View>(R.id.do_the_thing).setOnClickListener {
            doTheThingYourAppIsFor()
            reviewAsk.recordEvent()
            reviewAsk.askIfDue(this)
        }
    }
}
```

Java apps can call the same classes; the `suspend` functions (`check()`, `featured()`, `pending()`, `notes()`) need a coroutine, for example `BuildersKt.runBlocking` on a background thread, or a small Kotlin helper.

## 4. In-app updates

Two sources, one flow. Play's in-app update is the smooth one (background download, the user never leaves the app), so it goes first wherever it can work. It can't work for side-loads, other stores, debug builds or phones without Play, and it fails whenever Play has a bad day; all of those fall back to a small JSON file on your server. `Updates` runs the whole thing:

```mermaid
flowchart TD
    start([App start]) --> fromPlay{Installed from Play?}
    fromPlay -- "no: side-load, other store, debug build" --> fetch
    fromPlay -- yes --> askPlay[Ask the Play Store]
    askPlay -- "newer version" --> download[Play downloads in the background]
    download --> bar[Restart bar]
    bar -- Restart --> installed([New version installed])
    askPlay -- "already downloaded" --> bar
    askPlay -- "up to date" --> nothing([Nothing to show])
    askPlay -- "failed: no Play, no network, Play error" --> fetch
    fetch[Fetch your update.json] -- "newer versionCode" --> dialog[Update dialog]
    dialog -- Update --> open([Opens the url: Play page or APK])
    dialog -- Later --> nothing
    fetch -- "same version" --> nothing
    fetch -- "can't fetch" --> cache{Yesterday's answer, still newer?}
    cache -- yes --> dialog
    cache -- no --> nothing
```

```kotlin
updates = Updates(this, jsonUrl = "https://www.example.com/update.json")   // in onCreate; jsonUrl may be null
// bundledJson = assets.open("update.json")...: a copy shipped in the app, used until the server has answered once

// Compose: the prompt when the JSON file has news, nothing otherwise; onSettled queues the next dialog
UpdateFlow(updates) { /* settled */ }
UpdateFlow(updates, presentation = Presentation.BottomSheet)                               // or a sheet...
UpdateFlow(updates, presentation = Presentation.Snackbar, snackbarHostState = snackbarHost) // ...or a snackbar
Scaffold(bottomBar = { UpdateReadyBar(updates) }) { ... }

// View: one suspend call tells you what happened
lifecycleScope.launch {
    when (val outcome = updates.check()) {
        is Updates.Outcome.JsonUpdate -> updates.showDialog(this@MainActivity, outcome.info)
        else -> { }   // PlayDownloading, PlayDownloaded, UpToDate, Nothing: Play handles its own
    }
}
```

One deliberate rule: when Play answers "up to date", the JSON file is **not** consulted, even if it names a newer version. A staged rollout may not have reached this phone yet, and a dialog sending the user to a Play page that still shows the old version would be a dead end. `updates.play` and `updates.json` are the two halves, for the details below.

<img src="docs/gif/updates.gif" width="200" align="right" alt="The update prompt as a dialog, a bottom sheet and a snackbar">

### Through Play (`PlayUpdates`)

Play's own in-app update flow: the new version downloads in the background and the app asks for a restart.

```kotlin
val playUpdates = updates.play     // or PlayUpdates(this) on its own, in onCreate
playUpdates.checkQuietly()         // flexible flow: downloads when Play has a newer version
```

- `playUpdates.downloaded` is a `StateFlow<Boolean>`; it turns true when the download lands. Show "Restart" and call `playUpdates.complete()`. Compose apps drop `UpdateReadyBar(playUpdates)` into the layout and get both.
- For a "Check for updates" row in Settings, `playUpdates.checkNow { result -> }` reports `UP_TO_DATE`, `FLOW_STARTED`, `DOWNLOADED` or `FAILED`. `playUpdates.checkNow()` is the same as a suspend call: it waits for Play's screen to close and returns an [`UpdateState`](#one-state-for-the-whole-flow-updatestate).
- `playUpdates.state` follows Play's side as an `UpdateState`, download progress included.

Play updates only work for apps installed from Play, and only once a higher versionCode is live on a track your test account is on. On an emulator or a side-loaded build, `checkNow` reports `FAILED`.

### Through your own JSON file (`JsonUpdates`)

The check the PGT apps have used for years: a small file on your server says which version is the latest. It works without Play, and it lets you push a message to old versions at any time. Host a file like this (`releaseNotes` may also be one string):

```json
{
  "latestVersion": "0.21.7",
  "latestVersionCode": "193",
  "url": "https://play.google.com/store/apps/details?id=inc.trilokia.pubgfxtool.free",
  "releaseNotes": ["This update includes:", "- New feature ..."]
}
```

```kotlin
val jsonUpdates = updates.json!!   // or JsonUpdates(this, "https://www.example.com/update.json") on its own
lifecycleScope.launch {
    jsonUpdates.check()?.let { info -> jsonUpdates.showDialog(this@MainActivity, info) }
}
```

`check()` returns the newer version or null; `checkState()` says the same as an `UpdateState` (`ServerUpdate`, `UpToDate`, or `Failed` when nothing could be read). The last server answer is kept, so an offline phone still sees the dialog it saw yesterday. Compose apps show `UpdateDialog(info, onDismiss)` instead of `showDialog`. Pass `cancelable = false` to either for a forced update.

<br clear="right">

### One state for the whole flow (`UpdateState`)

`updates.state` is a `StateFlow<UpdateState>` that follows the flow above, whichever source answers, so a "Check for updates" row or a progress bar watches one thing. The start-up check (`check()`, `UpdateFlow`) feeds it, and so does `checkNow()`, the loud check for Settings: Play's full-screen flow when Play has a newer version, your JSON file when Play can't answer.

```mermaid
flowchart LR
    idle([Idle]) --> checking[Checking]
    checking -- "Play: nothing newer" --> uptodate([UpToDate])
    checking -- "Play: newer, the user says yes" --> downloading["Downloading(bytes, total)"]
    downloading --> downloaded[Downloaded] -- Restart --> installed([New version installed])
    checking -- "Play: the user says no" --> idle
    checking -- "Play can't answer: your JSON file" --> json{Newer versionCode?}
    json -- yes --> server["ServerUpdate(info)"]
    json -- no --> uptodate
    json -- "nothing to read" --> failed["Failed(reason)"]
```

```kotlin
// Compose: a Settings row
val state by updates.state.collectAsStateWithLifecycle()
when (val s = state) {
    UpdateState.Checking -> Text("Checking…")
    is UpdateState.Downloading -> LinearProgressIndicator(progress = { s.fraction ?: 0f })   // fraction is null until Play knows the size
    UpdateState.Downloaded -> Button(onClick = updates::complete) { Text("Restart") }
    is UpdateState.ServerUpdate -> Text("Version ${s.info.versionName} is available")
    UpdateState.UpToDate -> Text("This is the latest version")
    is UpdateState.Failed -> Text("Couldn't check")   // s.reason is for your logs
    UpdateState.Idle -> {}
}
Button(onClick = { scope.launch { updates.checkNow() } }) { Text("Check for updates") }

// View: the same flow, collected
lifecycleScope.launch { updates.state.collect { render(it) } }
```

`updates.play.state` is Play's side alone. `downloaded` and the callback `checkNow { }` work as before. The sample's Custom look screen has an "Update state" card with "Check now".

## 5. In-app review

<img src="docs/gif/review.gif" width="200" align="right" alt="The review prompt: stars, then feedback or Play, as a dialog, a sheet and a snackbar">

Play's rating sheet is the goal, but it has two catches: Play shows it only a few times per user and never says whether it did, and it needs the app to come from Play. So the flow asks **you** first, with five stars that pop in; happy users go on to Play, unhappy ones get to tell you by mail instead of telling the whole store:

```mermaid
flowchart TD
    moment([A good moment: settings applied, a result found]) --> due{Due?}
    due -- no --> quiet([Nothing])
    due -- yes --> prompt["Our own prompt: Enjoying the app? ★★★★★"]
    prompt -- "4 or 5 stars" --> sheet[Ask Play for its review sheet]
    prompt -- "1 to 3 stars" --> mail([Mail app: feedback to you, rating and device filled in])
    prompt -- "Not now" --> rest([Rests 60 days])
    prompt -- "Don't ask again" --> stop([Never again on this phone])
    sheet -- "Play gives it" --> inapp([Rating sheet inside the app])
    sheet -- "Play refuses: side-load, no Play, error" --> store([Opens the app's Play listing])
```

"Due" is the rule that rations the asks, so Play is only bothered for people who just said yes:

| Rule | Default | Constructor parameter |
| --- | --- | --- |
| Good moments before the first ask | 3 | `minEvents` |
| Days after install before the first ask | 2 | `minAgeMs` |
| Days between asks | 60 | `restMs` |
| Asks per phone, ever | 4 | `maxAsks` |

```kotlin
val reviewAsk = ReviewAsk(
    context,
    feedback = feedback,                          // where 1 to 3 stars go: the feedback form (section 6)
    feedbackEmail = "you@example.com",            // or, without a feedback, a plain mail; neither = a low rating just rests
    feedbackSubject = "Feedback on My App",       // optional; the default names the app and its version
    goodRating = 4,                                // the lowest star count that goes to Play
)

// Compose: the prompt lives in the composition and shows itself when asked
ReviewPromptDialog(reviewAsk)                                                                // a dialog...
ReviewPrompt(reviewAsk, presentation = Presentation.BottomSheet)                             // ...a sheet...
ReviewPrompt(reviewAsk, presentation = Presentation.Snackbar, snackbarHostState = snackbarHost) // ...or a snackbar: "Rate it" only, putting it away is "Not now"
// ...after the app has just been useful (settings applied, a result found, a file saved...)
reviewAsk.recordEvent()
reviewAsk.requestIfDue()

// View: the same prompt as a plain dialog in the Kit theme
reviewAsk.recordEvent()
reviewAsk.askIfDue(activity)   // true when it asked
```

With `feedback`, a low rating opens the feedback form ([section 6](#6-feedback-and-bug-reports-feedback)) with "My rating: 2 / 5" at the top, so the user can attach a screenshot and the technical details. With only `feedbackEmail`, the mail app opens with your address, the subject, and a body that starts with "My rating: 2 / 5" and ends with the app's version and the phone model. `reviewAsk.lastRating` keeps the last rating given. `StarRating(rating, onRating)` is the animated star row on its own, for your own screens.

`reviewAsk.requestPrompt()` raises the prompt regardless of the rule, for a "Rate this app" row in Settings. The halves on their own: `AppReview.askOrOpenStore(activity)` (Play's sheet, or the listing), `AppReview.ask(activity)` (just the sheet), `AppReview.openStore(context)` (just the listing). `reviewAsk.stop()` ends the asks on this phone for good. The one case nobody can detect: Play accepting the request and then quietly skipping the sheet; the fallback covers Play refusing outright.

<br clear="right">

## 6. Feedback and bug reports (`Feedback`)

Most users who write in say "it doesn't work", from a phone you've never seen, on a version you've forgotten. `Feedback` is a form that sends everything you need to fix the problem, so you don't have to write back and ask. It needs no server, uses the user's own mail app by default, and asks for no permission.

```mermaid
flowchart TD
    row(["Send feedback" in Settings]) --> form
    low([1 to 3 stars in the review prompt]) --> form
    crash([Next start after a crash or freeze: Send report?]) --> form
    form["The form: Problem / Idea / Question / Other, message, screenshot, Include technical details, See what's sent"]
    form -- Email --> mail(["Mail app: to you+appkey@…, subject [appkey] Bug · 1.4.2 (42) · #CJ-7F3A, report-CJ-7F3A.txt attached"])
    form -- Webhook --> post([JSON POST to your server])
    form -- GitHub --> issue([A filled-in new issue, without the logs])
```

Build it once, in `Application.onCreate`, so crashes are caught from the first screen on:

```kotlin
class MyApp : Application() {
    lateinit var feedback: Feedback

    override fun onCreate() {
        super.onCreate()
        feedback = Feedback(
            this,
            send = FeedbackSend.Email("you@example.com", plusTag = true),   // mail goes to you+cardjuggler@example.com
            extras = { mapOf("Cards saved" to cards.count().toString()) },  // your own facts, read when a report is written
        )
    }
}

feedback.log("Opened the Shop tab")        // steps: what the user did before writing in (or Feedback.step(...) anywhere)

// Compose: the form in a page of your own, and the after-crash prompt next to your other prompts
FeedbackScreen(feedback, onDone = { closeThePage() })
CrashReportPrompt(feedback, onReport = { openTheFeedbackPage() })

// View: the kit's own screen in the app's colours, and the after-crash dialog
feedback.open(activity)                    // or open(activity, FeedbackKind.IDEA)
feedback.askAboutLastProblem(activity)     // in the first screen's onCreate
```

**What the report holds.** With "Include technical details" on (the default; the user can turn it off, and "See what's sent" shows the whole report first), the attached `report-CJ-7F3A.txt` has:

| Section | What's in it |
| --- | --- |
| Message | Type, rating (from the review prompt), the message |
| App | Name, package, version and code, debug or release, where it was installed from (Google Play, Amazon, not from a store), first install and last update, how long it has been running, language, dark mode |
| Device | Maker and model, phone / tablet / TV / Fire TV / Chromebook, Android version and security patch, CPU, free memory and storage, screen size and density, font scale, battery and battery saver, WebView version, time zone; the network type only if the app already holds `ACCESS_NETWORK_STATE` |
| From the app | Your `extras` |
| Last problem | The newest crash or freeze of the last 3 days: the stack trace and the logcat of that moment (the kit's crash catcher), or on Android 11+ the system's record of an ANR (with its thread dump) or a native crash |
| Steps | The last 200 `feedback.log(...)` lines; they survive a crash and a restart |
| Logcat | The app's own last 500 lines. An app may read its own logcat without a permission; it never sees other apps' |

Email addresses, phone numbers, the query part of links, and long tokens are taken out of the technical sections (`Scrub`). The user's own message is left as they wrote it.

**Crashes.** `catchCrashes` (on by default) writes an uncaught exception to a file with the logcat of that moment, then passes it to the handler that was there before, so Crashlytics and Android's own crash dialog work as before. On the next start, `CrashReportPrompt` / `askAboutLastProblem` asks once: "Sorry, the app closed unexpectedly. Send report?". On Android 11+, freezes (ANRs) and native crashes come from the system's own records (`ApplicationExitInfo`), so they are reported too. Problems from before the app first built a `Feedback`, or older than `problemWindowMs`, are left out.

**Where it goes:**

| `send` | Best for | Notes |
| --- | --- | --- |
| `FeedbackSend.Email(address, plusTag)` | Every app, one or many | The user's mail app, with the report and screenshot attached, from their own address, so you can reply. With `plusTag = true` each app writes to `you+appkey@…`: one inbox, one filter per app. |
| `FeedbackSend.Webhook(url, headers)` | Your own inbox; TV apps (TVs rarely have a mail app) | A JSON POST (`app`, `version`, `ticket`, `kind`, `message`, `rating`, `contact`, `report`, `screenshot` as base64). The form asks for the user's email, optionally, so you can reply. A header key in an APK can be read: treat it as a rate-limit key, not a secret. |
| `FeedbackSend.GitHub(owner, repo, labels)` | Open source apps | Opens a filled-in new issue. Issues are public, so logs and steps are left out. |

**Keeping several apps apart.** Every mail has the same subject shape, `[appkey] Bug · 1.4.2 (42) · #CJ-7F3A`, and a ticket (the app's initials and four characters) that is also in the file name and the report. In Gmail, with `plusTag = true`, make one filter per app: *Search mail* → To: `you+cardjuggler@gmail.com` → *Create filter* → *Apply the label* `Feedback/Card Juggler` (and *Skip the Inbox* if you like). Search `subject:"[cardjuggler] Bug"` for one app's bugs, or the ticket to find one report. `appKey` and `ticketPrefix` can be set by hand; by default they come from the app name.

Draw the form yourself with `rememberFeedbackState(feedback)`: `kind`, `message`, `includeDetails`, `screenshot`, `attach(uri)`, `preview()`, `canSend`, `send { … }`. The report and the subject on their own: `feedback.report(draft)` and `feedback.subject(draft)`. If no mail app is found (common on TVs), the form shows your address instead.

## 7. Your own apps' promo (`AppPromos`)

Cross-promotion without an ad network: a JSON file on your server lists your apps, and every app shows them: the ones the phone doesn't have yet first, then the ones it has, with an "Installed · Thanks!" label and an Open button. Edit the file, and all apps pick it up within a day.

It lives in its own modules, `kit-promo` (the feed, the View screen and dialog) and `kit-promo-compose` (the Compose row, list and dialog), with the same package names as before (`inc.trilokia.publishly.kit.promo`, `inc.trilokia.publishly.kit.compose`):

```kotlin
implementation("com.github.Trilokia.publishly-android:kit-promo:v3.2.1")           // View apps
implementation("com.github.Trilokia.publishly-android:kit-promo-compose:v3.2.1")   // Compose apps (brings kit-promo with it)
```

**Package visibility.** `kit-promo` is the only module that adds a `<queries>` block to your merged manifest, for apps with a launcher icon (`MAIN` + `LAUNCHER`). Android 11+ hides other apps unless asked, and without it every one of your apps would look not installed: "Get" for an app the phone already has, and Open falling back to the Play page. That query lets the app see most of the phone's apps (nothing is read or sent; it is only what the app *can* see), which is why it isn't in `kit`. Opening a Play page needs no visibility. If you want the narrowest possible view, remove the kit's intent and name your own apps instead; the feed's other apps will then show as not installed:

```xml
<queries>
    <intent tools:node="remove">
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent>
    <package android:name="inc.trilokia.cardjuggler" />
</queries>
```

```mermaid
flowchart TD
    feed[apps.json on your server] -- "fetched once a day, kept for offline" --> self{This app itself?}
    bundled[bundledJson in assets] -- "until the server has answered once" --> self
    self -- yes --> hide([Left out])
    self -- no --> inst{Installed on this phone?}
    inst -- no --> show[MoreAppsRow, MoreAppsList: first, best first] -- Get --> play([Play listing, this app as the referrer])
    inst -- yes --> thanks["Same list, after the others: Installed · Thanks!"] -- Open --> launch([The app itself, or its Play page when it has no launcher screen])
    feed -- featured --> due{Not installed, not shown for 7 days, not dismissed?}
    due -- yes --> dialog[Featured dialog]
    dialog -- Get --> play
    dialog -- "Not now" --> rest([Rests 7 days])
```

<img src="docs/gif/more-apps.gif" width="200" align="right" alt="Your other apps: home row, featured dialog, list, grid, cards, compact">
 [promo/apps.json](promo/apps.json) is the template; upload it as, say, `https://www.example.com/apps.json`:

```json
{
  "developer": "Trilokia Inc.",
  "apps": [
    { "package": "inc.trilokia.cardjuggler", "name": "Card Juggler: Bank Card Offers",
      "tagline": "Share a shopping link, see which of your cards saves most",
      "icon": "https://play-lh.googleusercontent.com/...=s256", "badge": "New", "priority": 100 }
  ],
  "featured": { "package": "inc.trilokia.cardjuggler", "title": "New from Trilokia: Card Juggler", "message": "..." }
}
```

Only `package` and `name` are required. `url` sends "Get" somewhere other than the Play page. An optional top-level `"developer": "Trilokia Inc."` titles the lists "More apps from Trilokia Inc."; without it they read "More apps from us". The Play link carries the promoting app's package as the install referrer, so Play Console shows which app brought each install.

#### Icons that work offline

A web icon shows only once it has been downloaded, so a new install with no network gets grey squares. The bundled copy of the feed can point `icon` at a file inside the app instead, and keep the web copy as `iconUrl` for the apps that don't ship that file:

```json
{ "package": "inc.trilokia.cardjuggler", "name": "Card Juggler",
  "icon": "asset:promo/cardjuggler.webp", "iconUrl": "https://play-lh.googleusercontent.com/...=s256" }
```

```mermaid
flowchart LR
    icon["icon: asset:promo/x.webp"] -- "in this app's assets/" --> shown([Shown at once, offline too])
    icon -- "not shipped here, or not an asset" --> web["iconUrl (or icon, when it is a web URL)"]
    web -- "downloaded once, kept in the cache folder" --> shown
    web -- "no network yet" --> square([A soft square until it can be had])
```

Put the files under `src/main/assets/promo/` (192 px WebP, a few KB each; the sample's [assets/promo](sample/src/main/assets/promo) has the real ones). In your own cells, `rememberPromoIcon(app)` gives the icon as an `ImageBitmap?` (null while it loads) from the first source that can be had, and `PromoIcon(app)` draws it; `PromoIcons.load(context, app)` is the same for View code. The server copy of the feed can keep web icons only: apps on 1.x read `icon` as a URL and ignore `iconUrl`.

```kotlin
val promos = AppPromos(
    context,
    url = "https://www.example.com/apps.json",
    bundledJson = assets.open("apps.json").bufferedReader().readText(),   // optional: used until the server answers
    developerName = "Trilokia Inc.",   // optional: "More apps from Trilokia Inc."; null takes the feed's "developer", else "More apps from us"
)
```

Compose apps:

```kotlin
MoreAppsRow(promos)          // a card with a scrolling row of icons; draws nothing when there's nothing to show
MoreAppsList(promos)         // the full list with taglines and "Get" buttons, on its own screen
MoreAppsList(promos, showInstalled = false)   // only the apps the phone doesn't have (the 1.0 behaviour)
TopAppBar(title = { Text(rememberMoreAppsTitle(promos)) })   // the same title for your own screen over MoreAppsList
MoreAppsRow(promos, title = "Our other apps")                // or any title of your own
FeaturedPromoDialog(promos)  // the featured app, in a dialog, when it's due (not installed, once a week, until dismissed)
```

View apps:

```kotlin
promos.openList(activity)                                   // the list screen
lifecycleScope.launch {
    promos.featured()?.let { promos.showFeaturedDialog(activity, it) }
}
```

`promos.apps()` gives the not-installed list for your own UI, `promos.allApps()` every app with its installed flag (`PromoAppEntry`), `promos.launch(context, app)` opens an installed one, `rememberPromoIcon(app)` / `PromoIcons.load(context, app)` the icons (an asset in the app, or the web, cached on disk). `showInstalled = false` on the row or the list hides installed apps, as 1.0 did; `MoreAppsDefaults.style(showInstalledLabel = false, installedContainer = …, installedContent = …)` changes the label. The featured dialog never promotes an installed app. It rests 7 days between showings (`featuredRestMs`), "Not now" included; `promos.dismiss(app)` (or `never()` on [its state](#draw-the-prompts-yourself)) ends it for that app on that phone.

<br clear="right">

## 8. What's new (`WhatsNew`)

A "What's new" screen, and a dialog that shows this version's notes once after an update:

```mermaid
flowchart TD
    src{{Source: Play listing, JSON file, GitHub releases or commits, bundled}} -- "fetched once a day, cached, works offline" --> notes[notes: every version, newest first]
    notes --> list[WhatsNewList, openList]
    start([App start]) --> first{First run on this phone?}
    first -- yes --> seen([Mark this version seen, show nothing])
    first -- no --> changed{versionCode higher than the one last seen?}
    changed -- no --> nothing([Nothing])
    changed -- yes --> pending[pending: the versions in between] --> dialog[What's new dialog]
    dialog -- OK --> seen
```

<img src="docs/gif/whats-new.gif" width="200" align="right" alt="What's new: the list, GitHub commits, the View screen, the after-update dialog">

Pick where the text comes from:

```kotlin
WhatsNew(context, WhatsNewSource.Play(packageName))                               // the Play listing's "What's new" box
WhatsNew(context, WhatsNewSource.Json("https://www.example.com/release-notes.json"))
WhatsNew(context, WhatsNewSource.Bundled(assets.open("release-notes.json").bufferedReader().readText()))   // shipped in the app
WhatsNew(context, WhatsNewSource.GitHubReleases("Trilokia", "pgt"))               // tag + body of each release
WhatsNew(context, WhatsNewSource.GitHubCommits("Trilokia", "pgt", branch = "main"))  // one line per commit
```

- **Play** needs nothing hosted: the text you type in Play Console is what users see, in the listing's language. Only the current version is on the page, and Play can change its HTML at any time; when it does, Publishly Kit logs it and keeps showing the last copy it fetched. The page is about 1 MB, fetched once a day at most.
- **JSON** lists every version ([whatsnew/release-notes.json](whatsnew/release-notes.json) is the template). With `versionCode` in the file, the after-update dialog shows exactly the versions the user skipped. The `JsonUpdates` file is accepted as-is, so one file can feed both.
- **GitHub** uses the public API, unsigned (60 requests an hour per IP, so keep the daily cache). Release bodies are Markdown and are made plain; merge commits are left out.

```kotlin
whatsNew.notes()     // List<ReleaseNote>: version, date, notes, url; newest first; cached a day, works offline
whatsNew.pending()   // the notes to show after an update, or empty (also empty on the first run)
whatsNew.markSeen()  // after showing them
```

Compose apps:

```kotlin
WhatsNewList(whatsNew)    // the list, on its own screen
WhatsNewDialog(whatsNew)  // the after-update dialog, when it's due; draws nothing otherwise
```

View apps:

```kotlin
whatsNew.openList(activity)                                     // the list screen
lifecycleScope.launch { whatsNew.showDialog(activity, whatsNew.pending()) }
```

<br clear="right">

## 9. Open source licences

A screen listing every library the app uses, with its version, author and licence text. Nothing is written by hand: the [AboutLibraries](https://github.com/mikepenz/AboutLibraries) Gradle plugin scans the app's dependencies at build time and writes `res/raw/aboutlibraries.json`; Publishly Kit reads it back. It lives in its own modules, so an app with a licence screen of its own doesn't carry AboutLibraries: `kit-oss` has the data and the View screen and no Compose in it (the plugin lists every runtime dependency, so a View app's licence list would otherwise name Compose libraries it never uses), `kit-oss-compose` adds `OpenSourceScreen`. The classes keep their package names (`inc.trilokia.publishly.kit.oss`, `inc.trilokia.publishly.kit.compose`).

Both screens sort the list by name as people read it (case-insensitive, the language's own rules, so `libadb-android` sits under L), show each licence text reflowed for a phone (the SPDX texts are hard-wrapped at 72 columns; `LicenceText.reflow` joins the paragraphs and keeps titles, dates and addresses as they are, without losing a word) and put the library's website as the first line of the scrolling text, so it is never cut off by the dialog's edge.

```mermaid
flowchart LR
    deps[The app's Gradle dependencies] -- "AboutLibraries plugin, at build time" --> json[res/raw/aboutlibraries.json]
    keep[res/raw/keep.xml] -. "keeps it through resource shrinking" .-> json
    json --> screen[OpenSourceScreen, OpenSource.open: list, compact, cards, by licence]
    screen -- tap --> text([The licence text])
```

<img src="docs/gif/licences.gif" width="200" align="right" alt="Open source licences: list, compact, cards, grouped by licence, the licence text">


Three steps in the app:

```kotlin
// 1. Root build.gradle.kts
plugins {
    id("com.mikepenz.aboutlibraries.plugin.android") version "14.1.0" apply false
}

// 2. App build.gradle.kts
plugins {
    id("com.mikepenz.aboutlibraries.plugin.android")
}
dependencies {
    implementation("com.github.Trilokia.publishly-android:kit-oss:v3.2.1")           // View apps: OpenSource.open(context)
    implementation("com.github.Trilokia.publishly-android:kit-oss-compose:v3.2.1")   // Compose apps: OpenSourceScreen() (brings kit-oss with it)
}
```

```xml
<!-- 3. app/src/main/res/raw/keep.xml: release builds shrink resources and would drop the list -->
<resources xmlns:tools="http://schemas.android.com/tools"
    tools:keep="@raw/aboutlibraries" />
```

Then show it:

```kotlin
OpenSource.open(context)        // View apps (kit-oss): a plain list screen in the app's colours
OpenSourceScreen()              // Compose apps (kit-oss-compose): AboutLibraries' Material 3 list, on your own screen
OpenSource.libraries(context)   // the raw data, sorted by name, for your own UI
LicenceText.reflow(text)        // a licence text unwrapped for a phone, for your own dialog
```

The plugin needs network on the build machine to fetch SPDX licence texts the first time (cached after). Without the plugin, the screen just says "No licence list in this build".

<br clear="right">

## 10. Code drops (`Drops`)

<img src="docs/screenshots/drops-live.png" width="200" align="right" alt="A live code drop: the card with 12 of 50 codes left and a Claim button, the Live timer in the top bar">

"50 free Pro codes on Sunday at 7:30 pm, first come, first served." One small public file says when. The app shows a card with a countdown, reminds whoever asked, and takes people to their code: on Telegram, Discord or any web page, or right inside the app.

It lives in its own modules, because the reminder needs the notification permission:

```kotlin
implementation("com.github.Trilokia.publishly-android:kit-drops-compose:v3.2.1")   // Compose apps (brings kit-drops with it)
implementation("com.github.Trilokia.publishly-android:kit-drops:v3.2.1")           // View apps
```

```kotlin
val drops = Drops(context, url = "https://example.com/drops.json", enabled = { !isPro })   // once, best in your Application

DropCard(drops)                                         // Compose: all you need
findViewById<DropCardView>(R.id.drop_card).drops = drops // View: the same card
```

The card draws nothing while there is no drop.

### The file

Put `drops.json` on any website:

```json
{ "community": "https://discord.gg/x",
  "drops": [ { "id": "winter", "title": "Winter codes", "start": "2026-12-20T14:00:00Z", "end": "2026-12-21T14:00:00Z",
               "join": "https://discord.gg/x", "claim": "https://discord.gg/x", "total": 50, "left": 12 } ] }
```

| Field | Needed | What it does |
| --- | --- | --- |
| `id` | yes | Any name. It remembers "hide", the reminder and the code, so each drop needs a new one. |
| `title` | yes | The name on the card. |
| `start` | yes | A time in UTC. The phone works out coming, live and over by itself. |
| `end` | | When it is over. |
| `startBy` | | The drop comes at a random time between `start` and this: the card says "Any minute now". |
| `join` | | Where people should join before the start. Adds a Join button and a first step. |
| `claim` | one of the two | Where to claim a code: any https link. The button names Telegram, Discord, WhatsApp and Reddit, and the website's address otherwise. |
| `codes` | one of the two | The address that gives one code per phone, so people claim inside the app ([below](#where-the-codes-come-from)). |
| `total`, `left` | | "12 of 50 codes left". Set `left` to 0 when they are gone: the card says so until `end`, or for 12 hours without one. With `codes` the address counts them itself. |
| `community` | | For the whole file: your normal group or channel, see `communityLink()`. |

A drop can be announced before its `claim` link exists. Once its time comes the card says "Starting…", not "Live", until you add the link. If nothing comes within an hour, the card goes away.

One drop shows at a time:

```mermaid
flowchart TD
    file[drops.json, read again only while on screen] --> who{enabled, and alerts on?}
    who -- no --> nothing([Nothing: no card, no fetch, no reminder])
    who -- yes --> mine{A code not redeemed yet?}
    mine -- yes --> code([Your code is ready])
    mine -- no --> live{A drop with codes left now?}
    live -- yes --> claim([Claim, or Get code])
    live -- no --> soon{One coming within 7 days?}
    soon -- yes --> count([Countdown, bell, Join])
    soon -- no --> gone{One just claimed?}
    gone -- yes --> all([All claimed])
    gone -- no --> nothing
```

The file is read every 5 minutes, every 2 while a drop is live and every minute when its start is due. The last good file is kept, so the card works offline, and a broken file changes nothing but a line in the log.

No file? Return the same JSON text from Remote Config or your own server:

```kotlin
Drops(context, source = { remoteConfig.getString("drops") })
```

### More parts, if you want them

```kotlin
// Compose
TopAppBar(title = { … }, actions = { DropChip(drops) })   // a small timer while a drop is coming or live
DropSheet(drops)                                          // the steps, by itself, once per live drop
DropSettings(drops)                                       // "Code drop alerts" on or off, and "I have a code"
drops.communityLink()                                     // for your Community button, see below

// View
drops.showSheet(activity)                                 // the steps; a tap on the card does this
drops.showSheetIfDue(activity)                            // by itself, once per live drop; call it at a quiet moment
drops.alertsOn = false                                    // for a switch of your own
drops.openRedeem(activity)                                // "I have a code": Google Play's redeem page
```

- **`communityLink()`** is where people should go right now: the drop's `join` while one is shown, its `claim` while it is live, and your `community` otherwise. Open it with `DropLinks.open(context, link)`, which prefers the Telegram, Discord, WhatsApp or Reddit app to the browser.
- **Back from Google Play:** `Drops(…, onBackFromPlay = { billing.refresh() })` runs when the user returns from the redeem page, so you can ask Play again whether Pro is owned.
- **The bell** gives one notification at the start, only to someone who tapped it. Android's permission question comes then, not before. It needs no exact-alarm permission: the alarm is set so that Android's own delay ends at the start. It survives a restart and an app update, and follows a drop that moves once the app has read the new file. On a phone that is fast asleep the last minutes can slip.
- **"Hide this drop"** is in the sheet. With a code in it, the kit asks first.
- **Your own look:** `style = DropDefaults.style(…)` for colours, shapes and type, or a `content` lambda to draw a part yourself: `DropCard(drops) { part -> MyCard(part.text.title, part.text.line, part.text.button, onClick = part::press) }`. View apps extend `DropView` and take the words from `DropText`. The [strings](#change-the-words) are yours too, for example `kit_drops_step_redeem`.

### Where the codes come from

Google Play promo codes work once each. Play Console gives them to you as a CSV, at most **500 per app every quarter, for a paid app and its one-time products together**. Never put them in the app or in `drops.json`. Anyone can read both, and the codes would be gone in minutes. Pick one of these:

| | How | Good for |
| --- | --- | --- |
| **A Google Sheet**, `codes` | Our [ready script](drops-sheet) gives each phone the next free code, inside the app. Free, no server. [Setup guide](drops-sheet/README.md). | Small drops |
| **Your own bot or server**, `claim` | A Telegram or Discord bot, or a page with a sign-in, gives out the codes. `claim` is the link to it. | A community, a big rush, valuable codes |
| **By hand**, `claim` | `claim` opens a form, for example a Google Form, and you send the codes yourself. | 5 to 20 codes |

With `codes`, the code stays on the phone, with Copy and "Redeem on Google Play", until the user hides the drop. A lost connection loses nothing: the same phone gets the same code again.

**What a Sheet can't do:** reinstalling the app, or a script, can take a second code, and Google runs at most 30 requests at once per account. The kit asks again by itself a few times, then shows "Try again". For a big rush or valuable codes, use a bot or a sign-in.

One code shared by everyone isn't supported: Google has those only for subscriptions, and they don't work on Play's redeem page.

### Permissions and privacy

`kit-drops` adds `POST_NOTIFICATIONS` (asked only when someone taps the bell) and `RECEIVE_BOOT_COMPLETED` (to set reminders again after a restart). It also adds a `<queries>` entry for apps that open `tg:` links, so a reminder can open Telegram directly. To go without the bell, take the permission out and everything else still works:

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" tools:node="remove" />
```

Reading the file sends nothing about the user. Claiming through `codes` sends the drop's id and a random number the app made for itself, so the same phone gets the same code. In Play's Data safety form, that number comes under *Device or other IDs*: collected, optional, for app functionality. An app that only uses `claim` links has nothing to add.

Play doesn't allow rewards for ratings, reviews or installs. The kit's texts never mention them; keep yours the same.

### Try every state

In a debug build, `drops.sample = DropSample.LIVE` shows a made-up drop in your own app: in days, in two minutes, any minute, starting, live by link or in the app, busy, last code gone, all claimed. `null` goes back to your file. The sample app has a screen with all of them.

<p>
<img src="docs/screenshots/drops-coming.png" width="160" alt="Coming: the countdown, the bell and Join">
<img src="docs/screenshots/drops-sheet.png" width="160" alt="The sheet with three steps and Claim on Telegram">
<img src="docs/screenshots/drops-code.png" width="160" alt="A code claimed in the app, with Copy and Redeem on Google Play">
<img src="docs/screenshots/drops-dark.png" width="160" alt="The same in dark mode">
</p>

<br clear="right">

## 11. Theme: one look for every element (`KitTheme`)

<img src="docs/gif/theme-light-dark.gif" width="200" align="right" alt="Light and dark mode">

```mermaid
flowchart LR
    mt[The app's MaterialTheme] --> compose[Compose elements: dialogs, lists, rows]
    mt -- "SyncKitTheme()" --> kc[KitTheme.colors]
    attrs[The app's theme attributes] -- "when nothing is set" --> kc
    base[Material 3 baseline, light or dark] -- otherwise --> kc
    kc --> views[View screens and dialogs]
```

The Compose elements (`UpdateDialog`, `MoreAppsRow`, `WhatsNewList`, `OpenSourceScreen`...) use the app's `MaterialTheme` as they are. The plain-View screens (More apps, What's new, Open source licences) and the dialogs have their own base theme (`Theme.PublishlyKit`: Material light/dark, edge to edge, a top bar with a back arrow) and are painted in colours that come from, in order:

1. `KitTheme.colors`, when the app sets it. Compose apps put one line inside their theme and both worlds match, light and dark:
   ```kotlin
   MaterialTheme(colorScheme = ...) {
       SyncKitTheme()
       ...
   }
   ```
2. Otherwise the app's own theme attributes (`android:colorPrimary`, `colorAccent`, `colorBackground`, `textColorPrimary`, plus `colorOnPrimary` / `colorSurface` when the app has Material Components). A View app with a themed toolbar gets Publishly Kit screens with the same toolbar, nothing to do.
3. Otherwise Material 3's baseline palette, light or dark with the system.

View apps can also set the colours by hand:

```kotlin
KitTheme.colors = KitColors(
    topBar = 0xFF1E88E5.toInt(), onTopBar = 0xFFFFFFFF.toInt(), accent = 0xFF1E88E5.toInt(),
    background = 0xFFFFFFFF.toInt(), text = 0xFF212121.toInt(), textSecondary = 0xFF616161.toInt(),
    surface = 0xFFFFFFFF.toInt(),
)
```

`KitTheme.style` and `KitTheme.dialogStyle` swap the base themes for your own (use one without an action bar; Publishly Kit draws its own top bar). For your own dialogs in the same look: `KitTheme.show(KitTheme.dialog(activity).setTitle(...).setMessage(...))`.

<br clear="right">

### Customise each element

Every Compose list takes a `style` built from a `…Defaults.style(...)` function, the way Material's own components take `colors`. Each argument defaults to the app's MaterialTheme, so you change one thing and keep the rest:

```kotlin
// What's new: version, date, notes, spacing, dividers, the empty message
WhatsNewList(
    whatsNew,
    style = WhatsNewDefaults.style(
        version = MaterialTheme.typography.titleLarge,
        date = MaterialTheme.typography.labelSmall,
        dateColor = MaterialTheme.colorScheme.outline,
        notes = MaterialTheme.typography.bodyLarge,
        showDivider = false,
    ),
)

// More apps: card, icons, names, taglines, badges, the Get button
MoreAppsRow(promos, style = MoreAppsDefaults.style(rowIconSize = 64.dp, iconCorner = 0.5f))
MoreAppsList(promos, style = MoreAppsDefaults.style(showGetButton = false, badgeContainer = MaterialTheme.colorScheme.primary))

// Open source licences: name, version, author, badges, what to show at all
OpenSourceScreen(
    style = OpenSourceDefaults.style(
        name = MaterialTheme.typography.titleMedium,
        licenceBadge = MaterialTheme.colorScheme.secondaryContainer,
        showVersion = false,
        showDivider = true,
    ),
)
```

Prompts can be a dialog, a bottom sheet or a snackbar: `UpdateFlow`, `UpdatePrompt` and `ReviewPrompt` take a `presentation` (`Presentation.Dialog`, `BottomSheet`, `Snackbar`; the snackbar needs your Scaffold's `SnackbarHostState`, and falls back to a dialog without one). The prompts take a `style` too, built from `PromptDefaults.style(...)` the same way, for the dialog, the sheet and the restart bar:

```kotlin
val prompts = PromptDefaults.style(
    containerColor = MaterialTheme.colorScheme.surface,
    accentColor = MaterialTheme.colorScheme.tertiary,     // buttons and stars
    shape = RoundedCornerShape(8.dp),
    title = MaterialTheme.typography.titleLarge,
)
UpdateFlow(updates, style = prompts)
ReviewPrompt(reviewAsk, style = prompts)
FeaturedPromoDialog(promos, style = prompts)
WhatsNewDialog(whatsNew, style = prompts)
UpdateReadyBar(updates, style = prompts)                  // barContainerColor, barContentColor, barText
```

<p>
<img src="docs/screenshots/update-sheet.png" width="160" alt="The update prompt as a bottom sheet">
<img src="docs/screenshots/review-sheet.png" width="160" alt="The review prompt as a bottom sheet">
<img src="docs/screenshots/update-snackbar.png" width="160" alt="The update prompt as a snackbar">
<img src="docs/screenshots/review-snackbar.png" width="160" alt="The review prompt as a snackbar">
</p>

Layouts change the arrangement rather than the look. Both lists take a `layout`:

```kotlin
MoreAppsList(promos, layout = MoreAppsLayout.Grid, columns = 2)   // List, Grid, Cards, Compact
MoreAppsRow(promos, layout = MoreAppsRowLayout.Wrap)               // Scroll (one line) or Wrap (all visible)
OpenSourceScreen(layout = OpenSourceLayout.ByLicence)              // List, Compact, Cards, ByLicence
```

<p>
<img src="docs/screenshots/moreapps-grid.png" width="160" alt="More apps as a grid">
<img src="docs/screenshots/moreapps-cards.png" width="160" alt="More apps as cards">
<img src="docs/screenshots/licences-compact.png" width="160" alt="Licences, compact">
<img src="docs/screenshots/licences-bylicence.png" width="160" alt="Licences grouped by licence">
</p>

When a style isn't enough, take over the whole entry: `WhatsNewList(whatsNew) { note -> MyRow(note) }`, `MoreAppsList(promos) { app, installed -> MyRow(app, installed) }`, `MoreAppsRow(promos) { app, installed -> MyCell(app, installed) }` (the data classes `ReleaseNote` and `PromoApp` carry everything, and `rememberPromoIcon(app)` the icon), and `OpenSourceScreen(onLibraryClick = { library -> ... })` for your own licence dialog. `ReleaseNoteRow` and `PromoAppRow` are the default entries, for reuse inside your own lists.

The sample's More apps and Licences tabs have a switch for every layout. The plain-View screens follow `KitTheme` (colours, base themes, dialog style) as described above; text sizes there come from the system's Material appearances.

### Draw the prompts yourself

Three levels, so ten apps with ten designs never put anything app-specific into the library:

| Level | How | When |
| --- | --- | --- |
| The kit's look | nothing to do | Material apps |
| The kit's dialogs, your style | `style = PromptDefaults.style(…)` (above) | your colours, shape and type; the kit's layout |
| Your own dialogs | a `content` lambda on the prompt | a look of your own: a game's UI, a brand, a hand-drawn app |

The third level: give the prompt a `content` lambda, and the kit draws nothing of its own (no dialog window, no sheet, no Material surface). It keeps the logic (when to show, what each button does, marking shown, the rests) and calls the lambda only while there is something to show:

```mermaid
flowchart LR
    kit[Publishly Kit decides: due? rested? installed? pending? downloaded?] -- "something to show" --> slot[Your content lambda: the data and the answers]
    slot -- "confirm, later, never · onUpdate, onLater · onGet, onNotNow · onClose · onRestart" --> kit
    kit -- "Play, the mail app, the store, a rest, a stop, marked seen" --> done([The same outcome as the kit's own prompt])
```

```kotlin
ReviewPrompt(reviewAsk) { s ->                        // s: ReviewPromptState
    Dialog(onDismissRequest = s::later) {
        MyCard {
            MyTitle(s.title)                           // "Enjoying Sample App?"
            MyStars(s.stars, onPick = s::setStars)
            MyHint(s.hint)                             // "Tap a star", then where the rating goes
            MyButton(s.confirmLabel, enabled = s.canConfirm, onClick = s::confirm)   // "Rate on Play" or "Send feedback"
            MyLink(s.laterLabel, s::later)
            MyLink(s.neverLabel, s::never)
        }
    }
}
UpdateFlow(updates) { info, cancelable, onUpdate, onLater ->
    Dialog(onDismissRequest = { if (cancelable) onLater() }) { MyUpdateCard(info, onUpdate, onLater.takeIf { cancelable }) }
}
UpdatePrompt(info, onDismiss = { shown = null }) { info, cancelable, onUpdate, onLater -> ... }   // the same, when you run the check
UpdateReadyBar(updates) { onRestart -> MyBar(onRestart) }
FeaturedPromoDialog(promos) { featured, onGet, onNotNow -> ... }   // featured.app, featured.title, featured.message
WhatsNewDialog(whatsNew) { notes, onClose -> ... }
```

- Without a lambda every prompt looks as it always has. `ReviewPromptDialog` and `ReviewPromptSheet` take the same lambda as `ReviewPrompt`; with it, all three are the same, and `presentation` no longer matters.
- `onUpdate` opens the update's url and leaves the prompt up, so a forced update can't be skipped; `cancelable` says whether back and a tap outside may call `onLater`.
- The review state's labels come from the kit's own strings, so they are translated and [yours to change](#change-the-words). For the other prompts use the same strings (`stringResource(inc.trilokia.publishly.kit.R.string.kit_update_now)`) or your own words.

The state holders behind the slots, for a prompt that isn't a dialog at all (a card on the page, a banner):

```kotlin
val review = rememberReviewPromptState(reviewAsk)   // visible, stars, setStars(), title, message, hint, confirmLabel, confirm(), later(), never()
val update = rememberUpdateFlowState(updates)       // runs the check once; info, update(), later()
val featured = rememberFeaturedPromoState(promos)   // featured, get(), notNow(), never(): don't show this app again
val news = rememberWhatsNewDialogState(whatsNew)    // notes, title, close(); show(notes) for a "What's new in this version" row
WhatsNewDialog(news)                                 // the kit's dialog, or your lambda, on that state
```

The sample's Home → Custom look screen has a switch between the second level (the kit's dialogs in a dark, square, serif style) and the third (every prompt as a plain boxed dialog drawn with foundation only).

### Change the words

Every piece of text the kit shows comes from a string resource named `kit_*`, in English and Hindi (`values-hi`). An app overrides any of them by declaring the same name in its own `res/values/strings.xml` (and `values-hi/`, `values-xx/`): resource merging takes the app's copy. Keep the `%1$s` / `%1$d` placeholders where there are any.

```xml
<!-- app/src/main/res/values/strings.xml -->
<string name="kit_review_title">Liking %1$s so far?</string>
<string name="kit_review_rate_play">Leave a rating</string>
<string name="kit_update_ready">The new version is ready.</string>
```

The strings, and where each one shows (the review prompt's labels also reach your own prompt through `ReviewPromptState`):

| String | English | Where |
| --- | --- | --- |
| `kit_update_title` | Update available | Update prompt |
| `kit_update_version` | Version %1$s is available. | Update prompt, snackbar |
| `kit_update_now` | Update | Update prompt |
| `kit_update_later` | Later | Update prompt |
| `kit_update_ready` | An update has been downloaded. | Restart bar |
| `kit_restart` | Restart | Restart bar |
| `kit_review_title` | Enjoying %1$s? | Review prompt |
| `kit_review_message` | A rating on Google Play helps a lot, and takes a few seconds. | Review prompt |
| `kit_review_rate` | Rate it | Review prompt, before a star is picked |
| `kit_review_later` | Not now | Review prompt |
| `kit_review_never` | Don’t ask again | Review prompt |
| `kit_review_tap_star` | Tap a star | Review prompt |
| `kit_review_star` | %1$d of 5 stars | Each star, for TalkBack |
| `kit_review_hint_good` | Great! A rating on Google Play helps others find the app. | Review prompt, 4–5 stars |
| `kit_review_hint_low` | Sorry to hear that. Tell us what went wrong and we’ll fix it. | Review prompt, 1–3 stars |
| `kit_review_rate_play` | Rate on Play | Review prompt, 4–5 stars |
| `kit_review_send_feedback` | Send feedback | Review prompt, 1–3 stars |
| `kit_feedback_subject` | Feedback on %1$s %2$s | Feedback mail |
| `kit_feedback_rating` | My rating: %1$d / 5 | Feedback mail |
| `kit_feedback_body` | What could be better? | Feedback mail (`feedbackEmail` only) |
| `kit_feedback_title` | Send feedback | Feedback screen title |
| `kit_feedback_kind_label` | What’s it about? | Feedback form |
| `kit_feedback_kind_bug`, `_idea`, `_question`, `_other` | Problem, Idea, Question, Other | Feedback form |
| `kit_feedback_hint_bug`, `_idea`, `_question`, `_other` | What happened, and what did you expect? … | The message box, per type |
| `kit_feedback_contact_hint` | Your email, if you’d like a reply (optional) | Feedback form, Webhook only |
| `kit_feedback_screenshot` | Add a screenshot | Feedback form |
| `kit_feedback_screenshot_remove` | Remove screenshot | Feedback form |
| `kit_feedback_details` | Include technical details | Feedback form |
| `kit_feedback_details_help` | App version, phone model and the app’s recent logs, to help fix problems. No contacts, files or messages. | Feedback form |
| `kit_feedback_details_see` | See what’s sent | Feedback form |
| `kit_feedback_preview_title` | What’s sent | The report preview |
| `kit_feedback_problem_included` | The report of the app’s last crash (%1$s) is included. | Feedback form, after a crash |
| `kit_feedback_github_note` | This opens a public issue on GitHub. Logs are left out. | Feedback form, GitHub only |
| `kit_feedback_send` | Send | Feedback form |
| `kit_feedback_sending` | Sending… | Feedback form |
| `kit_feedback_sent` | Thanks! Your feedback was sent. | Webhook sent (View screen) |
| `kit_feedback_failed` | Couldn’t send it. Check your connection and try again. | Webhook failed |
| `kit_feedback_no_mail_app` | No email app found. Please write to %1$s | No mail app |
| `kit_feedback_no_browser` | No browser found to open the page. | GitHub, no browser |
| `kit_feedback_mail_details` | Technical details are in the attached file %1$s. | Feedback mail |
| `kit_feedback_crash_title` | Sorry, the app closed unexpectedly | Crash prompt |
| `kit_feedback_crash_title_anr` | Sorry, the app stopped responding | Crash prompt, after an ANR |
| `kit_feedback_crash_message` | A report helps us fix it. You can see everything in it before it’s sent. | Crash prompt |
| `kit_feedback_crash_report` | Send report | Crash prompt |
| `kit_more_apps` | More apps from us | More apps title (`kit-promo`) |
| `kit_more_apps_from` | More apps from %1$s | More apps title, with a developer |
| `kit_get` | Get | More apps, featured dialog (`kit-promo`) |
| `kit_open` | Open | More apps, installed |
| `kit_installed_thanks` | Installed · Thanks! | More apps, installed |
| `kit_installed` | Installed | More apps row, installed |
| `kit_not_now` | Not now | Featured dialog |
| `kit_featured_title` | Try %1$s | Featured dialog, without a feed title |
| `kit_whats_new` | What’s new | What's new screen |
| `kit_whats_new_in` | What’s new in %1$s | What's new dialog |
| `kit_whats_new_empty` | Nothing to show yet. | What's new screen |
| `kit_ok` | OK | Dialogs |
| `kit_back` | Back | View screens' back arrow |
| `kit_open_source` | Open source licences | Licence screen (`kit-oss`) |
| `kit_open_source_empty` | No licence list in this build. | Licence screen (`kit-oss`) |
| `kit_licence_unknown` | Other licences | Licence screen, By licence (`kit-oss-compose`) |
| `kit_drops_starts_in` | Starts in %1$s | Card and sheet (`kit-drops`) |
| `kit_drops_days_hours` | %1$dd %2$dh | Card and sheet (`kit-drops`) |
| `kit_drops_any_minute` | Any minute now | Card and sheet (`kit-drops`) |
| `kit_drops_any_minute_short` | Any minute | Top-bar timer (`kit-drops`) |
| `kit_drops_starting` | Starting… | Card and sheet (`kit-drops`) |
| `kit_drops_left_of` | %1$d of %2$d codes left | Card and sheet (`kit-drops`) |
| `kit_drops_left` | Codes left: %1$d | Card and sheet (`kit-drops`) |
| `kit_drops_ends_in` | Ends in %1$s | Card and sheet (`kit-drops`) |
| `kit_drops_live_now` | Live now | Card and sheet (`kit-drops`) |
| `kit_drops_live` | Live | Top-bar timer (`kit-drops`) |
| `kit_drops_claimed` | All claimed. Next one soon | Card and sheet (`kit-drops`) |
| `kit_drops_code_ready` | Your code is ready | Card and sheet (`kit-drops`) |
| `kit_drops_over` | This drop is over | A short message (`kit-drops`) |
| `kit_drops_join` | Join | Card button (`kit-drops`) |
| `kit_drops_claim` | Claim | Card button (`kit-drops`) |
| `kit_drops_get_code` | Get code | Card button (`kit-drops`) |
| `kit_drops_my_code` | My code | Card button (`kit-drops`) |
| `kit_drops_join_on` | Join on %1$s | Sheet button (`kit-drops`) |
| `kit_drops_claim_on` | Claim on %1$s | Sheet button (`kit-drops`) |
| `kit_drops_get_my_code` | Get my code | Sheet button (`kit-drops`) |
| `kit_drops_getting_code` | Getting your code… | Sheet button (`kit-drops`) |
| `kit_drops_try_again` | Try again | Sheet button (`kit-drops`) |
| `kit_drops_failed` | Couldn’t get your code. Many people may be asking at once. | Sheet (`kit-drops`) |
| `kit_drops_redeem` | Redeem on Google Play | Sheet button (`kit-drops`) |
| `kit_drops_step_join` | Join us on %1$s | Sheet (`kit-drops`) |
| `kit_drops_step_claim_there` | Claim your code there | Sheet (`kit-drops`) |
| `kit_drops_step_claim_on` | Claim your code on %1$s | Sheet (`kit-drops`) |
| `kit_drops_step_claim_at_start` | Claim your code when it starts | Sheet (`kit-drops`) |
| `kit_drops_step_come_back` | Come back at the start and get your code here | Sheet (`kit-drops`) |
| `kit_drops_step_get` | Tap Get my code | Sheet (`kit-drops`) |
| `kit_drops_step_redeem` | Redeem it on Google Play | Sheet (`kit-drops`) |
| `kit_drops_step_yours` | This code is yours, and it stays here | Sheet (`kit-drops`) |
| `kit_drops_step_filled_in` | Tap Redeem, the code is filled in | Sheet (`kit-drops`) |
| `kit_drops_code_label` | Your code | Sheet (`kit-drops`) |
| `kit_drops_copy` | Copy | Sheet (`kit-drops`) |
| `kit_drops_copied` | Code copied | A short message (`kit-drops`) |
| `kit_drops_hide` | Hide this drop | Sheet (`kit-drops`) |
| `kit_drops_hide_code_title` | Hide this drop and its code? | Asking before a code is hidden (`kit-drops`) |
| `kit_drops_hide_code` | Redeem the code or copy it first. It won’t be shown here again. | Asking before a code is hidden (`kit-drops`) |
| `kit_drops_hide_yes` | Hide | Asking before a code is hidden (`kit-drops`) |
| `kit_drops_cancel` | Cancel | Asking before a code is hidden (`kit-drops`) |
| `kit_drops_turn_off` | Turn off alerts | Sheet (`kit-drops`) |
| `kit_drops_alerts_off` | Code drop alerts are off | A short message (`kit-drops`) |
| `kit_drops_alerts` | Code drop alerts | Settings rows, notification channel (`kit-drops`) |
| `kit_drops_alerts_help` | When free codes are coming, and the reminders you asked for | Settings rows, notification channel (`kit-drops`) |
| `kit_drops_have_code` | I have a code | Settings rows (`kit-drops`) |
| `kit_drops_have_code_help` | Redeem it on Google Play | Settings rows (`kit-drops`) |
| `kit_drops_remind` | Remind me at the start | The bell, for TalkBack (`kit-drops`) |
| `kit_drops_remind_on` | Reminder is on | The bell, for TalkBack (`kit-drops`) |
| `kit_drops_reminder_on` | We’ll remind you: %1$s | A short message (`kit-drops`) |
| `kit_drops_reminder_off` | Reminder off | A short message (`kit-drops`) |
| `kit_drops_notice_now` | Starting now. First come, first served. | The reminder (`kit-drops`) |
| `kit_drops_notice_any_minute` | It can start any minute, until %1$s. First come, first served. | The reminder (`kit-drops`) |
| `kit_drops_open_place` | Open %1$s | The reminder (`kit-drops`) |

The promo strings stay in `kit`, so overrides and `R.string.kit_get` work whether or not the app takes `kit-promo`. A language the kit doesn't ship falls back to English; add a `values-xx/strings.xml` with the same names to your app and the kit speaks it.

## 12. Before you ship

- **Update JSON** hosted and reachable over HTTPS; bump `latestVersionCode` with every release, after the Play rollout reaches everyone (or the dialog sends people to a Play page that still has the old version).
- **Promo feed** hosted; icons at 192 to 512 px square. The Play listing's icon URL works.
- **Play Console "What's new"** filled in for every release if the Play source is used, or the release-notes JSON updated.
- **`keep.xml`** in place, or the licence list disappears from release builds.
- **Play in-app updates and review** can only be tested from a Play track (internal testing is enough), with an account on that track and a higher versionCode live.
- **Feedback and Play's Data safety form**: with `FeedbackSend.Email` or `GitHub` the user sends the message themselves, from their own app, after seeing it, so nothing is collected by the app. With `FeedbackSend.Webhook`, the app sends it to you: declare *App info and performance* (crash logs, diagnostics), *Device or other IDs* only if your `extras` include one, the user's email if the form asks for it, and *Photos* for screenshots, as collected, optional and for app functionality. Send your address a test mail from a release build before you ship.
- **Code drops**: look at every state with `drops.sample`, try a reminder on a real phone, and with a Google Sheet run its [live check](drops-sheet/README.md#6-try-it-before-the-day). With `codes`, declare the random number in the Data safety form ([section 10](#permissions-and-privacy)).
- **Dark mode**: with Compose, `SyncKitTheme()` sits inside the theme block, so it sees the dark colour scheme.

## 13. The sample app

`./gradlew :sample:installDebug` puts "Sample App" on the phone: a Material You app laid out the Now in Android way, with the wallpaper's colours on Android 12 and up (a branded teal on older phones), a top app bar, and bottom navigation between four tabs. It needs no server of its own: the update file and the release notes are sample text shipped in `sample/src/main/assets/` (the update file offers 1.2 to this 1.1 build, so the update dialog shows), the promo feed is the real Trilokia one with its icons shipped as assets (apps already installed on the phone are left out), and the "GitHub commits" switch on the What's new tab reads a public repo.

| Where | Shows |
| --- | --- |
| Home: "More apps from us" row | `MoreAppsRow` |
| Home: Check Play for updates | `updates.play.checkNow`, reports the result in a toast |
| Home: Prompt style | Dialog, bottom sheet or snackbar for the two prompts below |
| Home: Update available | `UpdatePrompt` with the bundled update file, in the chosen style |
| Home: Rate this app | `ReviewAsk`, always due here: our prompt (in the chosen style), then Play's sheet or the Play listing for 4–5 stars, the feedback form for 1–3 |
| Home: This version's notes | `whatsNew.showDialog`, forced, so it shows every time |
| Home: Code drops | Every state of a drop (debug builds): `DropChip`, `DropCard`, `DropCardView`, a card drawn by the app, `DropSettings`, `communityLink()`, and the sheet once per live drop |
| Home: Send feedback | `FeedbackScreen` on a page of its own; mail goes to `feedback+sample@example.com` with the report attached |
| Home: Crash the app | Throws; the next start shows `CrashReportPrompt`, and the report carries the stack trace and the logcat of the crash |
| Home: Custom look | A switch between the kit's dialogs in a `PromptDefaults.style(…)` of the sample's own and every prompt drawn by the app through its `content` slot; an update-state card and a rating card built from the state holders |
| Home: the View rows | `promos.openList`, `whatsNew.openList`, `OpenSource.open`, `feedback.open`: the plain-View screens in the app's colours |
| More apps tab | `MoreAppsList`, every layout, with a switch to show or hide the apps the phone already has |
| What's new tab | `WhatsNewList` on the bundled notes, or on a GitHub repo's commits |
| Licences tab | `OpenSourceScreen`, every layout |

The recordings at the top of this page are this app. The update dialog, the featured-app dialog and the automatic what's-new dialog appear on launch when they are due. Flip the phone's dark mode, or change the wallpaper, to see every screen follow: `SampleTheme` in the sample is the whole theme setup, `SyncKitTheme()` inside it is what carries the colours to the View screens.

## 14. Build and test

```sh
./gradlew :kit:testDebugUnitTest      # unit tests: real update JSON, real Play pages and GitHub answers, the review and what's-new rules, the feedback report and scrubbing
./gradlew :kit-promo:testDebugUnitTest  # the promo rules on the real template feed and the sample's bundled copy
./gradlew :kit-oss:testDebugUnitTest  # the licence text reflow on a real aboutlibraries.json, the name order
./gradlew :kit-drops:testDebugUnitTest  # the drop rules on real files, claiming a code over HTTP, the links
node --test drops-sheet/test/code.test.mjs   # the Google Sheet script, on a Sheet in memory
./gradlew :sample:installDebug        # the sample app
./gradlew publishToMavenLocal         # the eight library modules into ~/.m2
```

Tag the repo (`v3.2.1`, matching `version` in the root `build.gradle.kts`) to publish a release through JitPack; [jitpack.yml](jitpack.yml) builds it with JDK 17.

## License

Apache 2.0, see [LICENSE](LICENSE).
