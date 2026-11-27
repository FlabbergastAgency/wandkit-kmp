package com.flabbergast.wandkit.core.localization

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

internal actual fun platformString(text: WandKitText): String = bundledString(text, WandKitLanguage.current())

internal actual fun platformLanguage(): String = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en"
