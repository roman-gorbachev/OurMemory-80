package com.gorman.ourmemoryapp.ui.game.bridge

data class GameHostConfig(
    val isDarkTheme: Boolean,
    val fontScale: Float,
    val locale: String,
    val safeArea: GameSafeArea,
    val reducedMotion: Boolean
)
