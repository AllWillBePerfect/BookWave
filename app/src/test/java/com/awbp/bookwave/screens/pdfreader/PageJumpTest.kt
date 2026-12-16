package com.awbp.bookwave.screens.pdfreader

import com.awbp.bookwave.core.ui.reader.pageIndexForInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageJumpTest {
    @Test
    fun acceptsFirstAndLastPages() {
        assertEquals(0, pageIndexForInput("1", 1))
        assertEquals(348, pageIndexForInput(" 349 ", 349))
    }

    @Test
    fun rejectsInvalidNumbers() {
        for (input in listOf("", "0", "-1", "350", "1.5", "abc", "99999999999")) {
            assertNull(pageIndexForInput(input, 349))
        }
    }
}
