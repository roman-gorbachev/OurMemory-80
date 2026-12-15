package com.gorman.ourmemoryapp.domain.repository

import kotlinx.coroutines.flow.Flow

interface TourProgressRepository {
    fun observeProgress(): Flow<Map<String, Set<String>>>
    suspend fun toggleStop(tourId: String, stop: String)
    fun legacy(tourId: String): Flow<Set<Int>>
    suspend fun confirm(tourId: String, stops: Set<String>)
    suspend fun reset(tourId: String)
}
