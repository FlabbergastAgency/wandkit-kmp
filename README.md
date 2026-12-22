# WandKit KMP

This is the Compose Multiplatform SDK for WandKit.

This README covers:
- SDK setup
- event tracking
- form rendering
- feedback and screenshot reporting
- Compose UI host setup
- available configuration

## Modules

- `wandkit-core`: SDK configuration, identity, and event tracking
- `wandkit-ui-compose`: Compose host and UI for rendering forms

## What You Can Configure

`WandKitConfig` currently supports:

- `apiKey`: your WandKit API key
- `isDebugLoggingEnabled`: enables SDK debug logging
- `apiBaseUrl`: overrides the API host (events, forms, referrals, feedback sessions); `null` uses production
- `feedbackWebUrl`: origin the feedback web app is served from, for pointing a build at a staging deployment (see [Feedback](#feedback))
- `feedbackTheme`: styling for the feedback web app (see [Theming](#theming))
- `screenshotReporting`: turns a screenshot into a "Report a problem?" prompt (see [Screenshot reporting](#screenshot-reporting))
- `debugAttachmentsProvider`: supplies extra files (logs, JSON dumps) uploaded alongside a screenshot report, for your team's eyes only (see [Debug attachments](#debug-attachments))
- `sessionReplay`: records the last minute of frames, touches and events and attaches it to a screenshot report (see [Session replay](#session-replay))
- `accessGate`: opts into invite gating, a blocking "enter your invite code" screen at launch (see [Invite gating](#invite-gating))

Example:

```kotlin
WandKitConfig(
    apiKey = "your_api_key",
    isDebugLoggingEnabled = true,
)
```

## Projects, environments and API keys

Use one WandKit project per product. Its environments (production, staging, ...) live inside the project, and each environment has one application per platform. Create an SDK key per application on the dashboard's Apps & environments page, and give every build the key of its own application: a staging build uses the staging application's key, so its users, events and posts stay in the staging environment and never mix with production.

The SDK reports the build's own identifier with its requests (the Android application id, or the iOS bundle identifier) and the platform as `android` or `ios`. The backend uses the identifier to fill in the application's package name or bundle id the first time it sees it, and to warn in the dashboard when a key is used from a different app. A key created before applications existed keeps working: the backend works out the application from the reported platform.

## Setup

Add the SDK modules to your app:

```kotlin
implementation("agency.flabbergast.wandkit:core:<version>")
implementation("agency.flabbergast.wandkit:ui-compose:<version>")
```

Configure WandKit must be called before calling other WandKit methods.

### Android

```kotlin
WandKit.configure(
    config = WandKitConfig(
        apiKey = "your_api_key",
        isDebugLoggingEnabled = true,
    ),
    context = applicationContext,
)
```

### Common

```kotlin
WandKit.configure(
    config = WandKitConfig(
        apiKey = "your_api_key",
        isDebugLoggingEnabled = true,
    ),
)
```

## Languages

WandKit's own screens (invite gate, "Report a problem?" card, survey buttons, error states) ship in English and Croatian, and follow the app's language. If your app has its own language picker, pass the language:

```kotlin
WandKitConfig(
    apiKey = "your_api_key",
    isDebugLoggingEnabled = false,
    locale = "hr",
)

// Later, if the app changes language without restarting its activities
WandKit.setLocale("en")
```

On Android, "the app's language" is the language WandKit's resources resolve to, so it is the phone's language unless the app limits it: an app that doesn't ship Croatian should set `androidResources.localeFilters` or pass `locale = "en"`, or a Croatian phone gets Croatian WandKit screens. On iOS it is the language iOS picks for the app's own bundle, so an app without Croatian keeps WandKit in its own language. A language WandKit doesn't ship yet falls back to English.

An app with its own language picker that ships as an App Bundle should turn off language splits (`bundle { language { enableSplit = false } }`); otherwise Play installs only the phone's language, and `locale = "hr"` on a non-Croatian phone shows English.

Text you write in the dashboard (gate title and message, surveys, forms) is shown as you wrote it.

## Identify A User

When the user signs in, identify them - and again on every launch while they are signed in, since the SDK keeps the user id in memory only:

```kotlin
WandKit.identify(userId = "user_123")
```

You can also suggest a display name for the user:

```kotlin
WandKit.identify(userId = "user_123", displayName = "Jane")
```

`displayName` is only a suggestion: it is shown on the user's feedback posts until they set their own name in the feedback UI, and re-identifying with a new name updates the suggestion but never overwrites a name the user has already set themselves. Passing `null` (the default) leaves any previously suggested name untouched (for the same user - identifying a different user never carries the previous user's suggestion over).

When the user signs out, clear them. **Always call this on sign-out**, or the next person to use the device is counted as the previous user:

```kotlin
WandKit.clearUser()
```

### Anonymous users and sign-in

- **Before sign-in, the install is one anonymous user.** Events carry no user id (the SDK never makes one up), only a device id that the SDK keeps in the app's storage (`SharedPreferences` on Android). Every launch is the same anonymous user on the dashboard, and per-user logic (event counts, form triggers and cooldowns) adds up across launches.
- **Signing in merges that history into the user.** The first event after `identify(...)` carries both ids. The backend then moves the anonymous user's events, counters and form history - and the invite code it claimed, if the app is gated - onto the identified user, and the anonymous user disappears from the dashboard. From then on that device id belongs to the user, so what the app sends at the next launch before it calls `identify(...)` again still counts as them.
- **`clearUser()` starts a fresh anonymous user.** It replaces the device id with a new one, so whoever uses the app next starts with a clean history instead of being counted as the previous user. If nobody was signed in it changes nothing, so calling it on every signed-out launch is fine.
- **Switching accounts works the same way.** `identify(...)` with a different user than the one the device id belongs to starts a fresh device id first. Identifying the same user again changes nothing.
- User ids are compared trimmed: `identify(" user_123 ")` is the same user as `identify("user_123")`.
- **A blank id is not a sign-out.** `identify("")` (or a whitespace-only id) sends events anonymously but leaves the device id and its link alone, so an app that passes `user?.id ?: ""` on every launch before its user has loaded does not get a new anonymous id per launch. The flip side: an app that "signs out" with `identify("")` keeps counting as the previous user. Call `clearUser()` on sign-out.

The install id (`WandKit.installId`, used for referrals and the invite-code cap) never changes - not on sign-in, sign-out, account switch or an API-key change. The device id and which user it belongs to survive relaunches and API-key changes too. A reinstall or "Clear data" resets all of them.

## Track Events

Send events with a name and optional string properties:

```kotlin
WandKit.event(
    name = "checkout_started",
    properties = mapOf(
        "plan" to "pro",
        "entry_point" to "pricing_screen",
    ),
)
```

You can also provide a custom event timestamp:

```kotlin
WandKit.event(
    name = "signup_completed",
    occurredAt = occurredAt,
)
```

## Referrals

The SDK also supports creating and redeeming referral links and codes.

### Create A Referral Link

Identify the current user first, then create a referral for a campaign:

```kotlin
WandKit.identify(userId = "user_123")

val referral = WandKit.invite(
    userId = "user_123",
    campaign = "samplecampaign",
)

val referralUrl = referral?.url
```

`WandKit.invite(...)` returns `ReferralInfo?`. Use `ReferralInfo.url` as the shareable referral link.

You can also pass optional string properties:

```kotlin
val referral = WandKit.invite(
    userId = "user_123",
    campaign = "samplecampaign",
    properties = mapOf(
        "source" to "profile_screen",
    ),
)
```

### Inspect A Referral

If you have a referral short path, you can fetch its metadata:

```kotlin
val referral = WandKit.getReferral(path = "abc123")
```

`WandKit.getReferral(...)` returns `GetReferralResponse?`.

### Track An Inviter's Progress

How far an inviter is toward their reward - what drives an in-app
"3 of 5 friends joined" meter:

```kotlin
val progress = WandKit.getReferralProgress(
    userId = "user_123",
    campaign = "samplecampaign",
)

val joined = progress?.convertedCount
val goal = progress?.reward?.threshold
```

`WandKit.getReferralProgress(...)` returns `ReferralProgress?`, and `null` when the
campaign does not exist or this inviter has no referral yet - call
`WandKit.invite(...)` first.

`convertedCount` is what counts toward the reward: claims that went on to sign up.
`claimedCount` is the larger number of installs that merely entered the code.

### Detect Which Referral An Install Came From

Ask the backend which referral this install probably came from. **Nothing is bound
by this** - the returned code is meant to be offered back to the user to confirm or
replace, and `redeemCode` is what actually claims it:

```kotlin
val detection = WandKit.detectReferral()
val prefill = detection?.code
```

Fingerprint accuracy decays quickly and the server-side match window is short, so
detection has to run early - long before the user has agreed to anything. Call this
right after `configure`:

```kotlin
WandKit.detectReferralOnFirstLaunchIfNeeded()
```

It runs once per install, in the background, and persists the result. Read it back
whenever your UI is ready:

```kotlin
val detection = WandKit.detectedReferral
```

A transient failure does not count as an attempt, so the next launch retries - a
dropped attempt costs an inviter a referral they earned. Retries are capped, and
a permanent failure (a rejected key, an unreadable response) gives up at once, so
an install that can never get an answer stops fingerprinting rather than
re-sending on every launch.

`redeemCode` clears the detection on success, since the question it exists to
answer has been answered. If the user dismisses the prefilled code instead, clear
it yourself:

```kotlin
WandKit.clearDetectedReferral()
```

### Redeem A Referral Code

Redeem a code, whether the user typed it or confirmed a detected one:

```kotlin
val match = WandKit.redeemCode(code = "INVITE_CODE")
```

`WandKit.redeemCode(...)` returns `ReferralMatch?`. This is the only call that
creates a claim.

### Report Conversions From Your Own Backend

`WandKit.installId` is this device's install ID, the same one `redeemCode` claims
with, and it is stable across launches. Forward it to your own backend so it can
report referral conversions server-to-server:

```kotlin
myBackend.reportReferralAttribution(wandkitInstallId = WandKit.installId)
```

### Match An Install Referral

You can also ask the SDK to read the install referral code from the platform provider and redeem it:

```kotlin
val match = WandKit.matchReferral()
```

`WandKit.matchReferral()` returns `ReferralMatch?`.

Note that this predates `detectReferral()` and claims the referral immediately,
without asking the user. Prefer detection unless you specifically want the old
auto-claim behaviour.

### Install Referral Code Provider

Important: if you want to use the install referral code provider, you must pass `context` when calling `WandKit.configure(...)` on Android.

Without `context`, the SDK cannot create the Android install referrer client, so `WandKit.getInstallReferralCode()` and `WandKit.matchReferral()` will not be able to read the install referral code.

The SDK exposes the raw install referral code lookup as well:

```kotlin
val installReferralCode = WandKit.getInstallReferralCode()
```

Required Android setup:

```kotlin
WandKit.configure(
    config = WandKitConfig(
        apiKey = "your_api_key",
        isDebugLoggingEnabled = true,
    ),
    context = applicationContext,
)
```

On Android, this uses the Play Install Referrer API and extracts the `referral_code` query parameter from the install referrer payload.

`WandKit.matchReferral()` uses this provider internally. If a referral code is available, it redeems that code automatically.

On iOS, the install referral code provider is currently not implemented and always returns `null`. Because of that:

- `WandKit.getInstallReferralCode()` returns `null` on iOS
- `WandKit.matchReferral()` also returns `null` on iOS unless install referral support is implemented there later

## Feedback

`WandKit.presentFeedback()` opens the feedback screen - the feed, the composer, and the roadmap - on top of whatever is currently visible:

```kotlin
WandKit.presentFeedback()
```

It uses whichever user `identify(...)` last named. Without one the session is anonymous, which the backend makes **read-only**: the user can read the feed and the roadmap but not post, comment, or vote. Nothing errors and nothing is hidden - the web app simply renders without the write actions.

When a display name was suggested via `identify(...)`, it appears on that user's posts and is editable by the user right in the feedback UI - editing it there does not change what your app passed to `identify(...)`, and future calls to `identify(...)` will not overwrite a name the user has set for themselves.

Open straight on the new-post composer, optionally seeded with something the user already typed elsewhere in your app:

```kotlin
WandKit.presentFeedback(
    startAt = WandKitFeedbackScreen.Composer(
        WandKitComposerPrefill(description = "It crashes when…"),
    ),
)
```

`WandKitComposerPrefill` can also pre-select the type and attach an image - say, a screenshot your own "report a bug" button captured:

```kotlin
WandKit.presentFeedback(
    startAt = WandKitFeedbackScreen.Composer(
        WandKitComposerPrefill(
            type = WandKitPostType.BUG,
            attachments = listOfNotNull(WandKitComposerAttachment.image(bitmap)),
        ),
    ),
)
```

`WandKitComposerAttachment.image(bitmap)` is an Android helper: it JPEG-encodes the bitmap, downscaled to 2000 px on the long edge, and returns `null` only if the image can't be made to fit the SDK's payload cap. A `type` the project has disabled is ignored by the composer.

The screen itself is a WandKit-hosted web app rendered in a WebView, inside an Activity the SDK declares in its own manifest - there is nothing to add to yours. It changes when WandKit ships, not when your app does.

**Android only.** The iOS targets of this library log a warning and do nothing; use the native WandKit iOS SDK there.

For custom launching - a notification tap, a deep link handler, anywhere else that already holds a `Context` - build the `Intent` yourself instead of going through `presentFeedback`:

```kotlin
val intent = WandKit.feedbackIntent(context, startAt)
context.startActivity(intent)
```

### Theming

Style the feedback web app with `feedbackTheme` at configure time. It is serialized into the webview and applied as CSS custom properties.

```kotlin
WandKit.configure(
    config = WandKitConfig(
        apiKey = "your_api_key",
        feedbackTheme = WandKitFeedbackTheme(
            primaryColor = "#4F46E5",
            backgroundColor = "#FFFFFF",
            cornerRadius = 16.0,
            fontFamily = "-apple-system, system-ui, sans-serif",
            preferredColorScheme = WandKitColorSchemePreference.SYSTEM,
        ),
    ),
    context = applicationContext,
)
```

| Field | Type | Default | Notes |
|---|---|---|---|
| `primaryColor` | `String?` | `null` | Buttons, links, anything accented |
| `backgroundColor` | `String?` | `null` | Page background, also painted behind the webview so a slow first paint doesn't flash white |
| `cornerRadius` | `Double?` | `null` | |
| `fontFamily` | `String?` | `null` | A CSS font family the webview can resolve - a web-safe stack, or a font the hosted app bundles. A font that only exists inside your app will not resolve |
| `preferredColorScheme` | `WandKitColorSchemePreference` | `SYSTEM` | `LIGHT` and `DARK` also override the native chrome around the webview |

Colors are CSS hex strings (`#RRGGBB`, or `#RRGGBBAA` when translucent); the native chrome around the webview - window background, spinner - only honours the opaque form. Omit the theme entirely and the web app keeps its own defaults.

`feedbackWebUrl` overrides the origin the web app is served from, and `apiBaseUrl` the API host, for pointing a build at a staging deployment. Both take plain `http://` origins for a local stack, which also needs `android:usesCleartextTraffic="true"` (or a network security config) in your manifest.

### Screenshot reporting

Opt in at configure time and a screenshot turns into a "Report a problem?" prompt:

```kotlin
WandKit.configure(
    config = WandKitConfig(
        apiKey = "your_api_key",
        screenshotReporting = true,
    ),
    context = applicationContext,
)
```

When the user takes a screenshot, `WandKitHost()` shows a small card over your app with a thumbnail of what they just captured. The whole flow is native - there is no webview involved:

1. **Card.** "Report a problem" moves to the text box; "Not now" or tapping outside dismisses it.
2. **Composer.** The thumbnail stays visible above a plain text field ("What went wrong?"). "Send" uploads the screenshot and creates the report post directly against the API, using a short-lived posts session minted just for that send (the token never touches disk). A failure shows an inline message under the field and relabels the button "Try again"; nothing is retried automatically.
3. **Thank-you.** On success the card shows a short thank-you and auto-dismisses about 1.2 seconds later.

The report lands as a pending post (`type=bug`) in the project's triage inbox, same as anything else a user sends - the team publishes it from there. Another screenshot within two seconds of the last card is debounced rather than shown again.

Requirements:

- **Android 14+.** Uses `Activity.ScreenCaptureCallback`; earlier versions never see a card. The SDK's own manifest merges the `android.permission.DETECT_SCREEN_CAPTURE` normal permission into your app - there is no runtime prompt to wire up.
- **An identified user** (`identify(...)`). Anonymous sessions cannot post, so without one the screenshot is skipped silently rather than shown to a user who could never submit it.
- **`WandKitHost()` mounted** on the screen, the same as for survey forms.
- **`configure` called in `Application.onCreate`**, so the SDK sees the first Activity and can register its capture callback as soon as it resumes.

#### Debug attachments

Supply a `debugAttachmentsProvider` and your own files - logs, JSON dumps, anything that helps triage - go up as attachments alongside the screenshot:

```kotlin
WandKitConfig(
    apiKey = "your_api_key",
    screenshotReporting = true,
    debugAttachmentsProvider = WandKitDebugAttachmentsProvider {
        listOf(WandKitDebugAttachment(File(logDir, "app.log").readBytes(), "app.log", "text/plain"))
    },
)
```

The provider runs when the user taps Send on the report card - and again if they tap "Try again", since a retry re-runs the whole submission. It has a 10 second budget; on timeout, or if it throws, the report still goes out, just without the files (logged, not surfaced to the user). Up to 5 files are kept, 10 MB each - extra or oversize files are dropped with a warning log rather than failing the report.

These files are dashboard-only: visible to your team in the post detail, never to the end user. Mind PII in whatever you attach. When a provider is configured, the composer shows a static disclosure line under the text field ("Diagnostic logs will be included to help us fix this.") so the user knows more than the screenshot is going up; there's no per-file toggle.

`WandKitDebugAttachment.text(text, fileName)` is a shortcut for a UTF-8 text file (`text/plain; charset=utf-8`) - handy for in-memory logs you don't want to write to disk first.

What it does not do:

- **Read the gallery.** The image is read back from your app's own window via `PixelCopy`, not from Photos, so there is no permission prompt for it. `SurfaceView` content comes out black, and a window flagged `FLAG_SECURE` never triggers a callback at all.
- **Upload anything until Send.** The image stays in memory while the card or text box is open, and only leaves the device once the user taps Send.
- **Compress or otherwise transform debug attachments.** Whatever bytes the provider returns are what get uploaded.
- **Show debug attachments to the end user.** They never appear in the composer beyond the static disclosure line, and never in the end-user-facing parts of the product - only in the dashboard.
- **Fail the report over a debug attachment problem.** A slow provider, a thrown exception, or a failed upload for one file is logged and skipped; the screenshot report itself still goes out.
- **Prompt on Android 13 and below.** There is no capture callback to hook there. If you want a screenshot-report entry point on older devices, wire your own trigger to the (webview) composer directly - this deep-links to the simplified web composer, which still accepts a `type`:

  ```kotlin
  WandKit.presentFeedback(
      startAt = WandKitFeedbackScreen.Composer(
          WandKitComposerPrefill(type = WandKitPostType.BUG),
      ),
  )
  ```

### Submitting a post without UI

To collect feedback in your own screens (a thumbs-down sheet, say), create the post directly:

```kotlin
val result = WandKit.submitPost(
    text = "The map pins overlap",
    type = WandKitPostType.BUG,
    debugAttachments = listOf(WandKitDebugAttachment.text(log, "app.log")),
)
result.onSuccess { postId -> /* ... */ }
```

`text` is visible on the feedback board; `debugAttachments` are for your team only and best-effort, with the same caps as [Debug attachments](#debug-attachments). `type` is optional. The invite gate does not hold it back. The call returns a `Result` with the post id and fails for anonymous users, so call `WandKit.identify(...)` first.

### Showing a post and its votes in your own UI

To show a post as a card in your own screens (with its vote count and an upvote button), read it and set the vote directly:

```kotlin
var post by remember { mutableStateOf<WandKitPost?>(null) }
LaunchedEffect(postId) {
    post = WandKit.post(postId).getOrNull() // null on 404 or a network failure: hide the card
}

post?.let { current ->
    PostCard(
        title = current.title,
        votes = current.voteCount,
        voted = current.viewerVoted,
        voteEnabled = current.canVote,
        onVote = {
            scope.launch {
                WandKit.setVote(current.id, voted = !current.viewerVoted)
                    .onSuccess { vote -> post = current.copy(voteCount = vote.voteCount, viewerVoted = vote.viewerVoted) }
            }
        },
    )
}
```

Both calls return a `Result` and are safe to call from the main thread. `post` fails when the post is hidden, unknown or in another environment, or when the network fails. `canVote` is false while no user is identified; `setVote` then fails with `WandKitReadOnlySessionException` without sending anything, so call `WandKit.identify(...)` first. `setVote(id, true)` votes and `setVote(id, false)` takes the vote back; both are idempotent. Neither is held back by the invite gate.

### Session replay

Opt in alongside screenshot reporting and a report can carry a short replay of what led up to the screenshot:

```kotlin
WandKit.configure(
    config = WandKitConfig(
        apiKey = "...",
        isDebugLoggingEnabled = false,
        screenshotReporting = true,
        sessionReplay = WandKitSessionReplayOptions(),
    ),
    context = applicationContext,
)
```

While the app is in the foreground the SDK keeps a ring buffer of roughly the last minute (`windowSeconds = 60`, capped at `maxBytes = 4 MB`): low-resolution JPEG frames of your window (720 px long edge, captured on touch and about once a second, identical frames skipped), touches, and every `WandKit.event(...)` call. When a screenshot brings up the report card, the buffer is frozen *before* the card appears, and the composer shows an "Include a replay of the last minute" switch (on by default; `includeByDefault = false` flips that). Send with it on and the recording is uploaded as a dashboard-only `replay` attachment, played back in the post detail. The file is `wandkit-replay` v1 NDJSON - the same format the iOS SDK writes.

**Storage.** By default (`persistToDisk = true`) the frames - the only heavy part - are written to `cacheDir/wandkit-replay/` instead of being kept on the heap; memory only holds a few bytes of metadata per frame plus the touches and events. The frozen recording is streamed to a file there too and read back only at upload time. Files follow the buffer's lifetime: deleted when evicted, when the app goes to the background, after the report is sent or the card dismissed, and anything a previous process left behind is swept on the next launch. `persistToDisk = false` keeps everything in memory, like iOS.

**Masking** is applied to the recorded frame, never to your UI:

- Always: password fields.
- `maskTextInputs` (default on): `EditText`s, and Compose text fields (read from the Compose semantics tree - requires `WandKitHost()` from `ui-compose`, which screenshot reporting needs anyway).
- `maskWebViews`: `WebView`s. `maskAllText`: every `TextView` and Compose text.
- Your own: `Modifier.wandKitReplayMasked()` (or a `testTag` containing `wandkit-mask`) in Compose; a View `tag` or `contentDescription` containing `wandkit-mask`.
- The soft keyboard is a separate window the capture can't see, so a placeholder keyboard is painted where it is; what was typed is never recorded.

The recorder pauses while the app isn't in the foreground and while WandKit's own UI is up (the report card, surveys, the feedback screen, the feature-preview sheet), and records the pause as a gap the player skips. `WandKit.sessionReplayStatus` exposes frame count, buffered bytes and pause state for a debug indicator.

What it does not do:

- **Run without screenshot reporting, or below Android 14.** A replay can only be sent with a screenshot report, so the recorder doesn't start otherwise.
- **Survive the app going to the background, a crash, or a relaunch.**
- **Upload anything unless the user sends a report with the switch on.**
- **Keep the lead-up across reports.** Freezing hands the buffer to the report, so the next report's replay starts from the previous screenshot.
- **Hook into your navigation or network.** Touches come from a pass-through `Window.Callback` wrapper, events only from your own `WandKit.event(...)` calls.

## Invite gating

Restrict the whole app to invited users. When you opt in, the SDK shows a blocking screen at launch asking for an invite code, claims the code against WandKit, and hands you the code (and how many times it has been claimed) once the user is let through. Once you `identify(...)` the user, the dashboard shows which of your users came in with which code (see [Who used a code](#who-used-a-code)); enforcing anything per user is still your own backend's job.

Gating is a **local opt-in**: pass `accessGate` in `WandKitConfig` and the SDK checks the server on every launch. Leave it out (the default) and the SDK never shows the gate and never makes a gate network call - whatever the dashboard setting is, an app that never asked for gating cannot be gated. The dashboard switch then decides whether an opted-in build actually gates.

**Android only.** Requirements:

- Call `WandKit.configure(config, context)` from `Application.onCreate`, not from an Activity. That is where the SDK registers its Activity callbacks, so the gate can cover your very first Activity before its first frame. Configuring later still gates, but your first screen may flash before the gate appears.
- Include the `ui-compose` module: the gate screen (`WandKitAccessGateActivity`) lives there and is declared in its manifest, so there is nothing to add to yours. Without it the SDK logs an error and gating stays off.
- Configure with a `Context`. Without one the SDK has no persistent storage, would ask for the code on every launch, and therefore logs an error and leaves gating off.

The iOS targets of this library log a warning and never gate; use the native WandKit iOS SDK there.

```kotlin
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        WandKit.configure(
            config = WandKitConfig(
                apiKey = "your_api_key",
                isDebugLoggingEnabled = false,
                accessGate = WandKitAccessGateOptions(onStateChange = { state ->
                    when (state) {
                        WandKitAccessGateState.Checking -> Unit // Launch check in flight - the gate is already up.
                        WandKitAccessGateState.Disabled -> Unit // Gating is off. Nothing to do.
                        is WandKitAccessGateState.Blocked -> {
                            // The gate is up, asking for a code. state.reason is one of:
                            //   NoCode   - this install has never claimed one
                            //   Revoked  - a cached code was revoked since it was claimed
                            //   Expired  - a cached code expired since it was claimed
                            //   NotFound - a cached code is no longer known to the server
                            //   Offline  - couldn't reach the server, nothing cached to fall back on
                            myAuth.logOut()
                        }
                        is WandKitAccessGateState.Passed ->
                            Log.i("App", "Access pass ${state.pass.code}, claimed ${state.pass.claimCount} times")
                    }
                }),
            ),
            context = this,
        )
    }
}
```

`onStateChange` runs on the main thread for every state transition, never for a repeat of the same state - use it to log a blocked user out of your own app, and to read the code as soon as it is `Passed`.

While the gate is checking or blocked, no other WandKit UI shows: `presentFeedback()` and `presentFeaturePreview()` do nothing (the latter reports `Dismissed`), event-triggered forms are dropped and screenshots don't raise the report card. Back on the gate sends the app to the background instead of revealing it.

The screen shows the dashboard's title and message when set (English defaults otherwise), and a "Need a code?" link when the project has a help URL - point it at the page with your access-request form.

A code the server rejects keeps the gate up with an inline message above the field:

| Server answer | Message |
|---|---|
| Unknown code (404 `access_code_not_found`) | That code isn't valid. |
| Expired (409 `access_code_expired`) | That code has expired. |
| Revoked (409 `access_code_revoked`) | That code is no longer valid. |
| Used up by other installs (409 `access_code_already_used`) | This code has already been used. |
| Used up, and it came to an email address (409 `access_code_replacement_sent`) | This code was already used. We emailed a new one to the address it came to. |
| Inviter has no invites left (409 `referral_no_invites_left`) | The server's message, or: This invite has no uses left. Ask your friend for a new one. |
| Invite campaign ended, paused or not started (409 `referral_campaign_ended`) | The server's message, or: This invite is no longer available. |
| Rate limited (429) | Too many attempts. Try again in a minute. |
| Anything else | Something went wrong. Please try again. |

Codes can be limited to a number of installs in the dashboard; emailed codes (bulk send, approved access requests) work on **one install**. An install that already claimed a code can always enter it again, for example after `resetAccessGate()`.

### Invited gate

An install that arrives through a friend's invite link can be greeted by name and have the code filled in. It builds on [referral detection](#detect-which-referral-an-install-came-from): call `WandKit.detectReferralOnFirstLaunchIfNeeded()` right after `configure`, and pass `invitedTitle`:

```kotlin
accessGate = WandKitAccessGateOptions(
    onStateChange = { state -> /* ... */ },
    invitedTitle = { inviterName -> "$inviterName invited you" },
)
```

- **Title.** `invitedTitle` is called with the detected referral's `inviter_name` property and its result replaces the gate title. The code field stays; the "Need a code?" link is hidden. Without `invitedTitle`, or when the referral has no `inviter_name`, the gate keeps its usual title and link.
- **Prefill.** The detected referral's code is put in the code field, with or without `invitedTitle`, also when detection finishes after the gate is already up. It only fills an empty field the user has not typed in. Claiming a referral code clears `WandKit.detectedReferral`.
- **Errors.** The two referral rows in the table above show the server's message, which follows the SDK's language, and fall back to the SDK's own text when the server sends none.

### Reading the pass

`WandKit.accessPass` returns what `onStateChange` last reported with `Passed`, whenever you want it - including right after `configure` returns, since a cached pass is set synchronously. `WandKit.accessGateState` is the equivalent for the full state.

```kotlin
WandKit.accessPass?.let { pass ->
    myBackend.reportAccessCode(pass.code)
}
```

### Who used a code

The claim carries the current device id (the same one anonymous events carry) and, if you already called `identify(...)`, your user id. A claim made before login is tied to the anonymous user, and the first event after `identify(...)` merges it into your user (see [Anonymous users and sign-in](#anonymous-users-and-sign-in)), so the dashboard's invite codes page and user detail show which user used which code. Nothing to do beyond calling `identify(...)` when the user signs in and `clearUser()` when they sign out.

This attribution comes from the device, so it is for visibility only. To tie a code to one of your accounts with any guarantee, send `pass.code`, together with whatever identifies your signed-in user, to your own backend on sign-up or sign-in and verify it there (next section).

### Verify the code on your server

The claim count the SDK reports (`pass.claimCount`) is **advisory only** - it comes straight from the device, and a patched client could fake it. Don't enforce anything with it.

To actually tie an access code to one of your accounts (single use, an allow-list, whatever your product needs), check it server to server: have your backend call `GET /api/v1/access-codes/{code}` with a server key (`wks_...`, from the dashboard - never ship it in the app) when a user with a pass signs up or signs in, and record the code against your own user. The response includes the code's live `status`, `claim_count`, and `email` (the address the code was sent to, useful for matching accounts when it differs from the sign-up email) - trust that, not what the SDK reports.

### Logout

```kotlin
fun logout() {
    WandKit.clearUser()
    WandKit.resetAccessGate()
}
```

`clearUser()` gives the next person on this device a fresh anonymous id, so their activity is not counted as yours. `resetAccessGate()` clears the cached code and runs the launch check again, as if this install had never claimed one. Call it on logout when the next person on this device should need their own code; leave it out if the device stays let in.

### Offline behaviour

- **Cached pass, no network:** the app stays open. The background check that runs alongside it stays "passed" on a network error - only an actual answer from the server (revoked, expired, not found) clears the pass.
- **No cached pass, last known setting "disabled":** the app opens. A background check still runs, and if gating is now on, the gate appears and blocks with `NoCode`.
- **No cached pass otherwise** (first launch, or the last known setting was "enabled" or is unknown): the gate stays up with a "Try again" button until a status check succeeds.

A wrong or wrong-kind API key fails the same way as being offline (and logs an error): opening the app would defeat the gate.

### Timeouts

The status check (at launch, and the foreground re-check below) is bounded to **10 seconds**; claiming a code to **15 seconds**. Either timing out is treated like any other network error: a status check with no cached pass shows `Blocked(Offline)`, one with a cached pass stays `Passed`, and a claim shows the offline screen while keeping what the user typed.

### Foreground re-check

Coming back to the app with a cached pass silently re-runs the status check, so a code revoked while the app was in the background is noticed without waiting for a cold start. It runs at most once every 5 minutes (the launch check counts as the first).

### Reinstall behaviour

The install and device IDs live in the app's `SharedPreferences`, so they do **not** survive a reinstall or "Clear data". Signing out (`clearUser()`) changes the device id but never the install id, so it does not use up another claim. A reinstalled app, or a second device, asks for the invite code again, and entering the same code counts as a new claim - `pass.claimCount` reflects that extra claim. On a single-use code (every emailed code) that new claim is a new install, so it is rejected, and WandKit emails a fresh code to the address the used one came to ("This code was already used. We emailed a new one to the address it came to."). The person enters the new code; an emailed invite moves to it, so no second invite is spent. Any other used-up code (one with no email address, or with more than one use) is rejected with "This code has already been used." - send that person another code from the dashboard. An SDK from before this change shows its generic error for a used emailed code; the new code still arrives by email.

### Rollout checklist

1. Ship an app version with `accessGate` options.
2. Create a reviewer code and put it in the Play review notes.
3. Send codes to existing users.
4. Turn the gate on in the dashboard.

## How Forms Work

Forms are event-driven.

When you call `WandKit.event(...)`, the backend may return a form for that event. If your app has the Compose host mounted, the SDK will present that form automatically.

There is no separate public API for manually opening a form.

A form can include a server-controlled display-name confirmation page: when a
response is about to create a post and the responder doesn't have a display
name set yet, the backend splices in a page asking them to confirm or set the
name shown on that post (prefilled with any host-app suggestion). It's
skippable like any other optional page, and disappears automatically if the
page that would create the post was left blank.

The `displayName` suggested via `identify(...)` rides along on every event for
an identified user, not just the posts session mint, so this prefill is
available even if the user never opened the feedback UI before triggering the
form.

Only identified users' answers become posts. An anonymous user (no
`identify(...)`) can still be shown a form and their response is recorded, but
a page set to create a post creates none and the display-name page is not
spliced in.

## Compose Host Setup

To render forms, add `WandKitHost()` to your Compose UI tree.

```kotlin
@Composable
fun App() {
    MaterialTheme {
        Box {
            MainContent()
            WandKitHost()
        }
    }
}
```

`WandKitHost()` should be mounted at the root of the composable container where forms can appear. It also renders the screenshot-report card (see [Screenshot reporting](#screenshot-reporting)) when `screenshotReporting` is enabled.

If that container uses `ModalBottomSheetLayout`, place the host at that root level so the SDK can present forms correctly inside the same container.

In practice, do not place it deep inside a screen subtree that may not be present when an event returns a form.

## UI Customization

You can provide a custom theme to `WandKitHost()`:

```kotlin
WandKitHost(
    theme = WandKitThemeDefaults.system(),
)
```

Available defaults:

- `WandKitThemeDefaults.light()`
- `WandKitThemeDefaults.dark()`
- `WandKitThemeDefaults.system()`

You can also construct a custom `WandKitTheme` with your own colors and typography.

## Minimal Example

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WandKit.configure(
            config = WandKitConfig(
                apiKey = "your_api_key",
                isDebugLoggingEnabled = true,
            ),
            context = applicationContext,
        )

        setContent {
            MaterialTheme {
                Box {
                    ScreenContent(
                        onAction = {
                            WandKit.identify("user_123")
                            WandKit.event(name = "screen_action_tapped")
                        }
                    )

                    WandKitHost()
                }
            }
        }
    }
}
```
