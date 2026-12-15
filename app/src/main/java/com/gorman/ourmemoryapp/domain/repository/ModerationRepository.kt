package com.gorman.ourmemoryapp.domain.repository

import com.gorman.ourmemoryapp.domain.models.Submission
import com.gorman.ourmemoryapp.domain.models.SubmissionApproval
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ModerationRepository {
    val reviewerUid: String? get() = null
    fun observeSubmissions(): Flow<List<Submission>>
    fun observeSubmission(id: String): Flow<Submission> = observeSubmissions().map { list ->
        list.first { it.id == id }
    }
    suspend fun resolvePhotoUrls(photoPaths: List<String>): List<String>
    suspend fun approve(approval: SubmissionApproval)
    suspend fun reject(submissionId: String, reply: String)
}
