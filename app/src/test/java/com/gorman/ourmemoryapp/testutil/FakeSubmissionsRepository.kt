package com.gorman.ourmemoryapp.testutil

import com.gorman.ourmemoryapp.domain.models.SubmissionDraft
import com.gorman.ourmemoryapp.domain.models.SubmissionFormDraft
import com.gorman.ourmemoryapp.domain.repository.SubmissionsRepository

class FakeSubmissionsRepository(
    private val error: Throwable? = null
) : SubmissionsRepository {

    val drafts = mutableListOf<SubmissionDraft>()

    override val draftOwner = ""

    override suspend fun loadDraft(owner: String, veteranId: String) = SubmissionFormDraft()

    override suspend fun saveDraft(owner: String, veteranId: String, draft: SubmissionFormDraft) = Unit

    override suspend fun importPhoto(owner: String, uri: String) = uri

    override suspend fun submit(owner: String, draft: SubmissionDraft) {
        error?.let { throw it }
        drafts += draft
    }
}
