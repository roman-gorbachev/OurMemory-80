package com.gorman.ourmemoryapp.ui.details.models

import com.gorman.ourmemoryapp.domain.models.AudioItem
import com.gorman.ourmemoryapp.domain.models.BiographyLink
import com.gorman.ourmemoryapp.domain.models.Veteran
import com.gorman.ourmemoryapp.ui.common.models.BurialUi
import com.gorman.ourmemoryapp.ui.common.models.MediaUi
import kotlinx.collections.immutable.ImmutableList

sealed interface DetailsUiState {
    data object Loading : DetailsUiState
    data class Success(
        val veteran: Veteran,
        val rewards: ImmutableList<RewardUi>,
        val paragraphs: ImmutableList<String>,
        val media: ImmutableList<MediaUi>,
        val audio: AudioItem?,
        val burial: BurialUi?,
        val biographyLinks: Map<String, List<BiographyLink>> = emptyMap()
    ) : DetailsUiState
    data object Error : DetailsUiState
}
