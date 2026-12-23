package com.gorman.ourmemoryapp.ui.game.bridge

data class GameBridgeError(
    val code: String,
    val message: String,
    val retryable: Boolean
)
