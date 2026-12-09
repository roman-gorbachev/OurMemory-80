package com.gorman.ourmemoryapp.ui.home.models

import com.gorman.ourmemoryapp.ui.common.models.VeteranCategory

sealed interface HomeUiIntent {
    data class OnCategoryToggle(val category: VeteranCategory) : HomeUiIntent
    data class OnSearchChange(val text: String) : HomeUiIntent
    data object OnRefresh : HomeUiIntent
}
