package com.flabbergast.wandkit.ui.compose.accessGate

import kotlin.test.Test
import kotlin.test.assertEquals

class AccessGateCodePrefillTest {
    @Test
    fun fillsAnEmptyUntouchedField() {
        assertEquals("ANA-1234", prefilledCode(code = "", isEdited = false, prefill = "ANA-1234"))
    }

    @Test
    fun keepsWhatTheUserTyped() {
        assertEquals("K7QM", prefilledCode(code = "K7QM", isEdited = true, prefill = "ANA-1234"))
    }

    @Test
    fun doesNotRefillAFieldTheUserCleared() {
        assertEquals("", prefilledCode(code = "", isEdited = true, prefill = "ANA-1234"))
    }

    @Test
    fun leavesTheFieldAloneWithoutAReferral() {
        assertEquals("", prefilledCode(code = "", isEdited = false, prefill = null))
    }
}
