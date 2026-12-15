package com.gorman.ourmemoryapp.data.moderation

import android.content.SharedPreferences
import com.google.gson.Gson
import java.security.MessageDigest
import java.util.UUID

internal class PendingReviews(private val storage: SharedPreferences? = null) {
    private val pending = mutableMapOf<String, String>()

    private fun digest(value: Any) = MessageDigest.getInstance("SHA-256")
        .digest(Gson().toJson(value).toByteArray()).joinToString("") { "%02x".format(it) }

    @Synchronized
    fun operation(uid: String, id: String, decision: Any): String {
        val key = digest(listOf(uid, id))
        val signature = digest(decision)
        val saved = pending[key] ?: storage?.getString(key, null)
        val token = saved?.takeIf { it.substringBefore(':') == signature }
            ?: signature + ":" + UUID.randomUUID().toString()
        if (saved != token && storage != null) check(storage.edit().putString(key, token).commit())
        pending[key] = token
        return token.substringAfter(':')
    }

    @Synchronized
    fun finish(id: String, operation: String) {
        require(id.isNotBlank())
        val key = pending.entries.firstOrNull { it.value.substringAfter(':') == operation }?.key ?: return
        pending.remove(key)
        storage?.edit()?.remove(key)?.apply()
    }
}
