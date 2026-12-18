package com.gorman.ourmemoryapp.domain.models

data class SubmissionFormDraft(
    val text: String = "",
    val contact: String = "",
    val photoUris: List<String> = emptyList(),
    val hasConsent: Boolean = false,
    val isSending: Boolean = false
)
