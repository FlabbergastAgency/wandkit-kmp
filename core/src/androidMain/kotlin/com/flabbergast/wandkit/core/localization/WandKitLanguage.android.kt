package com.flabbergast.wandkit.core.localization

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.flabbergast.wandkit.core.R
import java.util.Locale
import kotlin.concurrent.Volatile

internal object AndroidLocalization {
    @Volatile
    var context: Context? = null

    @Volatile
    private var cached: Pair<String, Resources>? = null

    /** Resources in the app's language, read through a context built for it rather than the application's, which can lag behind a per-app language. */
    fun resources(context: Context, languageTag: String): Resources {
        cached?.takeIf { it.first == languageTag }?.let { return it.second }
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(languageTag))
        }
        val resources = context.createConfigurationContext(configuration).resources
        cached = languageTag to resources
        return resources
    }
}

// Before WandKit has a Context there are no resources to read.
internal actual fun platformString(text: WandKitText): String {
    val context = AndroidLocalization.context ?: return bundledString(text, WandKitLanguage.current())
    return AndroidLocalization.resources(context, requestedTag(WandKitLanguage.override)).getString(text.resId)
}

private fun requestedTag(requested: String?): String = requested ?: Locale.getDefault().toLanguageTag()

// The language WandKit's resources resolve to for the host's language or the
// phone or per-app locale, so an app whose localeFilters drop Croatian gets
// English everywhere.
internal actual fun renderedLanguage(requested: String?): String {
    val tag = requestedTag(requested)
    val context = AndroidLocalization.context ?: return WandKitLanguage.supported(tag) ?: "en"
    return AndroidLocalization.resources(context, tag).getString(R.string.wandkit_language)
}
