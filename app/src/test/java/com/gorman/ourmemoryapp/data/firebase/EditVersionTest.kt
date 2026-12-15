package com.gorman.ourmemoryapp.data.firebase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditVersionTest {
    @Test
    fun acceptsMissingAndWholeVersions() {
        assertEquals(0L, EditVersion.parse(null))
        assertEquals(4L, EditVersion.parse(4.0))
        assertEquals(9_007_199_254_740_990L, EditVersion.parse(9_007_199_254_740_990L))
    }

    @Test
    fun rejectsInvalidOrExhaustedVersions() {
        listOf(-1L, 1.5, true, "3", 9_007_199_254_740_991L).forEach {
            assertTrue(runCatching { EditVersion.parse(it) }.exceptionOrNull() is IllegalArgumentException)
        }
    }
}
