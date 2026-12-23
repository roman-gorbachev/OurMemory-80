package com.gorman.ourmemoryapp.game

import com.gorman.ourmemoryapp.domain.game.logic.GameProgressMerger
import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import com.gorman.ourmemoryapp.ui.game.bridge.GameBridgeProtocol
import com.gorman.ourmemoryapp.ui.game.bridge.ParsedBridgeMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameBridgeProtocolTest {

    @Test
    fun rejectsUnsupportedProtocolVersion() {
        val raw = """{"protocolVersion":99,"id":"w_1","type":"web:ready","payload":{}}"""
        val parsed = GameBridgeProtocol.parseIncoming(raw)
        assertTrue(parsed is ParsedBridgeMessage.Invalid)
        val invalid = parsed as ParsedBridgeMessage.Invalid
        assertEquals(GameBridgeProtocol.CODE_UNSUPPORTED_VERSION, invalid.error.code)
        assertEquals("w_1", invalid.requestId)
    }

    @Test
    fun rejectsMalformedJson() {
        val parsed = GameBridgeProtocol.parseIncoming("{broken")
        assertTrue(parsed is ParsedBridgeMessage.Invalid)
        assertEquals(GameBridgeProtocol.CODE_INVALID_PAYLOAD, (parsed as ParsedBridgeMessage.Invalid).error.code)
    }

    @Test
    fun enforcesStrictOriginAndNavigationAllowlist() {
        assertTrue(GameBridgeProtocol.isAllowedOrigin("https://appassets.androidplatform.net"))
        assertFalse(GameBridgeProtocol.isAllowedOrigin("https://example.com"))
        assertFalse(GameBridgeProtocol.isAllowedOrigin("file://"))
        assertTrue(GameBridgeProtocol.isAllowedNavigationUrl("https://appassets.androidplatform.net/game/index.html"))
        assertFalse(GameBridgeProtocol.isAllowedNavigationUrl("https://example.com/game/index.html"))
    }

    @Test
    fun parsesSaveProgressAndMergesWithoutOverwritingRoutePoints() {
        val existing = GameProgress(
            routeStopScores = mapOf("route_1_stop_0" to ROUTE_QR_POINTS),
            totalScore = ROUTE_QR_POINTS
        )
        val raw = """{
            "protocolVersion":1,
            "id":"w_2",
            "type":"web:saveProgress",
            "payload":{"progress":{"timelineScores":{"timeline_set_01":20},"completedDailies":[]}}
        }"""
        val valid = GameBridgeProtocol.parseIncoming(raw) as ParsedBridgeMessage.Valid
        val incoming = GameBridgeProtocol.parseSaveProgress(valid.envelope)!!
        val merged = GameProgressMerger.merge(existing, incoming)
        assertEquals(ROUTE_QR_POINTS, merged.routeStopScores["route_1_stop_0"])
        assertEquals(TIMELINE_MAX_POINTS, merged.timelineScores["timeline_set_01"])
        assertEquals(ROUTE_QR_POINTS + TIMELINE_MAX_POINTS, merged.totalScore)
    }

    @Test
    fun parsesRequestHeroesAndOpenVeteranPayloads() {
        val heroesRaw = """{
            "protocolVersion":1,
            "id":"w_3",
            "type":"web:requestHeroes",
            "payload":{"veteranIds":["v_1","v_2",""]}
        }"""
        val heroesMsg = GameBridgeProtocol.parseIncoming(heroesRaw) as ParsedBridgeMessage.Valid
        assertEquals(listOf("v_1", "v_2"), GameBridgeProtocol.parseRequestedVeteranIds(heroesMsg.envelope))

        val openRaw = """{
            "protocolVersion":1,
            "type":"web:openVeteran",
            "payload":{"veteranId":"v_42"}
        }"""
        val openMsg = GameBridgeProtocol.parseIncoming(openRaw) as ParsedBridgeMessage.Valid
        assertEquals("v_42", GameBridgeProtocol.parseOpenVeteranId(openMsg.envelope))
    }

    companion object {
        private const val ROUTE_QR_POINTS = 40
        private const val TIMELINE_MAX_POINTS = 20
    }
}
