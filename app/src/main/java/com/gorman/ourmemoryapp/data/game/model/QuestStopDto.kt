package com.gorman.ourmemoryapp.data.game.model

import com.gorman.ourmemoryapp.domain.game.model.QuestStop

data class QuestStopDto(
    val id: String? = null,
    val veteranId: String? = null,
    val burialId: String? = null,
    val titleRu: String? = null,
    val titleBe: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val storyRu: String? = null,
    val storyBe: String? = null,
    val questionRu: String? = null,
    val questionBe: String? = null,
    val optionsRu: List<String>? = null,
    val optionsBe: List<String>? = null,
    val correctIndex: Int? = null
) {
    fun toDomainModel(): QuestStop? {
        val safeId = id?.takeIf { it.isNotBlank() } ?: return null
        val safeLat = latitude ?: return null
        val safeLon = longitude ?: return null
        val safeRuTitle = titleRu.orEmpty()
        return QuestStop(
            id = safeId,
            veteranId = veteranId.orEmpty(),
            burialId = burialId.orEmpty(),
            titleRu = safeRuTitle,
            titleBe = titleBe?.takeIf { it.isNotBlank() } ?: safeRuTitle,
            latitude = safeLat,
            longitude = safeLon,
            storyRu = storyRu.orEmpty(),
            storyBe = storyBe?.takeIf { it.isNotBlank() } ?: storyRu.orEmpty(),
            questionRu = questionRu.orEmpty(),
            questionBe = questionBe?.takeIf { it.isNotBlank() } ?: questionRu.orEmpty(),
            optionsRu = optionsRu.orEmpty(),
            optionsBe = optionsBe?.takeIf { it.isNotEmpty() } ?: optionsRu.orEmpty(),
            correctIndex = correctIndex ?: 0
        )
    }
}
