package com.gorman.ourmemoryapp.ui.game.models

sealed interface GameWebUiState {
    data object Loading : GameWebUiState
    data object Ready : GameWebUiState
    data object Error : GameWebUiState
}
