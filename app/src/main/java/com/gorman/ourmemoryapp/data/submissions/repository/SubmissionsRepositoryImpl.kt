package com.gorman.ourmemoryapp.data.submissions.repository

import androidx.core.net.toUri
import com.google.firebase.auth.FirebaseAuth
import com.gorman.ourmemoryapp.data.auth.datasource.remote.AnonymousSession
import com.gorman.ourmemoryapp.data.submissions.datasource.local.SubmissionJournal
import com.gorman.ourmemoryapp.data.submissions.datasource.remote.SubmissionsRemoteDataSourceImpl
import com.gorman.ourmemoryapp.data.submissions.model.StoredSubmission
import com.gorman.ourmemoryapp.di.annotation.IoDispatcher
import com.gorman.ourmemoryapp.domain.models.SubmissionDraft
import com.gorman.ourmemoryapp.domain.models.SubmissionFormDraft
import com.gorman.ourmemoryapp.domain.repository.SubmissionsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class SubmissionsRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val anonymousSession: AnonymousSession,
    private val remote: SubmissionsRemoteDataSourceImpl,
    private val journal: SubmissionJournal,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher
) : SubmissionsRepository {
    private val mutex = Mutex()

    override val draftOwner get() = auth.currentUser?.uid.orEmpty()

    override suspend fun loadDraft(owner: String, veteranId: String): SubmissionFormDraft = withContext(dispatcher) {
        mutex.withLock {
            check(draftOwner == owner)
            val stored = loadForOwner(owner, veteranId)
            SubmissionFormDraft(stored.text, stored.contact, stored.photoUris, stored.consent, stored.attemptId != null)
        }
    }

    private fun loadForOwner(owner: String, veteranId: String): StoredSubmission {
        val existing = journal.load(owner, veteranId)
        if (existing != StoredSubmission() || owner.isBlank() || auth.currentUser?.isAnonymous != true) return existing
        val guest = journal.load("", veteranId)
        if (guest != StoredSubmission()) {
            journal.save(owner, veteranId, guest)
            journal.delete("", veteranId)
        }
        return guest
    }

    override suspend fun saveDraft(owner: String, veteranId: String, draft: SubmissionFormDraft) {
        mutex.withLock {
            withContext(dispatcher) {
                check(draftOwner == owner)
                val previous = journal.load(owner, veteranId)
                check(previous.attemptId == null)
                journal.save(owner, veteranId, StoredSubmission(draft.text, draft.contact, draft.photoUris, draft.hasConsent))
                (previous.photoUris - draft.photoUris.toSet()).forEach(journal::deletePhoto)
            }
        }
    }

    override suspend fun importPhoto(owner: String, uri: String): String = withContext(dispatcher) {
        check(draftOwner == owner)
        journal.importPhoto(uri.toUri())
    }

    override suspend fun submit(owner: String, draft: SubmissionDraft) {
        mutex.withLock {
            check(draftOwner == owner)
            val uid = anonymousSession.ensureSignedIn()
            check(uid == owner || owner.isEmpty() && auth.currentUser?.isAnonymous == true)
            withContext(dispatcher) { send(uid, draft) }
        }
    }

    private suspend fun send(uid: String, draft: SubmissionDraft) {
        val veteranId = draft.veteranId
        val before = loadForOwner(uid, veteranId)
        val id = before.attemptId ?: remote.newId()
        check(before.attemptId == null || before.text.trim() == draft.text &&
            before.contact.trim() == draft.contact && before.photoUris == draft.photoUris)
        val paths = draft.photoUris.indices.map { remote.photoPath(id, it) }
        if (!before.writingRecord || !remote.hasCommitted(uid, id, draft, paths)) {
            val attempt = before.copy(attemptId = id)
            journal.save(uid, veteranId, attempt)
            uploadPhotos(uid, draft, paths, attempt)
            journal.save(uid, veteranId, journal.load(uid, veteranId).copy(writingRecord = true))
            remote.commit(uid, id, draft, paths)
        }
        journal.delete(uid, veteranId)
        draft.photoUris.forEach(journal::deletePhoto)
    }

    private suspend fun uploadPhotos(
        uid: String,
        draft: SubmissionDraft,
        paths: List<String>,
        attempt: StoredSubmission
    ) {
        val veteranId = draft.veteranId
        draft.photoUris.forEachIndexed { index, uri ->
            if (index in attempt.completedPhotos) return@forEachIndexed
            remote.upload(uid, paths[index], uri, attempt.photoSessions[index]) { session ->
                synchronized(journal) {
                    val current = journal.load(uid, veteranId)
                    if (current.attemptId == attempt.attemptId && index !in current.completedPhotos) {
                        journal.save(uid, veteranId, current.copy(photoSessions = current.photoSessions + (index to session)))
                    }
                }
            }
            synchronized(journal) {
                val current = journal.load(uid, veteranId)
                journal.save(uid, veteranId, current.copy(
                    completedPhotos = current.completedPhotos + index,
                    photoSessions = current.photoSessions - index
                ))
            }
        }
    }
}
