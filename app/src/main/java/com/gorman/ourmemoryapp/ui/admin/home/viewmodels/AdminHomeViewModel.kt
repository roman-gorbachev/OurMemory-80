package com.gorman.ourmemoryapp.ui.admin.home.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.di.annotation.IoDispatcher
import com.gorman.ourmemoryapp.domain.repository.AuthRepository
import com.gorman.ourmemoryapp.ui.admin.home.models.AdminHomeUiEvent
import com.gorman.ourmemoryapp.ui.admin.home.models.AdminHomeUiState
import com.gorman.ourmemoryapp.ui.admin.home.models.ContentCounts
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AdminHomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val counts: com.gorman.ourmemoryapp.data.content.AdminCounts,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val uiState = observeAdminHomeUiState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AdminHomeUiState()
    )

    fun onUiEvent(event: AdminHomeUiEvent) {
        when (event) {
            AdminHomeUiEvent.OnSignOutClick -> authRepository.signOut()
        }
    }

    private fun observeAdminHomeUiState(): Flow<AdminHomeUiState> = combine(
        authRepository.observeSession(),
        counts.pending().withAvailability(),
        counts.feedback().withAvailability(),
        observeContentCounts()
    ) { session, pendingSubmissionsCount, newFeedbackCount, contentCounts ->
        AdminHomeUiState(
            email = session.email,
            isSuperAdmin = session.isSuperAdmin,
            pendingSubmissionsCount = pendingSubmissionsCount,
            newFeedbackCount = newFeedbackCount,
            contentCounts = contentCounts
        )
    }

    private fun observeContentCounts() = flow {
        emit(
            ContentCounts(
                veterans = counts.size(DatabaseNodes.VETERANS),
                burials = counts.size(DatabaseNodes.BURIALS),
                tours = counts.size(DatabaseNodes.TOURS)
            )
        )
    }
        .onStart { emit(ContentCounts()) }
        .catch { emit(ContentCounts()) }
        .flowOn(ioDispatcher)

    private fun Flow<Int>.withAvailability(): Flow<Int?> = kotlinx.coroutines.flow.flow<Int?> {
        collect { emit(it) }
    }.onStart { emit(null) }.catch { emit(null) }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
