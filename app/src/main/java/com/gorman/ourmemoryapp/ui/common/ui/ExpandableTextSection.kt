package com.gorman.ourmemoryapp.ui.common.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import com.gorman.ourmemoryapp.domain.models.BiographyLink
import androidx.compose.ui.unit.dp
import com.gorman.ourmemoryapp.R
import kotlinx.collections.immutable.ImmutableList

@Composable
fun ExpandableTextSection(
    title: String,
    paragraphs: ImmutableList<String>,
    modifier: Modifier = Modifier,
    links: Map<String, List<BiographyLink>> = emptyMap(),
    onVeteranClick: (String) -> Unit = {}
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var firstParagraphOverflows by remember { mutableStateOf(false) }
    val visibleParagraphs = if (expanded) paragraphs else paragraphs.take(1)

    Column(modifier = modifier.fillMaxWidth()) {
        SectionTitle(text = title)
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            visibleParagraphs.forEachIndexed { index, paragraph ->
                val linkColor = MaterialTheme.colorScheme.primary
                Text(
                    text = buildAnnotatedString {
                        var offset = 0
                        links[paragraph].orEmpty().sortedBy { it.start }.forEach { link ->
                            if (link.validIn(paragraph) && link.start >= offset) {
                                append(paragraph.substring(offset, link.start))
                                withLink(LinkAnnotation.Clickable(
                                    tag = link.targetId,
                                    styles = TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                                    linkInteractionListener = { onVeteranClick(link.targetId) }
                                )) { append(paragraph.substring(link.start, link.end)) }
                                offset = link.end
                            }
                        }
                        append(paragraph.substring(offset))
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { layout ->
                        if (index == 0 && !expanded) firstParagraphOverflows = layout.hasVisualOverflow
                    }
                )
            }
        }
        if (paragraphs.size > 1 || firstParagraphOverflows || expanded) {
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Text(text = stringResource(if (expanded) R.string.rollup else R.string.expand))
            }
        }
    }
}

private const val COLLAPSED_MAX_LINES = 8
