package com.flabbergast.wandkit.core

import com.flabbergast.wandkit.core.accessgate.WandKitAccessGateState
import com.flabbergast.wandkit.core.accessgate.WandKitAccessPass
import com.flabbergast.wandkit.core.config.WandKitConfig
import com.flabbergast.wandkit.core.di.WandKitSdkContainer
import com.flabbergast.wandkit.core.models.WandKitClient
import com.flabbergast.wandkit.core.domain.referrals.GetReferralResponse
import com.flabbergast.wandkit.core.domain.referrals.ReferralDetection
import com.flabbergast.wandkit.core.domain.referrals.ReferralInfo
import com.flabbergast.wandkit.core.domain.referrals.ReferralMatch
import com.flabbergast.wandkit.core.domain.referrals.ReferralProgress
import com.flabbergast.wandkit.core.featurepreview.WandKitFeaturePreviewResult
import com.flabbergast.wandkit.core.featurepreview.presentFeaturePreviewFlow
import com.flabbergast.wandkit.core.feedback.WandKitDebugAttachment
import com.flabbergast.wandkit.core.feedback.WandKitFeedbackScreen
import com.flabbergast.wandkit.core.feedback.WandKitPost
import com.flabbergast.wandkit.core.feedback.WandKitPostType
import com.flabbergast.wandkit.core.feedback.WandKitPostVote
import com.flabbergast.wandkit.core.feedback.WandKitReadOnlySessionException
import com.flabbergast.wandkit.core.feedback.presentFeedbackScreen
import com.flabbergast.wandkit.core.localization.WandKitLanguage
import com.flabbergast.wandkit.core.replay.WandKitSessionReplayStatus
import kotlin.time.Instant

public object WandKit {
    private val client: WandKitClient
        get() = WandKitSdkContainer.get().wandKitClient

    public fun configure(
        config: WandKitConfig,
    ) {
        WandKitSdkContainer.init(config)
    }

    /**
     * Changes the language of the SDK's own screens, the feedback board and
     * server messages (a BCP 47 tag such as `"hr"`); the next one shown uses it. `null` follows the app's language.
     * Call it when your app's language picker changes, if the app does not
     * restart its activities. `configure` resets it to [WandKitConfig.locale].
     */
    public fun setLocale(languageTag: String?) {
        WandKitLanguage.override = languageTag
    }

    /**
     * The invite gate's current state. [WandKitAccessGateState.Disabled] when
     * `configure` was not given [WandKitConfig.accessGate] (or has not run).
     * Transitions are also pushed to
     * [com.flabbergast.wandkit.core.config.WandKitAccessGateOptions.onStateChange].
     */
    public val accessGateState: WandKitAccessGateState
        get() = WandKitSdkContainer.activeAccessGate.value?.state?.value ?: WandKitAccessGateState.Disabled

    /**
     * The claimed invite code while the gate is [WandKitAccessGateState.Passed],
     * otherwise `null`. A cached pass is readable the moment `configure`
     * returns. Send [WandKitAccessPass.code] to your own backend and verify it
     * there - the claim count is advisory.
     */
    public val accessPass: WandKitAccessPass?
        get() = (accessGateState as? WandKitAccessGateState.Passed)?.pass

    /**
     * Forgets this install's invite code and runs the launch check again, as
     * if the code had never been entered - call it on logout when the next
     * person on this device should need their own code. A no-op without
     * [WandKitConfig.accessGate].
     */
    public fun resetAccessGate() {
        WandKitSdkContainer.activeAccessGate.value?.reset()
    }

    /**
     * This device's install ID, the same one [redeemCode] claims with.
     *
     * Forward it to your own backend so it can report referral conversions.
     */
    public val installId: String
        get() = WandKitSdkContainer.get().installIdentity.installId

    /**
     * Identifies the current user, optionally suggesting a display name for
     * them. Call it when the user signs in, and again on every launch while
     * they are signed in - the user id is kept in memory only.
     *
     * [displayName] is only a suggestion: it is shown on the user's feedback
     * posts until they set their own name in the feedback UI, and re-identifying
     * with a new suggestion updates it - but never overwrites a name the user
     * has already set themselves.
     *
     * Before sign-in, everything this install sends is one anonymous user,
     * keyed by a persisted device id. The first event after `identify` carries
     * both ids, and the backend then merges that anonymous user - its events,
     * form history and the invite code it claimed, if any - into [userId] for
     * good. From then on the device id belongs to [userId]: what the app sends
     * before the next `identify` (say, at the next launch) still counts as
     * theirs.
     *
     * Identifying the same user again changes nothing. Identifying a
     * different user than the one this device id belongs to starts them on a
     * fresh device id first, so they never inherit the previous user's
     * history. Ids are compared trimmed, so `" user_1 "` is the same user as
     * `"user_1"`.
     *
     * A blank [userId] means "not identified": events go out anonymously, but
     * the device id stays linked to whoever it was linked to, so they still
     * count as that user. A blank id is not a sign-out - call [clearUser] on
     * sign-out.
     */
    public fun identify(
        userId: String,
        displayName: String? = null,
    ) {
        WandKitSdkContainer.get().identify(userId, displayName)
    }

    /**
     * Forgets the identified user. Call it when the user signs out.
     *
     * If the device id had been linked to a user by [identify], it is replaced
     * by a fresh one, so whoever uses the app next starts as a new anonymous
     * user instead of being counted as the previous one. With nobody linked it
     * changes nothing, so calling it on every signed-out launch is fine. The
     * install id ([installId]) never changes.
     */
    public fun clearUser() {
        WandKitSdkContainer.get().clearUser()
    }

    public fun event(
        name: String,
        properties: Map<String, String> = emptyMap(),
        occurredAt: Instant? = null,
    ) {
        client.trackEvent(
            name = name,
            properties = properties,
            occurredAt = occurredAt,
        )
        // The session replay timeline is fed from here too - there is no
        // separate event API just for replay.
        WandKitSdkContainer.get().sessionReplayRecorder?.recordEvent(name, properties)
    }

    /**
     * The session replay recorder's current state, for host-app indicators;
     * `null` when it is not running (not configured, screenshot reporting
     * off, below Android 14, or on iOS).
     */
    public val sessionReplayStatus: WandKitSessionReplayStatus?
        get() = WandKitSdkContainer.get().sessionReplayRecorder?.status

    /**
     * Presents the feedback UI - the feed, the composer, the roadmap - full
     * screen on top of whatever is currently on screen.
     *
     * A one-liner: `WandKit.presentFeedback()`. On Android the SDK launches its
     * own Activity from the one currently in the foreground, so there is nothing
     * to thread through from your navigation. The UI is a WandKit-hosted web
     * app in a WebView, so it changes when WandKit ships, not when your app
     * does; it closes itself through its own UI and the back gesture.
     *
     * It uses whichever user [identify] last named. Without one the session is
     * anonymous, which the backend makes read-only: the user can read the feed
     * and the roadmap but not post or vote.
     *
     * `startAt = WandKitFeedbackScreen.Composer(prefill)` opens straight on the
     * new-post composer, optionally seeded with a title, description, type and
     * image attachments. Read-only sessions land on the feed instead.
     *
     * A no-op (with a log line) while the invite gate is checking or blocked.
     *
     * Android only. The iOS targets of this library log a warning; use the
     * native WandKit iOS SDK there.
     */
    public fun presentFeedback(
        startAt: WandKitFeedbackScreen = WandKitFeedbackScreen.Feed,
    ) {
        presentFeedbackScreen(WandKitSdkContainer.get(), startAt)
    }

    /**
     * Creates a feedback post without any WandKit UI, for host apps that
     * collect the text in their own screens (a thumbs-down sheet, say).
     * Returns the new post's id, or a failure.
     *
     * [text] is visible on the feedback board. [debugAttachments] are
     * team-only - shown in the dashboard, never to end users - and best-effort:
     * one that fails to upload is skipped and the post still goes out. At
     * most five files of 10 MB each are kept. [type] is a hint; the backend
     * falls back to `other`.
     *
     * It uses whichever user [identify] last named. Anonymous sessions are
     * read-only, so the call fails for them with a
     * [WandKitReadOnlySessionException]. It is not held back by the
     * invite gate: the host decides when to offer it.
     */
    public suspend fun submitPost(
        text: String,
        type: WandKitPostType? = null,
        debugAttachments: List<WandKitDebugAttachment> = emptyList(),
    ): Result<String> = WandKitSdkContainer.get().submitPostUseCase(text, type, debugAttachments)

    /**
     * Reads the post [postId] as the current user sees it - title, status,
     * vote count and whether they voted - for host apps that show a post as a
     * card in their own screens. Returns a failure carrying the HTTP error
     * when the post is hidden, unknown or in another environment (404), or
     * when the network fails.
     *
     * It uses whichever user [identify] last named. Anonymous users can read
     * posts but not vote, which [WandKitPost.canVote] reports. Not held back
     * by the invite gate.
     */
    public suspend fun post(postId: String): Result<WandKitPost> =
        WandKitSdkContainer.get().postVotesUseCase.post(postId)

    /**
     * Votes for the post [postId] when [voted] is true, takes the vote back
     * when false. Both are idempotent. Returns the post's vote state
     * afterwards, or a failure.
     *
     * Anonymous sessions are read-only, so the call fails for them with a
     * [WandKitReadOnlySessionException] before any vote is sent; call
     * [identify] first. Not held back by the invite gate.
     */
    public suspend fun setVote(postId: String, voted: Boolean): Result<WandKitPostVote> =
        WandKitSdkContainer.get().postVotesUseCase.setVote(postId, voted)

    /**
     * Presents the native "coming soon / it's here" sheet for [postId] - a
     * fake-door flow: the SDK checks the post's feature-preview state
     * (dashboard-managed copy, via the post's "Feature preview" section) and
     * shows a coming-soon sheet with a follow (vote) action, or an available
     * sheet pointing at the store listing once the post is `done`.
     *
     * The coming-soon primary votes (auto-follows) the post if needed, then
     * opens the feedback UI on it with a one-time confirmation notice.
     *
     * [onResult] fires exactly once, when the sheet is left one way or
     * another - see [WandKitFeaturePreviewResult]. A generic "coming soon"
     * fallback sheet is shown instead (its single primary action dismisses
     * it, reporting [WandKitFeaturePreviewResult.Dismissed]) when the post
     * has no preview configured, it is disabled, unpublished, or the fetch
     * fails.
     *
     * While the invite gate is checking or blocked nothing is shown and
     * [onResult] reports [WandKitFeaturePreviewResult.Dismissed].
     *
     * Android only. The iOS targets of this library log a warning and do
     * nothing; use the native WandKit iOS SDK there.
     */
    public fun presentFeaturePreview(
        postId: String,
        onResult: (WandKitFeaturePreviewResult) -> Unit = {},
    ) {
        presentFeaturePreviewFlow(WandKitSdkContainer.get(), postId, onResult)
    }

    public suspend fun getInstallReferralCode(): String? = WandKitSdkContainer.get().installReferralCodeProvider.getReferralCode()

    public suspend fun invite(
        userId: String,
        campaign: String,
        properties: Map<String, String> = emptyMap(),
    ): ReferralInfo? = WandKitSdkContainer.get().referralsRepository.invite(userId, campaign, properties)

    /**
     * How far an inviter is toward their reward.
     *
     * Null when the campaign does not exist, or when this inviter has no referral
     * yet - create one with [invite] first.
     */
    public suspend fun getReferralProgress(
        userId: String,
        campaign: String,
    ): ReferralProgress? = WandKitSdkContainer.get().referralsRepository.getReferralProgress(userId, campaign)

    public suspend fun getReferral(path: String): GetReferralResponse? =
        WandKitSdkContainer.get().referralsRepository.getReferral(path)

    /**
     * Reports which referral this install probably came from, binding nothing.
     *
     * Offer the returned `code` back to the user to confirm or replace, then pass
     * their answer to [redeemCode] - that is what actually claims it.
     */
    public suspend fun detectReferral(): ReferralDetection? =
        WandKitSdkContainer.get().referralsRepository.detectReferral()

    /**
     * The referral detected for this install, if any. Survives launches, so it is
     * still readable when you get round to asking the user about it.
     */
    public val detectedReferral: ReferralDetection?
        get() = WandKitSdkContainer.get().referralsRepository.detectedReferral

    /**
     * Forgets the detected referral. [redeemCode] already does this on success,
     * so call it only when the user dismisses the prefilled code instead.
     */
    public fun clearDetectedReferral() {
        WandKitSdkContainer.get().referralsRepository.clearDetectedReferral()
    }

    /**
     * Detects this install's referral once, in the background.
     *
     * Call it right after [configure]. Fingerprint accuracy decays quickly and the
     * server-side match window is short, so detection has to happen early - long
     * before the user has agreed to anything. Nothing is claimed here; the result
     * is persisted and readable via [detectedReferral].
     *
     * Runs once per install. A transient failure is retried on later launches,
     * but only up to a ceiling, so an install that can never get an answer stops
     * fingerprinting instead of retrying forever.
     */
    public fun detectReferralOnFirstLaunchIfNeeded() {
        val container = WandKitSdkContainer.get()
        container.fireAndForgetTask {
            container.referralsRepository.detectReferralOnFirstLaunchIfNeeded()
        }
    }

    /**
     * Redeems the Play install referrer code outright, without asking the user.
     *
     * Predates [detectReferral] and binds the install immediately. Prefer
     * detection unless you specifically want the old auto-claim behaviour.
     */
    public suspend fun matchReferral(): ReferralMatch? = WandKitSdkContainer.get().referralsRepository.matchReferral()

    /**
     * Claims a referral for this install using the code the user confirmed or
     * typed. Clears [detectedReferral] on success, since the question it exists
     * to answer has now been answered.
     */
    public suspend fun redeemCode(code: String): ReferralMatch? =
        WandKitSdkContainer.get().referralsRepository.redeemCode(code)
}
