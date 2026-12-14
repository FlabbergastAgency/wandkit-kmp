package com.flabbergast.wandkit.core.localization

import kotlin.concurrent.Volatile

internal object WandKitLanguage {
    /** Normalised to a BCP 47 tag: hosts often pass `Locale.toString()` (`hr_HR`). */
    @Volatile
    var override: String? = null
        set(value) {
            field = value?.takeIf { it.isNotBlank() }?.replace('_', '-')
        }

    /**
     * The language the screens render, always one of [languages]: the one tag
     * for the strings, `Accept-Language`, `X-WandKit-Language` and the feedback
     * web app, so server texts never differ from the screens.
     */
    fun current(): String = renderedLanguage(override)

    private val languages = setOf("en", "hr")

    fun supported(languageTag: String): String? =
        languageTag.substringBefore('-').lowercase().takeIf { it in languages }
}

/** [requested] (or the phone's or app's language when null) as the supported language that is rendered for it. */
internal expect fun renderedLanguage(requested: String?): String
