package com.gorman.ourmemoryapp.ui.game.route.models

import com.gorman.ourmemoryapp.domain.game.model.QuestRoute
import com.gorman.ourmemoryapp.domain.game.model.QuestStop
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

data class MemoryRouteUiState(
    val routes: ImmutableList<QuestRoute> = persistentListOf(),
    val selectedRouteIndex: Int = 0,
    val selectedStopIndex: Int = 0,
    val stopScores: ImmutableMap<String, Int> = persistentMapOf(),
    val activeCheckpoint: QuestStop? = null,
    val checkpointMode: QuestCheckMode? = null,
    val wrongOptionIndex: Int? = null,
    val showQrScanner: Boolean = false,
    val qrMismatch: Boolean = false,
    val loading: Boolean = true
) {
    val currentRoute: QuestRoute?
        get() = routes.getOrNull(selectedRouteIndex)

    val currentStop: QuestStop?
        get() = currentRoute?.stops?.getOrNull(selectedStopIndex)
}
