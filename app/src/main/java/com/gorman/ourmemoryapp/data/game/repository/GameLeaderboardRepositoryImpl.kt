package com.gorman.ourmemoryapp.data.game.repository

import com.gorman.ourmemoryapp.data.game.datasource.remote.GameLeaderboardRemoteDataSource
import com.gorman.ourmemoryapp.domain.game.repository.GameLeaderboardRepository
import com.gorman.ourmemoryapp.domain.models.FeedbackDraft
import com.gorman.ourmemoryapp.domain.models.FeedbackType
import com.gorman.ourmemoryapp.domain.repository.FeedbackRepository
import javax.inject.Inject

class GameLeaderboardRepositoryImpl @Inject constructor(
    private val remoteDataSource: GameLeaderboardRemoteDataSource,
    private val feedbackRepository: FeedbackRepository
) : GameLeaderboardRepository {

    override fun observeTopEntries() = remoteDataSource.observeTopEntries(TOP_LIMIT)

    override suspend fun isUserBanned(uid: String) = remoteDataSource.isBanned(uid)

    override suspend fun publishScore(uid: String, displayName: String, score: Int, level: Int) {
        remoteDataSource.writeEntry(uid, displayName, score, level)
    }

    override suspend fun reportNickname(targetUid: String, displayName: String, reporterContact: String) {
        val draft = FeedbackDraft(
            type = FeedbackType.OTHER,
            text = "$REPORT_PREFIX uid=$targetUid name=$displayName",
            contact = reporterContact,
            veteranId = ""
        )
        feedbackRepository.send(draft)
    }

    companion object {
        private const val TOP_LIMIT = 50
        private const val REPORT_PREFIX = "[Рейтинг] Жалоба на имя:"
    }
}
