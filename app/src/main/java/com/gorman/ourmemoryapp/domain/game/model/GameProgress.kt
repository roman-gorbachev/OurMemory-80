package com.gorman.ourmemoryapp.domain.game.model

data class GameProgress(
    val awardScores: Map<String, Int> = emptyMap(),
    val timelineScores: Map<String, Int> = emptyMap(),
    val radioScores: Map<String, Int> = emptyMap(),
    val heroScores: Map<String, Int> = emptyMap(),
    val routeStopScores: Map<String, Int> = emptyMap(),
    val letterScores: Map<String, Int> = emptyMap(),
    val completedDailies: Set<String> = emptySet(),
    val totalScore: Int = 0
)
