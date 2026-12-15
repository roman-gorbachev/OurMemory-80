package com.gorman.ourmemoryapp.ui.admin.veterans.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.data.firebase.VeteranEditorialDataSource
import com.gorman.ourmemoryapp.domain.repository.VeteransRepository
import com.gorman.ourmemoryapp.ui.admin.veterans.models.AdminVeteransUiEvent
import com.gorman.ourmemoryapp.ui.admin.veterans.models.AdminVeteransUiState
import com.gorman.ourmemoryapp.ui.admin.veterans.models.toAdminItemUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminVeteransViewModel @Inject constructor(
    private val editorial: VeteranEditorialDataSource,
    private val veteransRepository: VeteransRepository
) : ViewModel() {

    private val search = MutableStateFlow("")
    private val reloads = MutableStateFlow(0)

    val uiState = observeAdminVeteransUiState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AdminVeteransUiState.Loading
    )

    fun onUiEvent(event: AdminVeteransUiEvent) {
        when (event) {
            is AdminVeteransUiEvent.OnSearchChange -> search.value = event.search
            AdminVeteransUiEvent.OnScreenResumed -> reloads.update { it + 1 }
        }
    }

    fun setColor(id: String, color: String?) = viewModelScope.launch {
        runCatching { editorial.setColor(id, color) }
            .onFailure {
                Log.e(LOG_TAG, "Failed to write veteran color " + it.javaClass.simpleName)
                colorError.value = true
            }
    }

    val colorError = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeAdminVeteransUiState() = reloads
        .flatMapLatest { flow { emit(veteransRepository.getAllVeterans()) } }
        .combine(editorial.colors()) { veterans, colors -> veterans to colors }
        .combine(search) { (veterans, colors), search ->
            AdminVeteransUiState.Success(
                items = veterans
                    .filter { it.name.contains(search.trim(), ignoreCase = true) }
                    .sortedBy { it.id.toLongOrNull() ?: Long.MAX_VALUE }
                    .map { it.toAdminItemUi().copy(color = colors[it.id]) }
                    .toPersistentList(),
                search = search
            )
        }
        .catch<AdminVeteransUiState> { error ->
            Log.e(LOG_TAG, "Failed to load veterans " + error.javaClass.simpleName)
            emit(AdminVeteransUiState.Error)
        }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5000L
        private const val LOG_TAG = "AdminVeteransViewModel"
    }
}
