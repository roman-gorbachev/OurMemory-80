package com.gorman.ourmemoryapp.data.submissions.datasource.remote

import androidx.core.net.toUri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storageMetadata
import com.google.gson.Gson
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.data.firebase.FirebaseServerReads
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import com.gorman.ourmemoryapp.domain.models.PhotoUploadUnconfirmedException
import com.gorman.ourmemoryapp.domain.models.SubmissionDraft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executor
import javax.inject.Inject

internal class SubmissionsRemoteDataSourceImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val storage: FirebaseStorage,
    @param:MemoryRoot private val root: DatabaseReference,
    private val server: FirebaseServerReads
) {
    private val submissions = root.child(DatabaseNodes.SUBMISSIONS)
    private val gson = Gson()

    fun newId() = checkNotNull(submissions.push().key)

    fun photoPath(id: String, index: Int) = "${DatabaseNodes.ROOT}/${DatabaseNodes.SUBMISSIONS}/$id/$index.jpg"

    suspend fun upload(
        owner: String,
        path: String,
        file: String,
        savedSession: String?,
        saveSession: (String) -> Unit
    ) {
        check(auth.currentUser?.uid == owner)
        val reference = storage.getReference(path)
        val metadata = storageMetadata { contentType = JPEG_TYPE }
        val task = reference.putFile(file.toUri(), metadata, savedSession?.toUri())
        var session = savedSession
        task.addOnProgressListener(Executor { it.run() }) { snapshot ->
            val current = snapshot.uploadSessionUri?.toString()
            if (current != null && current != session) {
                if (runCatching { saveSession(current) }.isSuccess) session = current
            }
        }
        try {
            withTimeoutOrNull(UPLOAD_TIMEOUT_MS) { task.await() } ?: throw PhotoUploadUnconfirmedException()
        } catch (error: CancellationException) {
            throw error
        } catch (error: com.google.firebase.storage.StorageException) {
            if (savedSession != null || error.errorCode == com.google.firebase.storage.StorageException.ERROR_NOT_AUTHORIZED) {
                throw PhotoUploadUnconfirmedException()
            }
            throw error
        } finally {
            if (!task.isComplete) task.pause()
        }
        check(auth.currentUser?.uid == owner)
    }

    private fun payload(owner: String, id: String, draft: SubmissionDraft, paths: List<String>) = mapOf(
        "id" to id,
        "authorUid" to owner,
        "veteranId" to draft.veteranId,
        "text" to draft.text,
        "contact" to draft.contact,
        "photoPaths" to paths
    )

    suspend fun hasCommitted(owner: String, id: String, draft: SubmissionDraft, paths: List<String>): Boolean {
        val rows = server.read(
            submissions,
            owner,
            mapOf("orderBy" to gson.toJson("authorUid"), "equalTo" to gson.toJson(owner))
        )
        if (rows.isJsonNull) return false
        val row = rows.asJsonObject.getAsJsonObject(id) ?: return false
        val matches = payload(owner, id, draft, paths).all { (key, value) ->
            (key == "photoPaths" && paths.isEmpty() && !row.has(key)) || row.get(key) == gson.toJsonTree(value)
        }
        check(matches)
        return true
    }

    suspend fun commit(owner: String, id: String, draft: SubmissionDraft, paths: List<String>) {
        check(auth.currentUser?.uid == owner)
        val record = payload(owner, id, draft, paths) + mapOf(
            "status" to STATUS_PENDING,
            "createdAt" to ServerValue.TIMESTAMP
        )
        try {
            val confirmed = withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                submissions.child(id).setValue(record).await()
                true
            }
            if (confirmed == null) check(hasCommitted(owner, id, draft, paths))
        } catch (error: com.google.firebase.database.DatabaseException) {
            if (!hasCommitted(owner, id, draft, paths)) throw error
        }
        check(auth.currentUser?.uid == owner)
    }

    private companion object {
        const val STATUS_PENDING = "pending"
        const val JPEG_TYPE = "image/jpeg"
        const val UPLOAD_TIMEOUT_MS = 90000L
        const val WRITE_TIMEOUT_MS = 12000L
    }
}
