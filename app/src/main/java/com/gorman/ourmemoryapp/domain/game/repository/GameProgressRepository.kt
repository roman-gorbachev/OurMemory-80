package com.gorman.ourmemoryapp.domain.game.repository

import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import kotlinx.coroutines.flow.Flow

interface GameProgressRepository {
    fun observeProgress(): Flow<GameProgress>
    suspend fun getProgress(): GameProgress
    suspend fun mergeAndSave(incoming: GameProgress): GameProgress
    suspend fun clearLocal()
}
