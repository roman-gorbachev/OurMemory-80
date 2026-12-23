package com.gorman.ourmemoryapp.ui.game.leaderboard.models

import com.gorman.ourmemoryapp.domain.game.model.LeaderboardEntry
import com.gorman.ourmemoryapp.domain.game.model.LeaderboardNicknameError
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class GameLeaderboardUiState(
    val entries: ImmutableList<LeaderboardEntry> = persistentListOf(),
    val currentUid: String? = null,
    val currentScore: Int = 0,
    val currentLevel: Int = 1,
    val nicknameInput: String = "",
    val nicknameError: LeaderboardNicknameError? = null,
    val isBanned: Boolean = false,
    val isPublishing: Boolean = false,
    val publishSuccess: Boolean = false,
    val publishFailed: Boolean = false,
    val reportingEntry: LeaderboardEntry? = null,
    val reportSent: Boolean = false,
    val loading: Boolean = true
)
