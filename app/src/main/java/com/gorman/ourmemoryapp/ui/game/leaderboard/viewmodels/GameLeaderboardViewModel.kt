package com.gorman.ourmemoryapp.ui.game.leaderboard.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.domain.game.logic.GameRankCalculator
import com.gorman.ourmemoryapp.domain.game.logic.LeaderboardNicknameValidator
import com.gorman.ourmemoryapp.domain.game.model.LeaderboardEntry
import com.gorman.ourmemoryapp.domain.game.repository.GameLeaderboardRepository
import com.gorman.ourmemoryapp.domain.game.repository.GameProgressRepository
import com.gorman.ourmemoryapp.domain.repository.ContentCheckRepository
import com.gorman.ourmemoryapp.domain.repository.VisitorAccountRepository
import com.gorman.ourmemoryapp.ui.game.leaderboard.models.GameLeaderboardUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GameLeaderboardViewModel @Inject constructor(
    private val leaderboardRepository: GameLeaderboardRepository,
    private val progressRepository: GameProgressRepository,
    private val accountRepository: VisitorAccountRepository,
    private val contentCheckRepository: ContentCheckRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameLeaderboardUiState())
    val uiState = _uiState.asStateFlow()

    private var started = false
    private var accountEmail = ""

    fun start() {
        if (started) return
        started = true
        observeLeaderboard()
        observeProgress()
        observeAccount()
    }

    fun onNicknameChange(value: String) {
        _uiState.update {
            it.copy(
                nicknameInput = value.take(MAX_NICKNAME_LENGTH),
                nicknameError = null,
                publishSuccess = false,
                publishFailed = false
            )
        }
    }

    fun publishCurrentScore() {
        val state = _uiState.value
        val uid = state.currentUid ?: return
        if (state.isBanned || state.isPublishing) return
        val error = LeaderboardNicknameValidator.validate(state.nicknameInput, contentCheckRepository)
        if (error != null) {
            _uiState.update { it.copy(nicknameError = error) }
            return
        }
        _uiState.update { it.copy(isPublishing = true, publishFailed = false, publishSuccess = false) }
        viewModelScope.launch {
            val published = runCatching {
                leaderboardRepository.publishScore(
                    uid = uid,
                    displayName = state.nicknameInput.trim(),
                    score = state.currentScore,
                    level = state.currentLevel
                )
            }.fold(
                onSuccess = { true },
                onFailure = { failure ->
                    if (failure is CancellationException) throw failure
                    false
                }
            )
            _uiState.update {
                it.copy(isPublishing = false, publishSuccess = published, publishFailed = !published)
            }
        }
    }

    fun requestReport(entry: LeaderboardEntry) {
        _uiState.update { it.copy(reportingEntry = entry, reportSent = false) }
    }

    fun dismissReport() {
        _uiState.update { it.copy(reportingEntry = null) }
    }

    fun confirmReport() {
        val target = _uiState.value.reportingEntry ?: return
        _uiState.update { it.copy(reportingEntry = null) }
        viewModelScope.launch {
            runCatching {
                leaderboardRepository.reportNickname(target.uid, target.displayName, accountEmail)
            }.onSuccess {
                _uiState.update { it.copy(reportSent = true) }
            }.onFailure { error ->
                if (error is CancellationException) throw error
            }
        }
    }

    private fun observeLeaderboard() {
        viewModelScope.launch {
            leaderboardRepository.observeTopEntries()
                .catch { emit(emptyList()) }
                .collect { entries ->
                    _uiState.update { state ->
                        val existingName = entries.firstOrNull { it.uid == state.currentUid }?.displayName
                        state.copy(
                            entries = entries.toPersistentList(),
                            nicknameInput = state.nicknameInput.ifBlank { existingName.orEmpty() },
                            loading = false
                        )
                    }
                }
        }
    }

    private fun observeProgress() {
        viewModelScope.launch {
            progressRepository.observeProgress().collect { progress ->
                val score = progress.totalScore
                val level = GameRankCalculator.levelForScore(score)
                _uiState.update { it.copy(currentScore = score, currentLevel = level) }
            }
        }
    }

    private fun observeAccount() {
        viewModelScope.launch {
            accountRepository.observeAccount().collect { account ->
                accountEmail = account?.email.orEmpty()
                val uid = account?.uid
                val banned = if (uid != null) {
                    runCatching { leaderboardRepository.isUserBanned(uid) }.getOrElse { error ->
                        if (error is CancellationException) throw error
                        false
                    }
                } else {
                    false
                }
                _uiState.update { state ->
                    val defaultName = state.nicknameInput.ifBlank {
                        account?.name?.take(MAX_NICKNAME_LENGTH).orEmpty()
                    }
                    state.copy(
                        currentUid = uid,
                        isBanned = banned,
                        nicknameInput = defaultName
                    )
                }
            }
        }
    }

    companion object {
        private const val MAX_NICKNAME_LENGTH = 24
    }
}
