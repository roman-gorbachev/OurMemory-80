package com.gorman.ourmemoryapp.data.moderation.datasource.remote

import com.gorman.ourmemoryapp.data.moderation.model.SubmissionDto
import com.gorman.ourmemoryapp.domain.models.SubmissionApproval
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ModerationRemoteDataSource {
    val reviewerUid: String? get() = null
    fun observeSubmissions(): Flow<List<SubmissionDto>>
    fun observeSubmission(id: String): Flow<SubmissionDto> = observeSubmissions().map { list ->
        list.first { it.id == id }
    }
    suspend fun resolvePhotoUrl(photoPath: String): String
    suspend fun approve(approval: SubmissionApproval)
    suspend fun reject(submissionId: String, reply: String)
}
