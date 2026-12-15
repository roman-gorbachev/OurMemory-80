package com.gorman.ourmemoryapp.data.moderation.datasource.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseException
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.google.firebase.storage.FirebaseStorage
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.data.firebase.EditVersion
import com.gorman.ourmemoryapp.data.firebase.VeteranKeys
import com.gorman.ourmemoryapp.data.firebase.childrenAs
import com.gorman.ourmemoryapp.data.firebase.observeValue
import com.gorman.ourmemoryapp.data.moderation.PendingReviews
import com.gorman.ourmemoryapp.data.moderation.mapper.toUpdates
import com.gorman.ourmemoryapp.data.moderation.model.SubmissionDto
import com.gorman.ourmemoryapp.data.moderation.model.SubmissionStatusValues
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import com.gorman.ourmemoryapp.domain.models.ModerationDeniedException
import com.gorman.ourmemoryapp.domain.models.SubmissionApproval
import com.gorman.ourmemoryapp.domain.models.SubmissionClosedException
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ModerationRemoteDataSourceImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val storage: FirebaseStorage,
    @param:MemoryRoot private val root: DatabaseReference,
    @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context
) : ModerationRemoteDataSource {

    private val submissionsReference = root.child(DatabaseNodes.SUBMISSIONS)

    override val reviewerUid get() = auth.currentUser?.uid

    override fun observeSubmission(id: String) = submissionsReference
        .child(com.gorman.ourmemoryapp.data.firebase.validKey(id))
        .observeValue().map { snapshot ->
            checkNotNull(snapshot.getValue(SubmissionDto::class.java)).also { check(it.id == id) }
        }

    override fun observeSubmissions() = submissionsReference.observeValue().map { it.childrenAs<SubmissionDto>() }

    override suspend fun resolvePhotoUrl(photoPath: String) =
        storage.getReference(photoPath).downloadUrl.await().toString()

    private val pending =
        PendingReviews(context.getSharedPreferences("review_tokens", android.content.Context.MODE_PRIVATE))

    override suspend fun approve(approval: SubmissionApproval) {
        decide(approval.submission.id, approval.reply, approval)
    }

    override suspend fun reject(submissionId: String, reply: String) {
        decide(submissionId, reply, null)
    }

    private suspend fun decide(id: String, reply: String, approval: SubmissionApproval?) {
        com.gorman.ourmemoryapp.data.firebase.validKey(id)
        val uid = auth.currentUser?.uid ?: throw ModerationDeniedException()
        approval?.submission?.veteranId?.let { com.gorman.ourmemoryapp.data.firebase.validKey(it) }
        val operation = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            pending.operation(uid, id, approval ?: reply)
        }
        val receipt = "ReviewReceipts/$id"
        val submission = "${DatabaseNodes.SUBMISSIONS}/$id"
        val veteran = approval?.submission?.veteranId?.let { "${DatabaseNodes.VETERANS}/${VeteranKeys.forId(it)}" }
        val review = Review(id, uid, operation, receipt, submission, veteran, approval, reply)
        repeat(MAX_ATTEMPTS) {
            if (completed(review) || submit(review)) {
                pending.finish(id, operation)
                return
            }
        }
        error("Concurrent edits")
    }

    private data class Review(
        val id: String,
        val uid: String,
        val operation: String,
        val receipt: String,
        val submission: String,
        val veteran: String?,
        val approval: SubmissionApproval?,
        val reply: String
    )

    private suspend fun completed(review: Review): Boolean {
        val current = root.child(review.submission).get().await()
        val pending = current.child("status").value == SubmissionStatusValues.PENDING
        val target = review.approval?.submission?.veteranId
        val matches = current.child("id").value == review.id &&
            (target == null || current.child("veteranId").value == target)
        if (pending && matches) return false
        val result = root.child(review.receipt).get().await()
        if (auth.currentUser?.uid != review.uid) throw ModerationDeniedException()
        val sameReviewer = result.child("reviewerUid").value == review.uid
        val status = if (review.approval == null) SubmissionStatusValues.REJECTED else SubmissionStatusValues.APPROVED
        val sameOperation = sameReviewer && result.child("operationId").value == review.operation
        if (sameOperation && matches && current.child("status").value == status) return true
        throw SubmissionClosedException()
    }

    private suspend fun submit(review: Review): Boolean {
        val version = review.veteran?.let { root.child("EditVersions/$it") }
        val before = EditVersion.parse(version?.get()?.await()?.value)
        val updates = if (review.approval == null) {
            rejectionUpdates(review)
        } else {
            val card = root.child(requireNotNull(review.veteran)).get().await()
            check(card.child("id").value == review.approval.submission.veteranId)
            if (EditVersion.parse(requireNotNull(version).get().await().value) != before) return false
            approvalUpdates(review.approval, card) + ("EditVersions/${review.veteran}" to (before + 1L))
        }
        if (auth.currentUser?.uid != review.uid) throw ModerationDeniedException()
        val receipt = mapOf("reviewerUid" to review.uid, "operationId" to review.operation)
        return try {
            root.updateOrThrow(updates + (review.receipt to receipt))
            true
        } catch (error: ModerationDeniedException) {
            recover(review, version, before, error)
        } catch (error: DatabaseException) {
            recover(review, version, before, error)
        }
    }

    private suspend fun recover(review: Review, version: DatabaseReference?, before: Long, error: Exception): Boolean {
        if (completed(review)) return true
        if (version == null || EditVersion.parse(version.get().await().value) <= before) throw error
        return false
    }

    private fun rejectionUpdates(review: Review): Map<String, Any> = mapOf(
        "${review.submission}/status" to SubmissionStatusValues.REJECTED,
        "${review.submission}/reviewedBy" to "",
        "${review.submission}/reviewedAt" to ServerValue.TIMESTAMP,
        "${review.submission}/reply" to review.reply.trim()
    )

    private fun approvalUpdates(approval: SubmissionApproval, card: DataSnapshot) =
        approval.toUpdates(
            currentInfo = card.child(VETERANS_INFO).childrenAs<String>(),
            reviewedAt = ServerValue.TIMESTAMP
        )

    private suspend fun DatabaseReference.updateOrThrow(updates: Map<String, Any>) =
        suspendCancellableCoroutine { continuation ->
            updateChildren(updates) { error, _ ->
                when {
                    error == null -> continuation.resume(Unit)
                    error.code == DatabaseError.PERMISSION_DENIED ->
                        continuation.resumeWithException(ModerationDeniedException())
                    else -> continuation.resumeWithException(error.toException())
                }
            }
        }

    companion object {
        private const val MAX_ATTEMPTS = 3
        private const val VETERANS_INFO = "veteransInfo"
    }
}
