package com.gorman.ourmemoryapp.ui.admin.veterans.models

import com.gorman.ourmemoryapp.data.firebase.validKey
import com.gorman.ourmemoryapp.domain.models.ContentLanguage
import com.gorman.ourmemoryapp.domain.models.Tour
import com.gorman.ourmemoryapp.domain.models.TourStop
import com.gorman.ourmemoryapp.ui.tours.models.stopKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorParityTest {
    @Test
    fun captionsArePreservedAndOnlyNewPhotosPropagate() {
        val original = VeteranForm().addPhoto("https://example.org/a")
        val english = original.copy(language = ContentLanguage.ENGLISH).withText { it.copy(name = "Name") }
        val translated = english.withText {
            val photo = InfoBlock.Media("https://example.org/a", "A")
            it.copy(blocks = kotlinx.collections.immutable.persistentListOf(photo))
        }
        val updated = translated.copy(language = null)
            .addPhoto("https://example.org/b").addPhoto("https://example.org/b")
        val blocks = updated.translations.getValue(ContentLanguage.ENGLISH).blocks
        assertEquals(listOf("https://example.org/a|A", "https://example.org/b"), blocks.toVeteransInfo())
        assertEquals(1, updated.translations.size)
    }

    @Test
    fun biographyWithEmbeddedLinksAndRepeatedParagraphsRoundTrips() {
        val paragraph = "Read https://example.org"
        val entries = listOf(paragraph, paragraph, "https://example.org/a|first|second")
        val blocks = entries.toInfoBlocks()
        assertTrue(blocks.first() is InfoBlock.Paragraph)
        assertEquals(InfoBlock.Media("https://example.org/a", "first|second"), blocks.last())
        assertEquals(entries, blocks.toVeteransInfo())
    }

    @Test
    fun keysRejectParentOrNestedPaths() {
        listOf("", " ", "a/b", ".", "#", "[key]", "a$").forEach {
            assertTrue(runCatching { validKey(it) }.isFailure)
        }
    }

    @Test
    fun routeKeysSurviveReorderAndDistinguishRepeatedBurials() {
        val a = TourStop("a")
        val b = TourStop("b")
        assertEquals(listOf("a:1", "b:1", "a:2"), Tour(stops = listOf(a, b, a)).stopKeys())
        assertEquals(listOf("b:1", "a:1", "a:2"), Tour(stops = listOf(b, a, a)).stopKeys())
    }
}
