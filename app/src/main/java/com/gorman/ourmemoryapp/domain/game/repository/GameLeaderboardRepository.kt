package com.gorman.ourmemoryapp.domain.game.repository

import com.gorman.ourmemoryapp.domain.game.model.LeaderboardEntry
import kotlinx.coroutines.flow.Flow

interface GameLeaderboardRepository {
    fun observeTopEntries(): Flow<List<LeaderboardEntry>>
    suspend fun isUserBanned(uid: String): Boolean
    suspend fun publishScore(uid: String, displayName: String, score: Int, level: Int)
    suspend fun reportNickname(targetUid: String, displayName: String, reporterContact: String)
}
