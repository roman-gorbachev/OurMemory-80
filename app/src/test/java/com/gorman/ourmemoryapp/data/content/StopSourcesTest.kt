package com.gorman.ourmemoryapp.data.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class StopSourcesTest {
    @Test
    fun keepsIdentityAfterReorderingAndAddingStops() {
        val result = StopSources.rebase(listOf("a", "b"), listOf("b", "a"), listOf(0, null, 1))
        assertEquals(listOf(1, null, 0), result)
    }

    @Test
    fun blocksAmbiguousOrDeletedStops() {
        listOf(listOf("a", "a"), listOf("b")).forEach { current ->
            assertThrows(IllegalStateException::class.java) {
                StopSources.rebase(listOf("a", "b"), current, listOf(0))
            }
        }
    }
}
