package com.flabbergast.wandkit.ui.compose.accessGate

/** A detected referral's code fills the field only while it is empty and the user has not typed. */
internal fun prefilledCode(code: String, isEdited: Boolean, prefill: String?): String =
    if (prefill != null && !isEdited && code.isEmpty()) prefill else code
