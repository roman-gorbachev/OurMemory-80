package com.gorman.ourmemoryapp.game

import com.gorman.ourmemoryapp.data.account.datasource.remote.GoogleAccountRemoteDataSource
import com.gorman.ourmemoryapp.data.game.datasource.local.GameProgressLocalDataSource
import com.gorman.ourmemoryapp.data.game.datasource.remote.GameProgressRemoteDataSource
import com.gorman.ourmemoryapp.data.game.repository.GameProgressRepositoryImpl
import com.gorman.ourmemoryapp.domain.game.logic.GameProgressMerger
import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import com.gorman.ourmemoryapp.domain.models.VisitorAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class GameProgressSyncTest {

    @Test
    fun reconcilesGuestAndRemoteProgressWithoutLosingEitherDevice() = runBlocking {
        val local = FakeLocalDataSource(
            GameProgress(
                awardScores = mapOf("award_01" to AWARD_POINTS),
                completedDailies = setOf("2026-05-01"),
                totalScore = AWARD_POINTS + DAILY_POINTS
            )
        )
        val remote = FakeRemoteDataSource(
            GameProgress(
                routeStopScores = mapOf("route_1_stop_1" to ROUTE_QR_POINTS),
                completedDailies = setOf("2026-05-01", "2026-05-02"),
                totalScore = ROUTE_QR_POINTS + DAILY_POINTS * 2
            )
        )
        val account = FakeAccountDataSource(UID)
        val repo = GameProgressRepositoryImpl(local, remote, account)

        val synced = repo.getProgress()
        assertEquals(AWARD_POINTS, synced.awardScores["award_01"])
        assertEquals(ROUTE_QR_POINTS, synced.routeStopScores["route_1_stop_1"])
        assertEquals(setOf("2026-05-01", "2026-05-02"), synced.completedDailies)
        assertEquals(AWARD_POINTS + ROUTE_QR_POINTS + DAILY_POINTS * 2, synced.totalScore)
        assertEquals(synced, local.read())
        assertEquals(synced, remote.read(UID))
    }

    @Test
    fun mergesAndPushesProgressWhenSignedIn() = runBlocking {
        val local = FakeLocalDataSource(GameProgress())
        val remote = FakeRemoteDataSource(null)
        val account = FakeAccountDataSource(UID)
        val repo = GameProgressRepositoryImpl(local, remote, account)

        val saved = repo.mergeAndSave(
            GameProgress(letterScores = mapOf("letter_01" to LETTER_POINTS))
        )
        assertEquals(LETTER_POINTS, saved.totalScore)
        assertEquals(LETTER_POINTS, remote.read(UID)?.totalScore)
    }

    private class FakeLocalDataSource(initial: GameProgress) : GameProgressLocalDataSource {
        private val flow = MutableStateFlow(initial)
        override fun observe(): Flow<GameProgress> = flow
        override suspend fun read() = flow.value
        override suspend fun mergeAndSave(incoming: GameProgress): GameProgress {
            val merged = GameProgressMerger.merge(flow.value, incoming)
            flow.value = merged
            return merged
        }
        override suspend fun clear() {
            flow.value = GameProgress()
        }
    }

    private class FakeRemoteDataSource(initial: GameProgress?) : GameProgressRemoteDataSource {
        private val flow = MutableStateFlow(initial)
        override fun observe(uid: String): Flow<GameProgress?> = flow
        override suspend fun read(uid: String) = flow.value
        override suspend fun write(uid: String, progress: GameProgress) {
            flow.value = progress
        }
    }

    private class FakeAccountDataSource(uid: String?) : GoogleAccountRemoteDataSource {
        private val ownerFlow = MutableStateFlow(uid)
        override fun observeOwner(): Flow<String?> = ownerFlow
        override fun observeAccount(): Flow<VisitorAccount?> = MutableStateFlow(null)
        override suspend fun signInWithGoogle(idToken: String): VisitorAccount? = null
        override suspend fun reauthenticateWithGoogle(idToken: String): VisitorAccount? = null
        override suspend fun deleteCurrentUser() = Unit
        override fun signOut() {
            ownerFlow.value = null
        }
    }

    companion object {
        private const val UID = "user_123"
        private const val AWARD_POINTS = 10
        private const val ROUTE_QR_POINTS = 40
        private const val LETTER_POINTS = 30
        private const val DAILY_POINTS = 50
    }
}
