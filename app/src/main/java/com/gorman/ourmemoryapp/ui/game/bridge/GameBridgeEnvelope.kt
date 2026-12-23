package com.gorman.ourmemoryapp.ui.game.bridge

import com.google.gson.JsonElement

data class GameBridgeEnvelope(
    val protocolVersion: Int,
    val id: String?,
    val type: String,
    val payload: JsonElement?
)
