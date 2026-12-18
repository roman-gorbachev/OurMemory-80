package com.gorman.ourmemoryapp.domain.repository

import com.gorman.ourmemoryapp.domain.models.SubmissionDraft
import com.gorman.ourmemoryapp.domain.models.SubmissionFormDraft

interface SubmissionsRepository {
    val draftOwner: String
    suspend fun loadDraft(owner: String, veteranId: String): SubmissionFormDraft
    suspend fun saveDraft(owner: String, veteranId: String, draft: SubmissionFormDraft)
    suspend fun importPhoto(owner: String, uri: String): String
    suspend fun submit(owner: String, draft: SubmissionDraft)
}
