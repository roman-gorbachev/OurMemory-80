package com.gorman.ourmemoryapp.ui.game.bridge

data class GameHeroDto(
    val id: String,
    val fullName: String,
    val years: String,
    val category: String,
    val baseInfo: String,
    val baseInfoBe: String?,
    val rewardIds: List<Int>,
    val portraitUrl: String
)
