package com.gorman.ourmemoryapp.data.favorites.datasource.local

import kotlinx.coroutines.flow.Flow

interface FavoritesLocalDataSource {
    fun legacy(): Flow<Set<String>>
    fun cached(uid: String): Flow<Set<String>>
    suspend fun cache(uid: String, ids: Set<String>)
    fun observe(): Flow<Set<String>>
    suspend fun set(veteranId: String, isFavorite: Boolean)
    suspend fun clearForAccount(uid: String) = Unit
    suspend fun remap(aliases: Map<String, String>) = Unit
}
