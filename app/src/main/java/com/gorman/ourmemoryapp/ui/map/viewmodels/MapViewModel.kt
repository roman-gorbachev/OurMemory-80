package com.gorman.ourmemoryapp.ui.map.viewmodels

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.di.annotation.IoDispatcher
import com.gorman.ourmemoryapp.domain.models.Burial
import com.gorman.ourmemoryapp.domain.models.Screen
import com.gorman.ourmemoryapp.domain.models.Veteran
import com.gorman.ourmemoryapp.domain.repository.BurialsRepository
import com.gorman.ourmemoryapp.domain.repository.TourProgressRepository
import com.gorman.ourmemoryapp.domain.repository.ToursRepository
import com.gorman.ourmemoryapp.domain.repository.VeteransRepository
import com.gorman.ourmemoryapp.ui.common.models.BurialType
import com.gorman.ourmemoryapp.ui.common.models.VeteranCategory
import com.gorman.ourmemoryapp.ui.common.models.toExternalModel
import com.gorman.ourmemoryapp.ui.map.models.BurialDetailsUi
import com.gorman.ourmemoryapp.ui.map.models.BurialMarkerUi
import com.gorman.ourmemoryapp.ui.map.models.MapUiIntent
import com.gorman.ourmemoryapp.ui.map.models.MapUiState
import com.gorman.ourmemoryapp.ui.map.models.toShortUi
import com.gorman.ourmemoryapp.ui.tours.models.TourSummaryUi
import com.gorman.ourmemoryapp.ui.tours.models.toSummaryUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val burialsRepository: BurialsRepository,
    private val veteransRepository: VeteransRepository,
    private val toursRepository: ToursRepository,
    private val tourProgressRepository: TourProgressRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val focusedBurialId: String? = savedStateHandle[Screen.BurialMapScreen.BURIAL_ID_ARG]
    private val selectedBurialId = MutableStateFlow(focusedBurialId)
    private val categoriesState = MutableStateFlow(VeteranCategory.all)
    private val resolvedPhotos = mutableMapOf<String, String>()

    val uiState = observeMapUiState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MapUiState.Loading
    )

    fun onUiIntent(intent: MapUiIntent) {
        when (intent) {
            is MapUiIntent.OnMarkerClick -> selectedBurialId.value = intent.burialId
            MapUiIntent.OnSheetDismiss -> selectedBurialId.value = null
            is MapUiIntent.OnCategoryToggle -> categoriesState.update { categories ->
                if (intent.category in categories) {
                    categories.removing(intent.category)
                } else {
                    categories.adding(intent.category)
                }
            }
        }
    }

    private fun observeMapUiState(): Flow<MapUiState> = combine(
        flow { emit(loadCemetery()) },
        categoriesState,
        selectedBurialId,
        tourProgressRepository.observeProgress()
    ) { cemetery, categories, selectedId, progress ->
        MapUiState.Success(
            markers = cemetery.visibleMarkers(categories).toPersistentList(),
            selectedBurial = selectedId?.let { burialDetails(cemetery, it) },
            focusedBurialId = focusedBurialId,
            categories = categories,
            tours = cemetery.tours
                .map { it.copy(visitedCount = it.stopKeys.count(progress[it.id].orEmpty()::contains)) }
                .toPersistentList()
        ) as MapUiState
    }.flowOn(
        ioDispatcher
    ).catch { error ->
        Log.e(LOG_TAG, "Failed to load cemetery map " + error.javaClass.simpleName)
        emit(MapUiState.Error)
    }

    private suspend fun loadCemetery() = coroutineScope {
        val burials = async { burialsRepository.getAllBurials() }
        val veterans = async { veteransRepository.getAllVeterans() }
        val tours = async { loadTours(burials.await().filter { it.hasCoordinates() }.map { it.id }.toSet()) }
        Cemetery(
            tours = tours.await(),
            burials = burials.await().filter { it.hasCoordinates() },
            veteransByBurial = veterans.await().filter { it.burialId.isNotBlank() }.groupBy { it.burialId }
        )
    }

    private suspend fun burialDetails(cemetery: Cemetery, burialId: String): BurialDetailsUi? {
        val burial = cemetery.burials.firstOrNull { it.id == burialId } ?: return null
        return BurialDetailsUi(
            burial = burial.toExternalModel(),
            type = BurialType.fromValue(burial.type),
            photo = resolvedPhotos.getOrPut(burial.photo) { veteransRepository.resolveDirectUrl(burial.photo) },
            description = burial.description,
            veterans = cemetery.veteransByBurial[burialId].orEmpty().map { it.toShortUi() }.toPersistentList()
        )
    }

    private suspend fun loadTours(visible: Set<String>) = runCatching { toursRepository.getAllTours() }
        .onFailure { Log.e(LOG_TAG, "Failed to load tours " + it.javaClass.simpleName) }
        .getOrDefault(emptyList())
        .filter { it.stops.isNotEmpty() }
        .map { tour ->
            val summary = tour.toSummaryUi()
            val keys = summary.stopKeys.filterIndexed { index, _ -> tour.stops[index].burialId in visible }
            summary.copy(stopKeys = keys, stopsCount = keys.size)
        }
        .filter { it.stopsCount > 0 }
        .toPersistentList()

    private fun Burial.hasCoordinates() = latitude != 0.0 || longitude != 0.0

    private data class Cemetery(
        val tours: ImmutableList<TourSummaryUi>,
        val burials: List<Burial>,
        val veteransByBurial: Map<String, List<Veteran>>
    ) {
        fun visibleMarkers(categories: ImmutableSet<VeteranCategory>): List<BurialMarkerUi> {
            return burials
                .filter { burial ->
                    val veterans = veteransByBurial[burial.id].orEmpty()
                    veterans.isEmpty() || veterans.any {
                        VeteranCategory.matches(it.category, categories, it.secondaryCategory)
                    }
                }
                .map { BurialMarkerUi(id = it.id, latitude = it.latitude, longitude = it.longitude) }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5000L
        private const val LOG_TAG = "MapViewModel"
    }
}
