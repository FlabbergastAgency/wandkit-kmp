package com.flabbergast.wandkit.core.localization

/**
 * The same text as `wandkit_strings.xml` in `androidMain/res/values` and `values-hr`, for where
 * there are no Android resources: iOS, and Android before WandKit has a
 * Context. `WandKitTextTest` fails when the two differ.
 */
internal fun bundledString(text: WandKitText, languageTag: String): String =
    when (WandKitLanguage.supported(languageTag)) {
        "hr" -> croatian(text)
        else -> english(text)
    }

private fun english(text: WandKitText): String = when (text) {
    WandKitText.ACCESS_GATE_ERROR_ALREADY_USED -> "This code has already been used."
    WandKitText.ACCESS_GATE_ERROR_EXPIRED -> "That code has expired."
    WandKitText.ACCESS_GATE_ERROR_GENERIC -> "Something went wrong. Please try again."
    WandKitText.ACCESS_GATE_ERROR_NO_INVITES_LEFT -> "This invite has no uses left. Ask your friend for a new one."
    WandKitText.ACCESS_GATE_ERROR_NOT_FOUND -> "That code isn't valid."
    WandKitText.ACCESS_GATE_ERROR_RATE_LIMITED -> "Too many attempts. Try again in a minute."
    WandKitText.ACCESS_GATE_ERROR_REFERRAL_UNAVAILABLE -> "This invite is no longer available."
    WandKitText.ACCESS_GATE_ERROR_REPLACEMENT_SENT -> "This code was already used. We emailed a new one to the address it came to."
    WandKitText.ACCESS_GATE_ERROR_REVOKED -> "That code is no longer valid."
    WandKitText.ACCESS_GATE_HELP_LINK -> "Need a code?"
    WandKitText.ACCESS_GATE_MESSAGE -> "Enter your invite code to continue."
    WandKitText.ACCESS_GATE_OFFLINE_MESSAGE -> "Connect to the internet and try again."
    WandKitText.ACCESS_GATE_OFFLINE_TITLE -> "You're offline"
    WandKitText.ACCESS_GATE_PLACEHOLDER -> "Invite code"
    WandKitText.ACCESS_GATE_TITLE -> "Invite only"
    WandKitText.CLOSE -> "Close"
    WandKitText.CONTINUE_BUTTON -> "Continue"
    WandKitText.FEATURE_PREVIEW_GENERIC_MESSAGE -> "We're still working on it. Check back in a future update."
    WandKitText.FEATURE_PREVIEW_GENERIC_TITLE -> "This feature is coming soon"
    WandKitText.FEATURE_PREVIEW_VOTE_ERROR -> "Couldn't save, please try again."
    WandKitText.FEEDBACK_LOAD_FAILED_MESSAGE -> "Check your connection and try again."
    WandKitText.FEEDBACK_LOAD_FAILED_RETRY -> "Retry"
    WandKitText.FEEDBACK_LOAD_FAILED_TITLE -> "Couldn't load"
    WandKitText.NOT_NOW -> "Not now"
    WandKitText.POWERED_BY -> "Powered by WandKit"
    WandKitText.RETRY -> "Try again"
    WandKitText.SCREENSHOT_PROMPT_COMPOSE_PLACEHOLDER -> "What went wrong?"
    WandKitText.SCREENSHOT_PROMPT_DEBUG_DISCLOSURE -> "Diagnostic logs will be included to help us fix this."
    WandKitText.SCREENSHOT_PROMPT_FAILED_GENERIC -> "Couldn't send that. Please try again."
    WandKitText.SCREENSHOT_PROMPT_INCLUDE_REPLAY -> "Include a replay of the last minute"
    WandKitText.SCREENSHOT_PROMPT_MESSAGE -> "Attach this screenshot to a report so we can take a look."
    WandKitText.SCREENSHOT_PROMPT_REPORT -> "Report issue"
    WandKitText.SCREENSHOT_PROMPT_SEND -> "Send"
    WandKitText.SCREENSHOT_PROMPT_SENT_MESSAGE -> "The team will take a look."
    WandKitText.SCREENSHOT_PROMPT_SENT_TITLE -> "Thanks — we got it"
    WandKitText.SCREENSHOT_PROMPT_THUMBNAIL -> "Your screenshot"
    WandKitText.SCREENSHOT_PROMPT_TITLE -> "Report a problem?"
    WandKitText.SURVEY_DISPLAY_NAME_PLACEHOLDER -> "Your name"
}

private fun croatian(text: WandKitText): String = when (text) {
    WandKitText.ACCESS_GATE_ERROR_ALREADY_USED -> "Ovaj kôd je već iskorišten."
    WandKitText.ACCESS_GATE_ERROR_EXPIRED -> "Taj kôd je istekao."
    WandKitText.ACCESS_GATE_ERROR_GENERIC -> "Dogodila se greška. Pokušaj ponovno."
    WandKitText.ACCESS_GATE_ERROR_NO_INVITES_LEFT -> "Ova pozivnica je potrošena. Zamoli prijatelja za novu."
    WandKitText.ACCESS_GATE_ERROR_NOT_FOUND -> "Taj kôd nije valjan."
    WandKitText.ACCESS_GATE_ERROR_RATE_LIMITED -> "Previše pokušaja. Pokušaj ponovno za minutu."
    WandKitText.ACCESS_GATE_ERROR_REFERRAL_UNAVAILABLE -> "Ova pozivnica više nije dostupna."
    WandKitText.ACCESS_GATE_ERROR_REPLACEMENT_SENT -> "Ovaj kôd je već iskorišten. Novi smo poslali na adresu e-pošte na koju je stigao."
    WandKitText.ACCESS_GATE_ERROR_REVOKED -> "Taj kôd više nije valjan."
    WandKitText.ACCESS_GATE_HELP_LINK -> "Trebaš kôd?"
    WandKitText.ACCESS_GATE_MESSAGE -> "Upiši pozivni kôd za nastavak."
    WandKitText.ACCESS_GATE_OFFLINE_MESSAGE -> "Spoji se na internet i pokušaj ponovno."
    WandKitText.ACCESS_GATE_OFFLINE_TITLE -> "Nisi povezan s internetom"
    WandKitText.ACCESS_GATE_PLACEHOLDER -> "Pozivni kôd"
    WandKitText.ACCESS_GATE_TITLE -> "Samo uz pozivnicu"
    WandKitText.CLOSE -> "Zatvori"
    WandKitText.CONTINUE_BUTTON -> "Nastavi"
    WandKitText.FEATURE_PREVIEW_GENERIC_MESSAGE -> "Još radimo na tome. Provjeri u nekom od sljedećih ažuriranja."
    WandKitText.FEATURE_PREVIEW_GENERIC_TITLE -> "Ova značajka uskoro stiže"
    WandKitText.FEATURE_PREVIEW_VOTE_ERROR -> "Spremanje nije uspjelo. Pokušaj ponovno."
    WandKitText.FEEDBACK_LOAD_FAILED_MESSAGE -> "Provjeri vezu i pokušaj ponovno."
    WandKitText.FEEDBACK_LOAD_FAILED_RETRY -> "Pokušaj ponovno"
    WandKitText.FEEDBACK_LOAD_FAILED_TITLE -> "Učitavanje nije uspjelo"
    WandKitText.NOT_NOW -> "Ne sada"
    WandKitText.POWERED_BY -> "Pokreće WandKit"
    WandKitText.RETRY -> "Pokušaj ponovno"
    WandKitText.SCREENSHOT_PROMPT_COMPOSE_PLACEHOLDER -> "Što je pošlo po zlu?"
    WandKitText.SCREENSHOT_PROMPT_DEBUG_DISCLOSURE -> "Priložit ćemo dijagnostičke zapise kako bismo lakše riješili problem."
    WandKitText.SCREENSHOT_PROMPT_FAILED_GENERIC -> "Slanje nije uspjelo. Pokušaj ponovno."
    WandKitText.SCREENSHOT_PROMPT_INCLUDE_REPLAY -> "Priloži snimku zadnje minute"
    WandKitText.SCREENSHOT_PROMPT_MESSAGE -> "Priloži ovu snimku zaslona prijavi da pogledamo što se dogodilo."
    WandKitText.SCREENSHOT_PROMPT_REPORT -> "Prijavi problem"
    WandKitText.SCREENSHOT_PROMPT_SEND -> "Pošalji"
    WandKitText.SCREENSHOT_PROMPT_SENT_MESSAGE -> "Tim će to pogledati."
    WandKitText.SCREENSHOT_PROMPT_SENT_TITLE -> "Hvala, zaprimili smo"
    WandKitText.SCREENSHOT_PROMPT_THUMBNAIL -> "Tvoja snimka zaslona"
    WandKitText.SCREENSHOT_PROMPT_TITLE -> "Prijaviti problem?"
    WandKitText.SURVEY_DISPLAY_NAME_PLACEHOLDER -> "Tvoje ime"
}
