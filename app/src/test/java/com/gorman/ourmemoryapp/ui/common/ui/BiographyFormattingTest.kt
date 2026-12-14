package com.gorman.ourmemoryapp.ui.common.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import com.gorman.ourmemoryapp.domain.models.BiographyLink
import org.junit.Assert.assertEquals
import org.junit.Test

class BiographyFormattingTest {
    @Test
    fun justifiesAndIndentsOnlyTheFirstLine() {
        val style = TextStyle.Default.forBiography()

        assertEquals(TextAlign.Justify, style.textAlign)
        assertEquals(2.em, style.textIndent?.firstLine)
        assertEquals(0.em, style.textIndent?.restLine)
    }

    @Test
    fun keepsLineBreaksAndLinkOffsets() {
        val text = "Минск\n\nДругой ветеран — Иванов\nАрхив"
        val name = "Иванов"
        val start = text.indexOf(name)
        val link = BiographyLink("allInfo", text, start, start + name.length, "42")
        val links = listOf(link, link.copy(targetId = "43"), link.copy(end = text.length + 1))
        val result = sectionText(text, links, Color.Blue) {}
        val range = result.getLinkAnnotations(0, text.length).single()

        assertEquals(text, result.text)
        assertEquals(name, result.text.substring(range.start, range.end))
    }
}
