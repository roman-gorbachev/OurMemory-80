package com.gorman.ourmemoryapp.ui.map.models

import com.gorman.ourmemoryapp.ui.common.models.VeteranCategory

sealed interface MapUiIntent {
    data class OnCategoryToggle(val category: VeteranCategory) : MapUiIntent
    data class OnMarkerClick(val burialId: String) : MapUiIntent
    data object OnSheetDismiss : MapUiIntent
}
