package com.gorman.ourmemoryapp.data.moderation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PendingReviewsTest {
    @Test
    fun retriesKeepTheSameOperationAcrossOtherReviews() {
        val pending = PendingReviews()
        val first = pending.operation("alice", "a", "yes")
        assertNotEquals(first, pending.operation("alice", "b", "yes"))
        assertEquals(first, pending.operation("alice", "a", "yes"))
        val changed = pending.operation("alice", "a", "no")
        assertNotEquals(first, changed)
        pending.finish("a", first)
        assertEquals(changed, pending.operation("alice", "a", "no"))
        assertNotEquals(changed, pending.operation("bob", "a", "no"))
    }
}
