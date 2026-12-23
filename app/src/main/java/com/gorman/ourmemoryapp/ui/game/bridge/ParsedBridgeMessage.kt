package com.gorman.ourmemoryapp.ui.game.bridge

sealed interface ParsedBridgeMessage {
    data class Valid(val envelope: GameBridgeEnvelope) : ParsedBridgeMessage
    data class Invalid(val error: GameBridgeError, val requestId: String? = null) : ParsedBridgeMessage
}
