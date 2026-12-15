package com.gorman.ourmemoryapp.data.moderation

import java.util.UUID

internal class PendingReviews {
    private var owner: String? = null
    private val pending = mutableMapOf<String, Pair<Any, String>>()

    @Synchronized
    fun operation(uid: String, id: String, decision: Any): String {
        if (owner != uid) {
            pending.clear()
            owner = uid
        }
        pending[id]?.takeIf { it.first == decision }?.let { return it.second }
        return UUID.randomUUID().toString().also { pending[id] = decision to it }
    }

    @Synchronized
    fun finish(id: String, operation: String) {
        if (pending[id]?.second == operation) pending.remove(id)
    }
}
