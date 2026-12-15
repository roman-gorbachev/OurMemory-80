package com.gorman.ourmemoryapp.ui.admin.home.models

data class AdminHomeUiState(
    val email: String = "",
    val isSuperAdmin: Boolean = false,
    val pendingSubmissionsCount: Int? = null,
    val newFeedbackCount: Int? = null,
    val contentCounts: ContentCounts = ContentCounts()
)
