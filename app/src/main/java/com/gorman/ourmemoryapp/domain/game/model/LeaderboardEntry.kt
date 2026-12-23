package com.gorman.ourmemoryapp.domain.game.model

data class LeaderboardEntry(
    val uid: String,
    val displayName: String,
    val score: Int,
    val level: Int,
    val updatedAt: Long
)
