package com.gorman.ourmemoryapp.data.content

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.database.DatabaseReference
import com.google.gson.JsonParser
import com.gorman.ourmemoryapp.BuildConfig
import com.gorman.ourmemoryapp.data.feedback.model.FeedbackStatus
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.data.firebase.observeValue
import com.gorman.ourmemoryapp.data.moderation.model.SubmissionStatusValues
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.net.HttpURLConnection
import java.net.URI
import javax.inject.Inject

class AdminCounts @Inject constructor(@param:MemoryRoot private val root: DatabaseReference) {
    fun pending() = count(DatabaseNodes.SUBMISSIONS, SubmissionStatusValues.PENDING)
    fun feedback() = count(DatabaseNodes.FEEDBACK, FeedbackStatus.NEW)

    private fun count(node: String, status: String) = root.child(node).orderByChild("status")
        .equalTo(status).observeValue().map { it.childrenCount.toInt() }

    suspend fun size(node: String): Int? {
        if (!BuildConfig.USE_FIREBASE_EMULATORS) {
            runCatching {
                shallow(node, Firebase.appCheck.getAppCheckToken(false).await().token)
            }.onSuccess { return it }
                .onFailure { if (it is CancellationException) throw it }
        }
        return runCatching {
            root.child(node).get().await().childrenCount.toInt()
        }.onFailure { if (it is CancellationException) throw it }.getOrNull()
    }

    private fun shallow(node: String, token: String): Int {
        val url = URI.create(root.child(node).toString() + ".json?shallow=true").toURL()
        val connection = url.openConnection() as HttpURLConnection
        return try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("X-Firebase-AppCheck", token)
            check(connection.responseCode == HttpURLConnection.HTTP_OK)
            val snapshot = connection.inputStream.bufferedReader().use { JsonParser.parseReader(it) }
            if (snapshot.isJsonNull) 0 else snapshot.asJsonObject.size()
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10000
    }
}
