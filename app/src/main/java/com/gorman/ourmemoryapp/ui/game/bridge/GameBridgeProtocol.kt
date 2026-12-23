package com.gorman.ourmemoryapp.ui.game.bridge

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.gorman.ourmemoryapp.data.game.model.GameProgressStorageDto
import com.gorman.ourmemoryapp.domain.game.model.GameProgress

object GameBridgeProtocol {

    private val gson = Gson()

    fun isAllowedOrigin(origin: String?) = origin == ALLOWED_ORIGIN

    fun isAllowedNavigationUrl(url: String?) =
        !url.isNullOrBlank() && url.startsWith(ALLOWED_GAME_URL_PREFIX)

    fun parseIncoming(raw: String): ParsedBridgeMessage {
        val root = runCatching { JsonParser.parseString(raw) }.getOrNull()
        val obj = root?.takeIf { it.isJsonObject }?.asJsonObject
        val requestId = obj?.get(FIELD_ID)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
        val version = obj?.get(FIELD_PROTOCOL_VERSION)
            ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
            ?.asInt
        val type = obj?.get(FIELD_TYPE)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
        return when {
            obj == null -> ParsedBridgeMessage.Invalid(
                GameBridgeError(CODE_INVALID_PAYLOAD, MSG_MALFORMED_JSON, false)
            )
            version != PROTOCOL_VERSION -> ParsedBridgeMessage.Invalid(
                GameBridgeError(CODE_UNSUPPORTED_VERSION, MSG_UNSUPPORTED_VERSION, false),
                requestId
            )
            type.isNullOrBlank() -> ParsedBridgeMessage.Invalid(
                GameBridgeError(CODE_INVALID_PAYLOAD, MSG_MISSING_TYPE, false),
                requestId
            )
            else -> ParsedBridgeMessage.Valid(
                GameBridgeEnvelope(
                    protocolVersion = version,
                    id = requestId,
                    type = type,
                    payload = obj.get(FIELD_PAYLOAD)
                )
            )
        }
    }

    fun parseSaveProgress(envelope: GameBridgeEnvelope): GameProgress? {
        val obj = envelope.payload?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val progressElement = obj.get(FIELD_PROGRESS) ?: return null
        return runCatching {
            gson.fromJson(progressElement, GameProgressStorageDto::class.java)?.toDomainModel()
        }.getOrNull()
    }

    fun parseBackHandled(envelope: GameBridgeEnvelope): Boolean {
        val obj = envelope.payload?.takeIf { it.isJsonObject }?.asJsonObject ?: return false
        val handled = obj.get(FIELD_HANDLED) ?: return false
        return handled.isJsonPrimitive && handled.asJsonPrimitive.isBoolean && handled.asBoolean
    }

    fun parseHapticKind(envelope: GameBridgeEnvelope): String? {
        val obj = envelope.payload?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val kind = obj.get(FIELD_KIND) ?: return null
        return kind.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
    }

    fun parseRequestedVeteranIds(envelope: GameBridgeEnvelope): List<String> {
        val obj = envelope.payload?.takeIf { it.isJsonObject }?.asJsonObject ?: return emptyList()
        val array = obj.get(FIELD_VETERAN_IDS)?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        return array.mapNotNull { item ->
            item.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString?.takeIf { it.isNotBlank() }
        }
    }

    fun parseOpenVeteranId(envelope: GameBridgeEnvelope): String? {
        val obj = envelope.payload?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val id = obj.get(FIELD_VETERAN_ID) ?: return null
        return id.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString?.takeIf { it.isNotBlank() }
    }

    const val PROTOCOL_VERSION = 1
    const val BRIDGE_NAME = "OurMemoryHost"
    const val ALLOWED_ORIGIN = "https://appassets.androidplatform.net"
    const val ALLOWED_GAME_URL_PREFIX = "https://appassets.androidplatform.net/game/"
    const val GAME_ENTRY_URL = "https://appassets.androidplatform.net/game/index.html"
    const val ASSET_PATH_PREFIX = "/game/"
    const val MEDIA_PATH_PREFIX = "/media/"
    const val ASSET_DIRECTORY = "game-web"

    const val TYPE_WEB_READY = "web:ready"
    const val TYPE_WEB_SAVE_PROGRESS = "web:saveProgress"
    const val TYPE_WEB_BACK_RESULT = "web:backResult"
    const val TYPE_WEB_CLOSE = "web:close"
    const val TYPE_WEB_HAPTIC = "web:haptic"
    const val TYPE_WEB_REQUEST_HEROES = "web:requestHeroes"
    const val TYPE_WEB_OPEN_VETERAN = "web:openVeteran"
    const val TYPE_WEB_OPEN_MEMORY_ROUTE = "web:openMemoryRoute"
    const val TYPE_WEB_OPEN_LEADERBOARD = "web:openLeaderboard"
    const val TYPE_HOST_INIT = "host:init"
    const val TYPE_HOST_CONFIG_CHANGED = "host:configChanged"
    const val TYPE_HOST_PROGRESS_UPDATED = "host:progressUpdated"
    const val TYPE_HOST_SAVE_PROGRESS_RESULT = "host:saveProgressResult"
    const val TYPE_HOST_HEROES_DATA = "host:heroesData"
    const val TYPE_HOST_BACK_PRESSED = "host:backPressed"
    const val TYPE_HOST_LIFECYCLE = "host:lifecycle"

    const val CODE_UNSUPPORTED_VERSION = "UNSUPPORTED_VERSION"
    const val CODE_INVALID_PAYLOAD = "INVALID_PAYLOAD"
    const val CODE_STORAGE_ERROR = "STORAGE_ERROR"

    const val HAPTIC_SELECTION = "selection"
    const val HAPTIC_SUCCESS = "success"
    const val HAPTIC_ERROR = "error"

    const val FIELD_PROTOCOL_VERSION = "protocolVersion"
    const val FIELD_ID = "id"
    const val FIELD_TYPE = "type"
    const val FIELD_PAYLOAD = "payload"
    const val FIELD_PROGRESS = "progress"

    private const val FIELD_HANDLED = "handled"
    private const val FIELD_KIND = "kind"
    private const val FIELD_VETERAN_IDS = "veteranIds"
    private const val FIELD_VETERAN_ID = "veteranId"
    private const val MSG_MALFORMED_JSON = "Malformed JSON envelope"
    private const val MSG_UNSUPPORTED_VERSION = "Unsupported bridge protocol version"
    private const val MSG_MISSING_TYPE = "Missing message type"
}
