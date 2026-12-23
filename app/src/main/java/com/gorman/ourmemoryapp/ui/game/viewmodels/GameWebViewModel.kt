package com.gorman.ourmemoryapp.ui.game.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.di.annotation.IoDispatcher
import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import com.gorman.ourmemoryapp.domain.game.repository.GameProgressRepository
import com.gorman.ourmemoryapp.domain.models.Veteran
import com.gorman.ourmemoryapp.domain.repository.VeteransRepository
import com.gorman.ourmemoryapp.ui.game.bridge.GameBridgeEncoder
import com.gorman.ourmemoryapp.ui.game.bridge.GameBridgeError
import com.gorman.ourmemoryapp.ui.game.bridge.GameBridgeProtocol
import com.gorman.ourmemoryapp.ui.game.bridge.GameHeroDto
import com.gorman.ourmemoryapp.ui.game.bridge.GameHostConfig
import com.gorman.ourmemoryapp.ui.game.models.GameWebUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

@HiltViewModel
class GameWebViewModel @Inject constructor(
    private val progressRepository: GameProgressRepository,
    private val veteransRepository: VeteransRepository,
    @param:IoDispatcher val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow<GameWebUiState>(GameWebUiState.Loading)
    val uiState = _uiState.asStateFlow()

    val progress = progressRepository.observeProgress().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    private val portraitUrls = ConcurrentHashMap<String, String>()

    fun onWebReady(config: GameHostConfig, requestId: String?, sendToWeb: (String) -> Unit) {
        viewModelScope.launch {
            val current = runCatching { progressRepository.getProgress() }.getOrElse { error ->
                if (error is CancellationException) throw error
                GameProgress()
            }
            sendToWeb(GameBridgeEncoder.encodeHostInit(config, current, requestId))
            _uiState.value = GameWebUiState.Ready
        }
    }

    fun onSaveProgress(incoming: GameProgress, requestId: String?, sendToWeb: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { progressRepository.mergeAndSave(incoming) }
                .onSuccess { merged ->
                    sendToWeb(GameBridgeEncoder.encodeSaveProgressSuccess(merged, requestId))
                }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    sendToWeb(
                        GameBridgeEncoder.encodeSaveProgressError(
                            GameBridgeError(
                                code = GameBridgeProtocol.CODE_STORAGE_ERROR,
                                message = STORAGE_ERROR_MESSAGE,
                                retryable = true
                            ),
                            requestId
                        )
                    )
                }
        }
    }

    fun onRequestHeroes(veteranIds: List<String>, requestId: String?, sendToWeb: (String) -> Unit) {
        viewModelScope.launch {
            val veterans = runCatching { veteransRepository.getAllVeterans() }.getOrElse { error ->
                if (error is CancellationException) throw error
                emptyList()
            }
            val requestedSet = veteranIds.toSet()
            val selected = if (requestedSet.isEmpty()) {
                veterans.take(DEFAULT_HERO_BATCH)
            } else {
                veterans.filter { it.id in requestedSet }
            }
            val dtos = selected.map { veteran ->
                if (veteran.portrait.isNotBlank()) {
                    portraitUrls[veteran.id] = veteran.portrait
                }
                veteran.toGameHeroDto()
            }
            sendToWeb(GameBridgeEncoder.encodeHeroesData(dtos, requestId))
        }
    }

    suspend fun resolvePortraitUrl(veteranId: String): String? {
        val rawUrl = portraitUrls[veteranId] ?: run {
            val found = runCatching { veteransRepository.getAllVeterans() }.getOrElse { error ->
                if (error is CancellationException) throw error
                emptyList()
            }.firstOrNull { it.id == veteranId }?.portrait.orEmpty()
            if (found.isNotBlank()) portraitUrls[veteranId] = found
            found
        }
        return if (rawUrl.isBlank()) {
            null
        } else {
            runCatching { veteransRepository.resolveDirectUrl(rawUrl) }.getOrElse { error ->
                if (error is CancellationException) throw error
                rawUrl
            }
        }
    }

    fun onLoadFailed() {
        _uiState.value = GameWebUiState.Error
    }

    fun onRetry() {
        _uiState.value = GameWebUiState.Loading
    }

    private fun Veteran.toGameHeroDto(): GameHeroDto {
        val parsedRewards = rewards.split(REWARD_DELIMITER)
            .mapNotNull { it.trim().toIntOrNull() }
            .distinct()
        return GameHeroDto(
            id = id,
            fullName = name,
            years = years,
            category = category,
            baseInfo = baseInfo,
            baseInfoBe = translations[LOCALE_BE]?.baseInfo?.takeIf { it.isNotBlank() },
            rewardIds = parsedRewards,
            portraitUrl = "$MEDIA_VETERAN_URL_PREFIX$id"
        )
    }

    companion object {
        private const val STORAGE_ERROR_MESSAGE = "Failed to persist game progress"
        private const val STOP_TIMEOUT_MILLIS = 5000L
        private const val DEFAULT_HERO_BATCH = 48
        private const val LOCALE_BE = "be"
        private const val MEDIA_VETERAN_URL_PREFIX = "/media/veteran/"
        private val REWARD_DELIMITER = Regex("[,;\\s]+")
    }
}
