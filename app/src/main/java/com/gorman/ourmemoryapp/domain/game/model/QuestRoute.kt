package com.gorman.ourmemoryapp.domain.game.model

data class QuestRoute(
    val id: String,
    val titleRu: String,
    val titleBe: String,
    val subtitleRu: String,
    val subtitleBe: String,
    val stops: List<QuestStop>
)
