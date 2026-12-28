package com.gorman.ourmemoryapp.ui.common.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VeteranLinkTest {

    @Test
    fun parsesVeteranIdFromOurLink() {
        assertEquals("10", VeteranLink.parseVeteranId("https://chatroom-85fb8.web.app/veteran/10"))
        assertEquals("10", VeteranLink.parseVeteranId(" https://chatroom-85fb8.web.app/veteran/10/?utm=qr "))
        assertEquals("10", VeteranLink.parseVeteranId("https://ourmemory-promo.web.app/veteran/10"))
        assertEquals("10", VeteranLink.parseVeteranId(" https://ourmemory-promo.web.app/veteran/10/?utm=qr "))
    }

    @Test
    fun parsesFirebasePushKey() {
        val id = "-Ocp5_oEzV64RxoFIb-Z"

        assertEquals(id, VeteranLink.parseVeteranId(VeteranLink.forId(id)))
        assertEquals(id, VeteranLink.parseVeteranId("${VeteranLink.PROMO_BASE_URL}/$id"))
    }

    @Test
    fun rejectsForeignAndEmptyCodes() {
        assertNull(VeteranLink.parseVeteranId("https://example.com/veteran/10"))
        assertNull(VeteranLink.parseVeteranId("https://chatroom-85fb8.web.app/veteran/"))
        assertNull(VeteranLink.parseVeteranId("https://ourmemory-promo.web.app/veteran/"))
        assertNull(VeteranLink.parseVeteranId(""))
        assertNull(VeteranLink.parseVeteranId("https://chatroom-85fb8.web.app/veteran/10/photos"))
        assertNull(VeteranLink.parseVeteranId("https://ourmemory-promo.web.app/veteran/10/photos"))
    }
}
