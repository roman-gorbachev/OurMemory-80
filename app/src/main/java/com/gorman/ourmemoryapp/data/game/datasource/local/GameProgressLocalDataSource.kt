package com.gorman.ourmemoryapp.data.game.datasource.local

import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import kotlinx.coroutines.flow.Flow

interface GameProgressLocalDataSource {
    fun observe(): Flow<GameProgress>
    suspend fun read(): GameProgress
    suspend fun mergeAndSave(incoming: GameProgress): GameProgress
    suspend fun clear()
}
