package com.flabbergast.wandkit.core.localization

import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

internal actual fun platformString(text: WandKitText): String = bundledString(text, WandKitLanguage.current())

// Same as the Swift SDK: the language iOS picks for the app's own bundle, so
// an app without Croatian keeps WandKit in the app's language too. The
// per-app language from iOS Settings comes first in AppleLanguages.
internal actual fun renderedLanguage(requested: String?): String {
    if (requested != null) return WandKitLanguage.supported(requested) ?: "en"
    val preferences = NSUserDefaults.standardUserDefaults.stringArrayForKey("AppleLanguages") ?: NSLocale.preferredLanguages
    val available = NSBundle.mainBundle.localizations.filter { it != "Base" }
    val matched = NSBundle.preferredLocalizationsFromArray(available, forPreferences = preferences).firstOrNull() as String?
    val language = matched?.takeIf { m -> preferences.any { code(it as String) == code(m) } }
        ?: NSBundle.mainBundle.developmentLocalization
        ?: "en"
    return WandKitLanguage.supported(language.substringBefore('@').replace('_', '-')) ?: "en"
}

private fun code(identifier: String): String =
    identifier.takeWhile { it != '-' && it != '_' && it != '@' }.lowercase()
