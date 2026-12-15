package com.gorman.ourmemoryapp.ui.tours.models

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet

sealed interface TourUiState {
    data object Loading : TourUiState
    data class Success(
        val title: String,
        val description: String,
        val stops: ImmutableList<TourStopUi>,
        val selectedStopIndex: Int?,
        val visitedStops: ImmutableSet<Int>,
        val archived: Set<Int> = emptySet()
    ) : TourUiState
    data object Error : TourUiState
}
