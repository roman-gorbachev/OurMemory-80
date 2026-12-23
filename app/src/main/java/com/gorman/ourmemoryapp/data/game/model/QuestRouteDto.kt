package com.gorman.ourmemoryapp.data.game.model

import com.gorman.ourmemoryapp.domain.game.model.QuestRoute

data class QuestRouteDto(
    val id: String? = null,
    val titleRu: String? = null,
    val titleBe: String? = null,
    val stops: List<QuestStopDto>? = null
) {
    fun toDomainModel(): QuestRoute? {
        val safeId = id?.takeIf { it.isNotBlank() } ?: return null
        val safeRuTitle = titleRu.orEmpty()
        val parsedStops = stops.orEmpty().mapNotNull { it.toDomainModel() }
        return if (parsedStops.isEmpty()) {
            null
        } else {
            QuestRoute(
                id = safeId,
                titleRu = safeRuTitle,
                titleBe = titleBe?.takeIf { it.isNotBlank() } ?: safeRuTitle,
                stops = parsedStops
            )
        }
    }
}
