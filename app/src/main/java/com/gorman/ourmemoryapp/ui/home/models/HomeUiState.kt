package com.gorman.ourmemoryapp.ui.home.models

import com.gorman.ourmemoryapp.domain.models.Veteran
import com.gorman.ourmemoryapp.ui.common.models.VeteranCategory
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(
        val veterans: ImmutableList<Veteran> = persistentListOf(),
        val totalCount: Int = 0,
        val search: String = "",
        val categories: ImmutableSet<VeteranCategory> = VeteranCategory.all,
        val anniversaries: ImmutableList<AnniversaryUi> = persistentListOf(),
        val isRefreshing: Boolean = false
    ) : HomeUiState
    data class Error(val throwable: Throwable) : HomeUiState
}
