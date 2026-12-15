package com.gorman.ourmemoryapp.testutil

import com.gorman.ourmemoryapp.domain.repository.TourProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeTourProgressRepository(
    progress: Map<String, Set<String>> = emptyMap()
) : TourProgressRepository {

    val progress = MutableStateFlow(progress)

    override fun observeProgress() = progress

    override suspend fun toggleStop(tourId: String, stop: String) {
        progress.update { current ->
            val visited = current[tourId].orEmpty()
            current + (tourId to if (stop in visited) visited - stop else visited + stop)
        }
    }

    override fun legacy(tourId: String) = MutableStateFlow(emptySet<Int>())

    override suspend fun confirm(tourId: String, stops: Set<String>) {
        progress.update { it + (tourId to stops) }
    }

    override suspend fun reset(tourId: String) {
        progress.update { it - tourId }
    }
}
