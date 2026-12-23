package com.gorman.ourmemoryapp.ui.game.route.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import com.gorman.ourmemoryapp.domain.game.repository.GameProgressRepository
import com.gorman.ourmemoryapp.domain.game.repository.RouteQuestsRepository
import com.gorman.ourmemoryapp.ui.common.models.VeteranLink
import com.gorman.ourmemoryapp.ui.game.route.models.MemoryRouteUiState
import com.gorman.ourmemoryapp.ui.game.route.models.QuestCheckMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MemoryRouteViewModel @Inject constructor(
    private val routeQuestsRepository: RouteQuestsRepository,
    private val progressRepository: GameProgressRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MemoryRouteUiState())
    val uiState = _uiState.asStateFlow()

    private var started = false

    fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            val loaded = runCatching { routeQuestsRepository.getRoutes() }.getOrElse { error ->
                if (error is CancellationException) throw error
                emptyList()
            }
            _uiState.update { state ->
                state.copy(routes = loaded.toPersistentList(), loading = false)
            }
        }
        viewModelScope.launch {
            progressRepository.observeProgress().collect { progress ->
                _uiState.update { it.copy(stopScores = progress.routeStopScores.toPersistentMap()) }
            }
        }
    }

    fun selectRoute(index: Int) {
        _uiState.update { state ->
            state.copy(
                selectedRouteIndex = index.coerceIn(0, (state.routes.size - 1).coerceAtLeast(0)),
                selectedStopIndex = 0,
                qrMismatch = false
            )
        }
    }

    fun selectStop(index: Int) {
        _uiState.update { state ->
            val maxIndex = ((state.currentRoute?.stops?.size ?: 1) - 1).coerceAtLeast(0)
            state.copy(selectedStopIndex = index.coerceIn(0, maxIndex), qrMismatch = false)
        }
    }

    fun openQrScanner() {
        _uiState.update { it.copy(showQrScanner = true, qrMismatch = false) }
    }

    fun closeQrScanner() {
        _uiState.update { it.copy(showQrScanner = false) }
    }

    fun onQrScanned(rawValue: String) {
        val stop = _uiState.value.currentStop ?: return
        val scannedVeteranId = VeteranLink.parseVeteranId(rawValue)
        if (scannedVeteranId == stop.veteranId) {
            _uiState.update {
                it.copy(
                    showQrScanner = false,
                    qrMismatch = false,
                    activeCheckpoint = stop,
                    checkpointMode = QuestCheckMode.QR,
                    wrongOptionIndex = null
                )
            }
        } else {
            _uiState.update { it.copy(showQrScanner = false, qrMismatch = true) }
        }
    }

    fun openRemoteCheckpoint() {
        val stop = _uiState.value.currentStop ?: return
        _uiState.update {
            it.copy(
                activeCheckpoint = stop,
                checkpointMode = QuestCheckMode.REMOTE,
                wrongOptionIndex = null,
                qrMismatch = false
            )
        }
    }

    fun dismissCheckpoint() {
        _uiState.update { it.copy(activeCheckpoint = null, checkpointMode = null, wrongOptionIndex = null) }
    }

    fun answerCheckpoint(optionIndex: Int) {
        val state = _uiState.value
        val stop = state.activeCheckpoint ?: return
        val mode = state.checkpointMode ?: return
        if (optionIndex != stop.correctIndex) {
            _uiState.update { it.copy(wrongOptionIndex = optionIndex) }
            return
        }
        _uiState.update { it.copy(activeCheckpoint = null, checkpointMode = null, wrongOptionIndex = null) }
        viewModelScope.launch {
            runCatching {
                progressRepository.mergeAndSave(
                    GameProgress(routeStopScores = mapOf(stop.id to mode.points))
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
            }
            val nextStop = findNextIncompleteStopIndex()
            if (nextStop != null) {
                _uiState.update { it.copy(selectedStopIndex = nextStop) }
            }
        }
    }

    private fun findNextIncompleteStopIndex(): Int? {
        val state = _uiState.value
        val stops = state.currentRoute?.stops.orEmpty()
        return stops.indexOfFirst { (state.stopScores[it.id] ?: 0) == 0 }.takeIf { it >= 0 }
    }
}
