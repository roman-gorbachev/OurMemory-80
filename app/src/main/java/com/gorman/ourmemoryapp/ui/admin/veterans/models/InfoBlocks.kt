package com.gorman.ourmemoryapp.ui.admin.veterans.models

import com.gorman.ourmemoryapp.domain.models.VeteranInfoFormat.DESCRIPTION_SEPARATOR
import com.gorman.ourmemoryapp.domain.models.VeteranInfoFormat.isMedia

fun List<String>.toInfoBlocks(): List<InfoBlock> = map { entry ->
    if (isMedia(entry)) {
        InfoBlock.Media(
            url = entry.substringBefore(DESCRIPTION_SEPARATOR),
            caption = entry.substringAfter(DESCRIPTION_SEPARATOR, missingDelimiterValue = "")
        )
    } else {
        InfoBlock.Paragraph(entry)
    }
}

fun List<InfoBlock>.toVeteransInfo(): List<String> = mapNotNull { block ->
    when (block) {
        is InfoBlock.Paragraph -> block.text.takeIf { it.isNotBlank() }
        is InfoBlock.Media -> if (block.caption.isBlank()) {
            block.url
        } else {
            "${block.url}$DESCRIPTION_SEPARATOR${block.caption}"
        }
    }
}
