# Changelog

## 3.2.1

- **Fixed: the steps in a crash report.** When an app crashed while the kit was saving the steps written with `feedback.log(...)`, the last steps could be listed twice, or be missing from the report after the crash. Since 3.1.0. Each step is now saved once, whichever thread gets there first. No other changes.

## 3.2.0

Promo code drops, in two new modules. Nothing changes for an app that doesn't add them; the version is all a 3.1 app changes.

- **`Drops`** (in `kit-drops`): one small public `drops.json` (or the same text from a `source`) says when codes are given away and where. The kit picks the one drop to show, counts down, and works out coming, live, all claimed and over on the phone. The last good file stays when a new one can't be read, and the file is read only while the app is on screen.
- **Two ways to claim:** `claim`, any https link, opened in the Telegram, Discord, WhatsApp or Reddit app when it is there; or `codes`, an address that gives each phone one code inside the app, with Copy and "Redeem on Google Play". Asking again gives the same code.
- **`drops-sheet/`:** a ready Google Sheet script that gives out the codes of Play Console's CSV, a setup guide, and a check to run against your own Sheet.
- **Parts:** `DropCard`, `DropChip`, `DropSheet` and `DropSettings` in `kit-drops-compose`, each with a `content` slot to draw it yourself and `DropDefaults.style(…)`; `DropCardView` and `drops.showSheet(activity)` for View apps.
- **A reminder** at the start, only for someone who taps the bell. The notification permission is asked then. No exact-alarm permission.
- `kit-drops` adds `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` and a `<queries>` entry for `tg:` links. `kit` and `kit-compose` add nothing new.
- `drops.sample` shows every state in a debug build of your own app.
- 54 new `kit_drops_*` strings, in English and Hindi.
- Sample: a "Code drops" screen with a switch for every state.

## 3.1.0

Feedback and bug reports. Nothing changes for an app that doesn't use them; the version is all a 3.0 app changes.

- **`Feedback`** (in `kit`, package `inc.trilokia.publishly.kit.feedback`): a form with Problem / Idea / Question / Other, a message, a screenshot from the photo picker (no permission), "Include technical details" and "See what's sent". It sends a text report: the app (version, debug or release, where it was installed from, install and update dates, how long it has run), the device (model, phone / tablet / TV / Fire TV / Chromebook, Android and security patch, CPU, memory, storage, screen, font scale, battery, WebView version), the app's `extras`, the last crash or freeze, the steps written with `feedback.log(...)`, and the app's own logcat. Emails, phone numbers, link queries and tokens are taken out of the technical parts (`Scrub`), tested on real logcat and stack-trace lines.
- **Three ways to send:** `FeedbackSend.Email(address, plusTag)` opens the mail app with the report and screenshot attached (`ACTION_SEND` with a `mailto:` selector, so only mail apps, and through the kit's own `FeedbackFileProvider`, so it never clashes with an app's FileProvider); `FeedbackSend.Webhook(url, headers)` posts JSON to your server; `FeedbackSend.GitHub(owner, repo)` opens a filled-in issue without the logs.
- **Several apps, one inbox:** every subject reads `[appkey] Bug · 1.4.2 (42) · #CJ-7F3A`, the ticket is also in the file name and the report, and `plusTag = true` sends each app's mail to `you+appkey@…` for one filter per app.
- **Crashes and freezes:** `catchCrashes` (on by default) writes an uncaught exception with the logcat of that moment to a file and hands it on to the handler that was there before (Crashlytics keeps working). On Android 11+, ANRs (with their thread dump) and native crashes come from `ApplicationExitInfo`. On the next start, `CrashReportPrompt(feedback)` (Compose) or `feedback.askAboutLastProblem(activity)` (View) asks once to send a report.
- **Screens:** `FeedbackScreen(feedback, onDone = …)` in `kit-compose` (with `rememberFeedbackState` to draw it yourself), `feedback.open(activity)` for the plain-View `FeedbackActivity` in the app's colours.
- **`ReviewAsk(feedback = …)`:** a 1–3 star rating opens the feedback form with the rating shown. `feedbackEmail` alone works as before.
- 30 new `kit_feedback_*` strings, in English and Hindi.
- `kit-compose` now depends on `androidx.activity:activity-compose`, for the photo picker.
- Sample: a "Feedback and bug reports" group on Home (the Compose form, and a "Crash the app" row that shows the after-crash prompt on the next start), the View form among the View rows, and low ratings now open the form.

## 3.0.0

The one change an app that shows "More apps" must make: add `implementation("com.github.Trilokia.publishly-android:kit-promo-compose:v3.0.0")` (Compose; it brings `kit-promo` with it) or `implementation("com.github.Trilokia.publishly-android:kit-promo:v3.0.0")` (View). Classes, packages, strings and behaviour are unchanged. Apps without "More apps" change nothing but the version, and lose the package visibility they never used. Found when Card Juggler, a privacy-first app that uses the kit only for updates and review, showed the launcher query in its merged manifest.

- **Breaking: "More apps" moved to its own modules, and `kit` no longer sees other apps.** `kit` declared a `<queries>` block for every app with a launcher icon, and manifest merging copied it into every app that used the kit, so all of them could see most of the phone's installed apps. Only "More apps" needs it (`AppPromos.isInstalled()` and `launch()`). `AppPromos`, `PromoApp`, `PromoFeed`, `FeaturedPromo`, `PromoIcons` and `MoreAppsActivity` are now in `kit-promo`, with that `<queries>` block and the `MoreAppsActivity` entry in its manifest. `MoreAppsRow`, `MoreAppsList`, `FeaturedPromoDialog`, `rememberFeaturedPromoState`, `PromoIcon`, `MoreAppsStyle` / `MoreAppsDefaults` and the rest of `MoreApps.kt` are in `kit-promo-compose`, which depends on `kit-promo` and `kit-compose`. An app with `kit` and `kit-compose` alone gets no `<queries>` from the kit; checked on the merged manifest of a test app, and CI now fails if `kit` or `kit-compose` declares one.
- The promo strings (`kit_more_apps`, `kit_get`, `kit_open`, `kit_not_now`, …) stay in `kit`, so overrides, translations and `R.string.kit_get` in your own prompts keep working.
- `KitNetwork` and `PromptTextButton` are public, marked `@RestrictTo(LIBRARY_GROUP)`, so `kit-promo` and `kit-promo-compose` share them; they are not for app code.
- `kit-compose` no longer depends on the Material icons (only the "Installed" check mark used them; it moved to `kit-promo-compose`).
- The manifest comment no longer claims the query is needed to open the Play Store: starting an activity isn't filtered by package visibility.
- Sample: depends on `kit-promo-compose`; Convert+ is in the bundled feed, with its icon. The promo tests follow the real feed (nine apps).

## 2.1.0

The one change a 2.0 Compose app must make: if it shows `OpenSourceScreen`, add `implementation("com.github.Trilokia.publishly-android:kit-oss-compose:v2.1.0")` (it brings `kit-oss` with it). View apps change nothing. Four fixes to the licence list, found when Gamers GLTool Pro (a Java, View app) adopted 2.0.1:

- **Breaking for Compose apps:** `OpenSourceScreen` (and `OpenSourceStyle`, `OpenSourceLayout`, `LicenceDialog`, `rememberLibraries`) moved to a new `kit-oss-compose` module, with the same package name. `kit-oss` keeps `OpenSource`, `OpenSourceActivity` and AboutLibraries core only, with no Compose: before, it pulled Compose UI, Material 3 and AboutLibraries' Compose list in at runtime even for apps that only call `OpenSource.open()`, so the AboutLibraries plugin listed all those Compose artifacts in a View app's licences (R8 strips every Compose class from the release, so the list named libraries the app didn't ship).
- **Licence text reflowed for a phone.** SPDX texts are hard-wrapped at about 72 columns, so every line wrapped again into ragged half lines. `LicenceText.reflow` (public, pure Kotlin) joins each paragraph into one line and keeps titles, "Version 3, 29 June 2007", addresses and lists of short lines as they are; no word is lost or reordered. Tested on every text of a real `aboutlibraries.json` (Apache-2.0, MIT, GPL-2.0 with the Classpath Exception, LGPL-3.0, OFL-1.1). Both screens use it.
- **The website link is inside the scrolling text,** its first line, in both dialogs. As a neutral button under OK it was cut off by the dialog's rounded bottom edge on long texts (LGPL + GPL, 42k characters, API 35, 1080x2400). Checked with MIT and LGPL at font scale 1.0 and 1.3, light and dark.
- **The list sorts by name as people read it:** case-insensitive and locale-aware (`java.text.Collator`, PRIMARY strength), tie-broken by `uniqueId`, in `OpenSource.libraries()` (so `OpenSourceActivity`, `OpenSourceScreen` and the By licence groups alike). Before, `libadb-android`, `spake2-java` and `sun-security-android` came after every capitalised name. `OpenSource.byName()` and `OpenSource.nameOrder()` are the comparators, for your own UI.
- Sample: depends on `kit-oss-compose`.

## 2.0.1

- Each published module's POM carries its own name ("Publishly Kit", "Publishly Kit Compose", "Publishly Kit OSS"), a description, the project URL, the Apache 2.0 licence and the source link. Before, JitPack filled every `<name>` with "Trilokia/publishly-android", so apps that build their licence list from POMs showed the library two or three times under one name. No code changes.

## 2.0.0

The one change a 1.x app must make: if it shows the open source licence list, add `implementation("com.github.Trilokia.publishly-android:kit-oss:v2.0.0")`. Everything else compiles and looks as before.

- **Breaking:** `OpenSource`, `OpenSourceActivity` and `OpenSourceScreen` moved to a new `kit-oss` module, with the same package names, so `kit` no longer carries AboutLibraries for apps with a licence screen of their own. The three `kit_open_source*` / `kit_licence_unknown` strings moved with them. `KitScreen` (the View screens' theme and top bar) is public now, so a second module, or your own View screen, can use it.
- **Draw the prompts yourself:** every prompt takes an optional `content` lambda, and with one the kit draws nothing of its own, only the logic (when to show, what each button does, marking shown and dismissed): `ReviewPrompt(reviewAsk) { s -> … }` (also `ReviewPromptDialog`, `ReviewPromptSheet`) with a `ReviewPromptState` (`stars`, `setStars()`, `title`, `message`, `hint`, `confirmLabel`, `confirm()`, `later()`, `never()`, `starLabel(n)`); `UpdateFlow(updates) { info, cancelable, onUpdate, onLater -> … }` and `UpdatePrompt(info, onDismiss = …) { … }`; `UpdateReadyBar(updates) { onRestart -> … }`; `FeaturedPromoDialog(promos) { featured, onGet, onNotNow -> … }`; `WhatsNewDialog(whatsNew) { notes, onClose -> … }`. The state holders behind them, for a prompt that isn't a dialog: `rememberReviewPromptState`, `rememberUpdateFlowState`, `rememberFeaturedPromoState` (with `never()`), `rememberWhatsNewDialogState` (with `show(notes)` for a Settings row). Without a lambda nothing changes; the 1.x calls (`UpdateFlow(updates) { settled = true }`, `UpdatePrompt(info) { … }`) still pick the old functions.
- **The kit's dialogs in your style:** every prompt takes `style = PromptDefaults.style(…)` (container, title and body colours, accent for buttons and stars, shape, type; the sheet and the restart bar have their own entries), the way the lists take `MoreAppsDefaults.style(…)`. With no arguments it is the look the kit has always had.
- **One update state:** `Updates.state` and `PlayUpdates.state` are `StateFlow<UpdateState>` (`Idle`, `Checking`, `UpToDate`, `Downloading(bytes, total)` with `fraction`, `Downloaded`, `ServerUpdate(info)`, `Failed(reason)`), Play first and the JSON file when Play can't answer, download progress included. `suspend fun checkNow(): UpdateState` on both, for a "Check for updates" row (it waits for Play's screen to close); `JsonUpdates.checkState()`. The `downloaded` flow and the callback `checkNow { }` work as before.
- **Promo icons offline:** the feed's `icon` can be a file in the app, `"asset:promo/x.webp"`, with `iconUrl` as the web backup (`PromoApp.iconFallbackUrl`). `rememberPromoIcon(app)`, `PromoIcon(app)` and `PromoIcons.load(context, app)` try the sources in order; an icon already in memory is there on the first frame. Server feeds can keep web icons only.
- **No INTERNET permission:** an app that removes it (`tools:node="remove"`) gets no fetches and no warnings; the permission is read once per process and the update file, promo feed, icons and what's-new sources answer from their bundled copies and caches. Play's update and review still work.
- **Text:** every piece of text comes from a `kit_*` string resource, in English and Hindi, and the README lists them with how to override. New `kit_review_star` ("%1$d of 5 stars") labels each star for TalkBack; the licence dialog's OK is `kit_ok` instead of Android's.
- Sample: a "Custom look" screen (Home → Draw it yourself) with a switch between the kit's dialogs in a style of the sample's own and every prompt drawn by the app through the slots, plus an update-state card and a rating card built from the state holders; the bundled feed ships the real icons as assets.

## 1.1.0

- **Changed default:** the "More apps" row and list now keep the apps the phone already has, after the others, with an "Installed · Thanks!" label and an Open button that launches the app (the Play page when it has no launcher screen). `showInstalled = false` on `MoreAppsRow` / `MoreAppsList` keeps the old behaviour. `AppPromos.apps()` and the featured dialog are unchanged: the featured dialog never promotes an installed app.
- `AppPromos.allApps()` returns every feed app with its installed flag, `AppPromos.launch()` opens an installed one; `arrange()` is the ordering rule, with tests.
- The `row` / `item` overrides of the lists now receive the installed flag.
- `MoreAppsDefaults.style()`: `showInstalledLabel`, `installedContainer`, `installedContent`.
- The lists can carry your name: "More apps from Trilokia Inc." from `AppPromos(developerName = …)` or a top-level `"developer"` in the feed, "More apps from us" without one. `rememberMoreAppsTitle(promos)` and `promos.title()` give the same title for your own screens; the View screen uses it too.
- The review prompt's bottom sheet puts its main button ("Rate on Play" / "Send feedback") on its own full-width line, so it no longer wraps at larger font sizes.
- Hindi translations of every user-facing string (`values-hi`).

## 1.0.0

- First release: in-app updates (Play first, a JSON file as the fallback), a review prompt that asks you first with animated stars and a feedback mail for low ratings, your other apps from a JSON feed, What's new from Play / JSON / GitHub / bundled notes, open source licences from the build, one theme for Compose and View screens. Dialog, bottom-sheet and snackbar prompts; list, grid, cards and compact layouts; a style object for every element.
