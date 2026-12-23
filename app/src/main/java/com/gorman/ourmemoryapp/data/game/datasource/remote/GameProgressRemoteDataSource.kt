package com.gorman.ourmemoryapp.data.game.datasource.remote

import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import kotlinx.coroutines.flow.Flow

interface GameProgressRemoteDataSource {
    fun observe(uid: String): Flow<GameProgress?>
    suspend fun read(uid: String): GameProgress?
    suspend fun write(uid: String, progress: GameProgress)
}
