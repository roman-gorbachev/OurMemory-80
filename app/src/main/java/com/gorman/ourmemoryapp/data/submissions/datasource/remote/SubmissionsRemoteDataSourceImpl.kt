package com.gorman.ourmemoryapp.data.submissions.datasource.remote

import androidx.core.net.toUri
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storageMetadata
import com.gorman.ourmemoryapp.data.auth.datasource.remote.AnonymousSession
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.data.submissions.datasource.local.PhotoCompressor
import com.gorman.ourmemoryapp.di.annotation.IoDispatcher
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import com.gorman.ourmemoryapp.domain.models.SubmissionDraft
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SubmissionsRemoteDataSourceImpl @Inject constructor(
    private val photoCompressor: PhotoCompressor,
    private val anonymousSession: AnonymousSession,
    private val storage: FirebaseStorage,
    @param:MemoryRoot private val root: DatabaseReference,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : SubmissionsRemoteDataSource {

    private val mutex = kotlinx.coroutines.sync.Mutex()
    private var pending: Attempt? = null

    private class Attempt(val uid: String, val signature: List<Byte>, val id: String) {
        val uploaded = mutableSetOf<Int>()
    }

    override suspend fun submit(draft: SubmissionDraft) = mutex.withLock {
        val authorUid = anonymousSession.ensureSignedIn()
        val submissions = root.child(DatabaseNodes.SUBMISSIONS)
        val signature = java.security.MessageDigest.getInstance("SHA-256")
            .digest(com.google.gson.Gson().toJson(draft).toByteArray()).toList()
        val attempt = pending?.takeIf { it.uid == authorUid && it.signature == signature }
            ?: Attempt(authorUid, signature, checkNotNull(submissions.push().key)).also { pending = it }
        val submissionId = attempt.id
        val reference = submissions.child(submissionId)
        val metadata = storageMetadata { contentType = JPEG_TYPE }
        val photoPaths = draft.photoUris.mapIndexed { index, uriString ->
            val path = "${DatabaseNodes.ROOT}/${DatabaseNodes.SUBMISSIONS}/$submissionId/$index$JPEG_EXTENSION"
            if (index !in attempt.uploaded) {
                val bytes = withContext(ioDispatcher) { photoCompressor.compress(uriString.toUri()) }
                storage.getReference(path).putBytes(bytes, metadata).await()
                attempt.uploaded.add(index)
            }
            path
        }
        check(anonymousSession.ensureSignedIn() == authorUid)
        reference.setValue(
            mapOf(
                "id" to submissionId,
                "authorUid" to authorUid,
                "veteranId" to draft.veteranId,
                "text" to draft.text,
                "contact" to draft.contact,
                "photoPaths" to photoPaths,
                "status" to STATUS_PENDING,
                "createdAt" to ServerValue.TIMESTAMP
            )
        ).await()
        pending = null
    }

    companion object {
        private const val STATUS_PENDING = "pending"
        private const val JPEG_TYPE = "image/jpeg"
        private const val JPEG_EXTENSION = ".jpg"
    }
}
