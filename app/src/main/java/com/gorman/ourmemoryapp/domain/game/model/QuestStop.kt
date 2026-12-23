package com.gorman.ourmemoryapp.domain.game.model

data class QuestStop(
    val id: String,
    val veteranId: String,
    val burialId: String,
    val nameRu: String,
    val nameBe: String,
    val years: String,
    val latitude: Double,
    val longitude: Double,
    val storyRu: String,
    val storyBe: String,
    val questionRu: String,
    val questionBe: String,
    val optionsRu: List<String>,
    val optionsBe: List<String>,
    val correctIndex: Int
)
