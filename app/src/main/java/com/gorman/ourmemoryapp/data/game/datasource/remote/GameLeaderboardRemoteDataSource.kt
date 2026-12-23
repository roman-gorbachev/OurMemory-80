package com.gorman.ourmemoryapp.data.game.datasource.remote

import com.gorman.ourmemoryapp.domain.game.model.LeaderboardEntry
import kotlinx.coroutines.flow.Flow

interface GameLeaderboardRemoteDataSource {
    fun observeTopEntries(limit: Int): Flow<List<LeaderboardEntry>>
    suspend fun isBanned(uid: String): Boolean
    suspend fun writeEntry(uid: String, displayName: String, score: Int, level: Int)
}
