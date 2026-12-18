package com.gorman.ourmemoryapp.data.submissions.model

internal data class StoredSubmission(
    val text: String = "",
    val contact: String = "",
    val photoUris: List<String> = emptyList(),
    val consent: Boolean = false,
    val attemptId: String? = null,
    val completedPhotos: Set<Int> = emptySet(),
    val photoSessions: Map<Int, String> = emptyMap(),
    val writingRecord: Boolean = false
)
