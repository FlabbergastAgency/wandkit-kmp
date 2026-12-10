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
    requested?.let { WandKitLanguage.supported(it) }?.let { return it }
    val preferences = NSUserDefaults.standardUserDefaults.stringArrayForKey("AppleLanguages") ?: NSLocale.preferredLanguages
    val available = NSBundle.mainBundle.localizations.filter { it != "Base" }
    val language = NSBundle.preferredLocalizationsFromArray(available, forPreferences = preferences).firstOrNull()
        ?: preferences.firstOrNull()
        ?: "en"
    return WandKitLanguage.supported((language as String).substringBefore('@').replace('_', '-')) ?: "en"
}
