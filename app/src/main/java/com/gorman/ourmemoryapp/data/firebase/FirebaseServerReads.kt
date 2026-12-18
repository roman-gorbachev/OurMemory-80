package com.gorman.ourmemoryapp.data.firebase

import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.gorman.ourmemoryapp.BuildConfig
import com.gorman.ourmemoryapp.di.EmulatorEndpoint
import com.gorman.ourmemoryapp.di.annotation.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import javax.inject.Inject

internal class FirebaseServerReads @Inject constructor(
    private val auth: FirebaseAuth,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher
) {
    suspend fun read(
        reference: DatabaseReference,
        owner: String,
        query: Map<String, String> = emptyMap()
    ): JsonElement {
        val user = checkNotNull(auth.currentUser)
        check(user.uid == owner)
        val token = checkNotNull(user.getIdToken(false).await().token)
        val appCheck = if (BuildConfig.USE_FIREBASE_EMULATORS) {
            null
        } else {
            Firebase.appCheck.getAppCheckToken(false).await().token
        }
        return withContext(dispatcher) {
            val url = Uri.parse(reference.toString() + ".json").buildUpon()
                .appendQueryParameter("auth", token)
            if (BuildConfig.USE_FIREBASE_EMULATORS) {
                val project = reference.database.app.options.projectId
                check(project == DEMO_PROJECT)
                url.scheme("http").encodedAuthority("${EmulatorEndpoint.HOST}:${EmulatorEndpoint.DATABASE}")
                    .appendQueryParameter("ns", "$project-default-rtdb")
            }
            query.forEach { (key, value) -> url.appendQueryParameter(key, value) }
            val connection = URI.create(url.build().toString()).toURL().openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                appCheck?.let { connection.setRequestProperty("X-Firebase-AppCheck", it) }
                if (connection.responseCode in setOf(HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN)) {
                    throw com.gorman.ourmemoryapp.domain.models.ModerationDeniedException()
                }
                check(connection.responseCode == HttpURLConnection.HTTP_OK)
                val response = connection.inputStream.bufferedReader().use(JsonParser::parseReader)
                check(auth.currentUser?.uid == owner)
                response
            } finally {
                connection.disconnect()
            }
        }
    }

    private companion object {
        const val DEMO_PROJECT = "demo-ourmemory"
        const val TIMEOUT_MS = 10000
    }
}
