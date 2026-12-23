package com.gorman.ourmemoryapp.data.game.datasource.remote

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import com.gorman.ourmemoryapp.domain.game.model.LeaderboardEntry
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class GameLeaderboardRemoteDataSourceImpl @Inject constructor(
    @param:MemoryRoot private val root: DatabaseReference
) : GameLeaderboardRemoteDataSource {

    override fun observeTopEntries(limit: Int): Flow<List<LeaderboardEntry>> = callbackFlow {
        val query = root.child(DatabaseNodes.GAME_LEADERBOARD)
            .orderByChild(FIELD_SCORE)
            .limitToLast(limit)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val entries = snapshot.children.mapNotNull(::parseEntry)
                    .sortedWith(compareByDescending<LeaderboardEntry> { it.score }.thenBy { it.updatedAt })
                trySend(entries)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    override suspend fun isBanned(uid: String): Boolean =
        root.child(DatabaseNodes.LEADERBOARD_BANS).child(uid).get().await().exists()

    override suspend fun writeEntry(uid: String, displayName: String, score: Int, level: Int) {
        val payload = mapOf(
            FIELD_DISPLAY_NAME to displayName.trim(),
            FIELD_SCORE to score.coerceIn(0, MAX_SCORE),
            FIELD_LEVEL to level.coerceIn(MIN_LEVEL, MAX_LEVEL),
            FIELD_UPDATED_AT to ServerValue.TIMESTAMP
        )
        root.child(DatabaseNodes.GAME_LEADERBOARD).child(uid).setValue(payload).await()
    }

    private fun parseEntry(snapshot: DataSnapshot): LeaderboardEntry? {
        val uid = snapshot.key?.takeIf { it.isNotBlank() } ?: return null
        val displayName = snapshot.child(FIELD_DISPLAY_NAME).getValue(String::class.java)?.trim()
            ?.takeIf { it.isNotBlank() } ?: return null
        val score = (snapshot.child(FIELD_SCORE).value as? Number)?.toInt() ?: return null
        val level = (snapshot.child(FIELD_LEVEL).value as? Number)?.toInt() ?: MIN_LEVEL
        val updatedAt = (snapshot.child(FIELD_UPDATED_AT).value as? Number)?.toLong() ?: 0L
        return LeaderboardEntry(uid, displayName, score, level, updatedAt)
    }

    companion object {
        private const val FIELD_DISPLAY_NAME = "displayName"
        private const val FIELD_SCORE = "score"
        private const val FIELD_LEVEL = "level"
        private const val FIELD_UPDATED_AT = "updatedAt"
        private const val MAX_SCORE = 10000
        private const val MIN_LEVEL = 1
        private const val MAX_LEVEL = 5
    }
}
