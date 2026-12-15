package com.gorman.ourmemoryapp.domain.repository

import kotlinx.coroutines.flow.Flow

interface FavoritesRepository {
    fun importOptions(): Flow<Pair<String?, Set<String>>>
    suspend fun importSelected(uid: String?, ids: Set<String>)
    fun observeFavorites(): Flow<Set<String>>
    suspend fun toggle(veteranId: String)
}
