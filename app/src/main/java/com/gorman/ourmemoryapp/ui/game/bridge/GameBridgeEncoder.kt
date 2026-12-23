package com.gorman.ourmemoryapp.ui.game.bridge

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.gorman.ourmemoryapp.data.game.model.GameProgressStorageDto
import com.gorman.ourmemoryapp.domain.game.model.GameProgress

object GameBridgeEncoder {

    private val gson = Gson()

    fun encodeHostInit(config: GameHostConfig, progress: GameProgress, requestId: String?): String {
        val payload = JsonObject().apply {
            addProperty(FIELD_THEME, if (config.isDarkTheme) THEME_DARK else THEME_LIGHT)
            addProperty(FIELD_FONT_SCALE, config.fontScale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE))
            addProperty(FIELD_LOCALE, normalizeLocale(config.locale))
            add(FIELD_SAFE_AREA, gson.toJsonTree(config.safeArea))
            addProperty(FIELD_REDUCED_MOTION, config.reducedMotion)
            add(
                FIELD_FEATURES,
                JsonObject().apply {
                    addProperty(FIELD_HERO_ENABLED, true)
                    addProperty(FIELD_ROUTE_ENABLED, true)
                    addProperty(FIELD_LEADERBOARD_ENABLED, true)
                    addProperty(FIELD_LETTER_ENABLED, true)
                }
            )
            add(GameBridgeProtocol.FIELD_PROGRESS, gson.toJsonTree(GameProgressStorageDto.fromDomainModel(progress)))
        }
        return encodeEnvelope(GameBridgeProtocol.TYPE_HOST_INIT, payload, requestId)
    }

    fun encodeConfigChanged(config: GameHostConfig): String {
        val payload = JsonObject().apply {
            addProperty(FIELD_THEME, if (config.isDarkTheme) THEME_DARK else THEME_LIGHT)
            addProperty(FIELD_FONT_SCALE, config.fontScale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE))
            addProperty(FIELD_LOCALE, normalizeLocale(config.locale))
            add(FIELD_SAFE_AREA, gson.toJsonTree(config.safeArea))
            addProperty(FIELD_REDUCED_MOTION, config.reducedMotion)
        }
        return encodeEnvelope(GameBridgeProtocol.TYPE_HOST_CONFIG_CHANGED, payload, null)
    }

    fun encodeSaveProgressSuccess(progress: GameProgress, requestId: String?): String {
        val payload = JsonObject().apply {
            addProperty(FIELD_OK, true)
            add(GameBridgeProtocol.FIELD_PROGRESS, gson.toJsonTree(GameProgressStorageDto.fromDomainModel(progress)))
        }
        return encodeEnvelope(GameBridgeProtocol.TYPE_HOST_SAVE_PROGRESS_RESULT, payload, requestId)
    }

    fun encodeSaveProgressError(error: GameBridgeError, requestId: String?): String {
        val payload = JsonObject().apply {
            addProperty(FIELD_OK, false)
            add(FIELD_ERROR, gson.toJsonTree(error))
        }
        return encodeEnvelope(GameBridgeProtocol.TYPE_HOST_SAVE_PROGRESS_RESULT, payload, requestId)
    }

    fun encodeBackPressed(requestId: String) =
        encodeEnvelope(GameBridgeProtocol.TYPE_HOST_BACK_PRESSED, JsonObject(), requestId)

    fun encodeLifecycle(isForeground: Boolean): String {
        val payload = JsonObject().apply {
            addProperty(FIELD_STATE, if (isForeground) STATE_FOREGROUND else STATE_BACKGROUND)
        }
        return encodeEnvelope(GameBridgeProtocol.TYPE_HOST_LIFECYCLE, payload, null)
    }

    fun encodeProgressUpdated(progress: GameProgress): String {
        val payload = JsonObject().apply {
            add(GameBridgeProtocol.FIELD_PROGRESS, gson.toJsonTree(GameProgressStorageDto.fromDomainModel(progress)))
        }
        return encodeEnvelope(GameBridgeProtocol.TYPE_HOST_PROGRESS_UPDATED, payload, null)
    }

    fun encodeHeroesData(heroes: List<GameHeroDto>, requestId: String?): String {
        val payload = JsonObject().apply {
            add(FIELD_HEROES, gson.toJsonTree(heroes))
        }
        return encodeEnvelope(GameBridgeProtocol.TYPE_HOST_HEROES_DATA, payload, requestId)
    }

    fun buildReceiveJsCall(envelopeJson: String) =
        "window.__ourMemoryReceive && window.__ourMemoryReceive(${gson.toJson(envelopeJson)});"

    private fun encodeEnvelope(type: String, payload: JsonObject, id: String?): String {
        val envelope = JsonObject().apply {
            addProperty(GameBridgeProtocol.FIELD_PROTOCOL_VERSION, GameBridgeProtocol.PROTOCOL_VERSION)
            if (id != null) addProperty(GameBridgeProtocol.FIELD_ID, id)
            addProperty(GameBridgeProtocol.FIELD_TYPE, type)
            add(GameBridgeProtocol.FIELD_PAYLOAD, payload)
        }
        return gson.toJson(envelope)
    }

    private fun normalizeLocale(raw: String) = when (raw.lowercase()) {
        LOCALE_BE -> LOCALE_BE
        LOCALE_EN -> LOCALE_EN
        LOCALE_ZH -> LOCALE_ZH
        else -> LOCALE_RU
    }

    private const val FIELD_THEME = "theme"
    private const val FIELD_FONT_SCALE = "fontScale"
    private const val FIELD_LOCALE = "locale"
    private const val FIELD_SAFE_AREA = "safeArea"
    private const val FIELD_REDUCED_MOTION = "reducedMotion"
    private const val FIELD_FEATURES = "features"
    private const val FIELD_HERO_ENABLED = "heroEnabled"
    private const val FIELD_ROUTE_ENABLED = "routeEnabled"
    private const val FIELD_LEADERBOARD_ENABLED = "leaderboardEnabled"
    private const val FIELD_LETTER_ENABLED = "letterEnabled"
    private const val FIELD_OK = "ok"
    private const val FIELD_ERROR = "error"
    private const val FIELD_STATE = "state"
    private const val FIELD_HEROES = "heroes"
    private const val THEME_LIGHT = "light"
    private const val THEME_DARK = "dark"
    private const val STATE_FOREGROUND = "foreground"
    private const val STATE_BACKGROUND = "background"
    private const val LOCALE_RU = "ru"
    private const val LOCALE_BE = "be"
    private const val LOCALE_EN = "en"
    private const val LOCALE_ZH = "zh"
    private const val MIN_FONT_SCALE = 0.85f
    private const val MAX_FONT_SCALE = 1.6f
}
