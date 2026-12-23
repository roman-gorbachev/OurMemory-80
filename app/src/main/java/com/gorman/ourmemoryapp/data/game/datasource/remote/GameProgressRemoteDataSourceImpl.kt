package com.gorman.ourmemoryapp.data.game.datasource.remote

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import com.gorman.ourmemoryapp.domain.game.logic.GameScoreCalculator
import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class GameProgressRemoteDataSourceImpl @Inject constructor(
    @param:MemoryRoot private val root: DatabaseReference
) : GameProgressRemoteDataSource {

    override fun observe(uid: String): Flow<GameProgress?> = callbackFlow {
        val ref = progressRef(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(parseSnapshot(snapshot))
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    override suspend fun read(uid: String): GameProgress? =
        parseSnapshot(progressRef(uid).get().await())

    override suspend fun write(uid: String, progress: GameProgress) {
        val payload = mapOf(
            FIELD_AWARD_SCORES to progress.awardScores,
            FIELD_TIMELINE_SCORES to progress.timelineScores,
            FIELD_RADIO_SCORES to progress.radioScores,
            FIELD_HERO_SCORES to progress.heroScores,
            FIELD_ROUTE_STOP_SCORES to progress.routeStopScores,
            FIELD_LETTER_SCORES to progress.letterScores,
            FIELD_COMPLETED_DAILIES to progress.completedDailies.sorted(),
            FIELD_TOTAL_SCORE to progress.totalScore.coerceIn(0, MAX_STORED_SCORE),
            FIELD_UPDATED_AT to ServerValue.TIMESTAMP
        )
        progressRef(uid).setValue(payload).await()
    }

    private fun progressRef(uid: String) =
        root.child(DatabaseNodes.USERS).child(uid).child(DatabaseNodes.GAME_PROGRESS)

    private fun parseSnapshot(snapshot: DataSnapshot): GameProgress? {
        if (!snapshot.exists()) return null
        val base = GameProgress(
            awardScores = readScoreMap(snapshot.child(FIELD_AWARD_SCORES)),
            timelineScores = readScoreMap(snapshot.child(FIELD_TIMELINE_SCORES)),
            radioScores = readScoreMap(snapshot.child(FIELD_RADIO_SCORES)),
            heroScores = readScoreMap(snapshot.child(FIELD_HERO_SCORES)),
            routeStopScores = readScoreMap(snapshot.child(FIELD_ROUTE_STOP_SCORES)),
            letterScores = readScoreMap(snapshot.child(FIELD_LETTER_SCORES)),
            completedDailies = readDailies(snapshot.child(FIELD_COMPLETED_DAILIES))
        )
        return base.copy(totalScore = GameScoreCalculator.totalScore(base))
    }

    private fun readScoreMap(snapshot: DataSnapshot): Map<String, Int> = buildMap {
        snapshot.children.forEach { child ->
            val key = child.key ?: return@forEach
            val value = (child.value as? Number)?.toInt() ?: return@forEach
            put(key, value)
        }
    }

    private fun readDailies(snapshot: DataSnapshot): Set<String> = buildSet {
        snapshot.children.forEach { child ->
            val value = child.value as? String ?: return@forEach
            if (value.isNotBlank()) add(value)
        }
    }

    companion object {
        private const val FIELD_AWARD_SCORES = "awardScores"
        private const val FIELD_TIMELINE_SCORES = "timelineScores"
        private const val FIELD_RADIO_SCORES = "radioScores"
        private const val FIELD_HERO_SCORES = "heroScores"
        private const val FIELD_ROUTE_STOP_SCORES = "routeStopScores"
        private const val FIELD_LETTER_SCORES = "letterScores"
        private const val FIELD_COMPLETED_DAILIES = "completedDailies"
        private const val FIELD_TOTAL_SCORE = "totalScore"
        private const val FIELD_UPDATED_AT = "updatedAt"
        private const val MAX_STORED_SCORE = 10000
    }
}
