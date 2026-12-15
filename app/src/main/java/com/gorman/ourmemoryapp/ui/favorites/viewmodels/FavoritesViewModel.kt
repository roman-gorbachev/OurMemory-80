package com.gorman.ourmemoryapp.ui.favorites.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.domain.repository.FavoritesRepository
import com.gorman.ourmemoryapp.domain.repository.VeteransRepository
import com.gorman.ourmemoryapp.ui.favorites.models.FavoritesUiIntent
import com.gorman.ourmemoryapp.ui.favorites.models.FavoritesUiState
import com.gorman.ourmemoryapp.ui.favorites.models.toFavoriteUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val favoritesRepository: FavoritesRepository,
    private val veteransRepository: VeteransRepository
) : ViewModel() {

    val errors = kotlinx.coroutines.flow.MutableSharedFlow<Unit>()

    val options = favoritesRepository.importOptions().map { (uid, ids) ->
        uid to if (ids.isEmpty()) {
            emptyList()
        } else {
            veteransRepository.getAllVeterans()
                .filter { it.id in ids }.map { it.toFavoriteUi() }
        }
    }.catch { errors.emit(Unit) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), null)

    fun importSelected(uid: String?, ids: Set<String>) = update { favoritesRepository.importSelected(uid, ids) }

    val uiState = favoritesRepository.observeFavorites()
        .map { favorites ->
            FavoritesUiState.Success(
                veteransRepository.getAllVeterans()
                    .filter { it.id in favorites }
                    .map { it.toFavoriteUi() }
                    .toPersistentList()
            )
        }
        .catch<FavoritesUiState> { error ->
            Log.e(LOG_TAG, "Failed to load favorites " + error.javaClass.simpleName)
            emit(FavoritesUiState.Error)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(0, 0),
            initialValue = FavoritesUiState.Loading
        )

    fun onUiIntent(intent: FavoritesUiIntent) {
        when (intent) {
            is FavoritesUiIntent.OnRemove -> toggle(intent.veteranId)
            is FavoritesUiIntent.OnUndoRemove -> toggle(intent.veteranId)
        }
    }

    private fun toggle(veteranId: String) = update { favoritesRepository.toggle(veteranId) }

    private fun update(action: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { action() }.onFailure {
                if (it is kotlinx.coroutines.CancellationException) throw it
                errors.emit(Unit)
            }
        }
    }

    companion object {
        private const val LOG_TAG = "FavoritesViewModel"
    }
}
