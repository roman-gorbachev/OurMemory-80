package com.gorman.ourmemoryapp.ui.more.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.domain.models.AccountDeletionResult
import com.gorman.ourmemoryapp.domain.models.GoogleSignInResult
import com.gorman.ourmemoryapp.domain.repository.MyRequestsRepository
import com.gorman.ourmemoryapp.domain.repository.ReminderScheduler
import com.gorman.ourmemoryapp.domain.repository.SettingsRepository
import com.gorman.ourmemoryapp.domain.repository.VisitorAccountRepository
import com.gorman.ourmemoryapp.ui.more.models.AccountDeletionStatus
import com.gorman.ourmemoryapp.ui.more.models.MoreUiIntent
import com.gorman.ourmemoryapp.ui.more.models.MoreUiState
import com.gorman.ourmemoryapp.ui.more.models.SignInStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MoreViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val visitorAccountRepository: VisitorAccountRepository,
    myRequestsRepository: MyRequestsRepository
) : ViewModel() {

    private val signInStatus = MutableStateFlow(SignInStatus.IDLE)
    private val deletionStatus = MutableStateFlow(AccountDeletionStatus.IDLE)

    val uiState = combine(
        settingsRepository.observeSettings(),
        myRequestsRepository.observeUnseenCount(),
        visitorAccountRepository.observeAccount().catch { emit(null) },
        signInStatus,
        deletionStatus
    ) { settings, unseenCount, account, status, deleteState ->
        MoreUiState(
            settings = settings,
            unseenRequestsCount = unseenCount,
            account = account,
            signInStatus = status,
            deletionStatus = deleteState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MoreUiState()
    )

    fun onUiIntent(intent: MoreUiIntent) {
        when (intent) {
            MoreUiIntent.OnGoogleSignInStarted -> signInStatus.value = SignInStatus.IN_PROGRESS
            is MoreUiIntent.OnGoogleSignInFailed -> signInStatus.value = intent.status
            is MoreUiIntent.OnGoogleIdToken -> signInWithGoogle(intent.idToken)
            MoreUiIntent.OnSignOutClick -> {
                signInStatus.value = SignInStatus.IDLE
                deletionStatus.value = AccountDeletionStatus.IDLE
                visitorAccountRepository.signOut()
            }
            MoreUiIntent.OnDeleteAccountStarted -> deletionStatus.value = AccountDeletionStatus.IN_PROGRESS
            is MoreUiIntent.OnDeleteAccountFailed -> deletionStatus.value = intent.status
            is MoreUiIntent.OnDeleteAccountToken -> deleteAccount(intent.idToken)
            else -> updateSettings(intent)
        }
    }

    private fun signInWithGoogle(idToken: String) {
        viewModelScope.launch {
            val result = runCatching { visitorAccountRepository.signInWithGoogle(idToken) }.getOrElse {
                if (it is CancellationException) throw it
                GoogleSignInResult.FAILED
            }
            signInStatus.value = if (result == GoogleSignInResult.SUCCESS) SignInStatus.IDLE else SignInStatus.FAILED
        }
    }

    private fun deleteAccount(idToken: String) {
        viewModelScope.launch {
            val result = runCatching { visitorAccountRepository.deleteAccount(idToken) }.getOrElse {
                if (it is CancellationException) throw it
                AccountDeletionResult.FAILED
            }
            deletionStatus.value = if (result == AccountDeletionResult.SUCCESS) {
                AccountDeletionStatus.IDLE
            } else {
                AccountDeletionStatus.FAILED
            }
        }
    }

    private fun updateSettings(intent: MoreUiIntent) {
        viewModelScope.launch {
            when (intent) {
                is MoreUiIntent.OnThemeModeChange -> settingsRepository.setThemeMode(intent.mode)
                is MoreUiIntent.OnTextScaleChange -> settingsRepository.setTextScale(intent.scale)
                is MoreUiIntent.OnVictoryDayReminderChange -> {
                    settingsRepository.setVictoryDayReminder(intent.isEnabled)
                    reminderScheduler.setVictoryDayReminder(intent.isEnabled)
                }
                is MoreUiIntent.OnFavoriteRemindersChange ->
                    settingsRepository.setFavoriteReminders(intent.isEnabled)
                else -> Unit
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
