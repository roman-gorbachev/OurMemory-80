package com.gorman.ourmemoryapp.data.game.model

import com.gorman.ourmemoryapp.domain.game.logic.GameScoreCalculator
import com.gorman.ourmemoryapp.domain.game.model.GameProgress

data class GameProgressStorageDto(
    val awardScores: Map<String, Int>? = null,
    val timelineScores: Map<String, Int>? = null,
    val radioScores: Map<String, Int>? = null,
    val heroScores: Map<String, Int>? = null,
    val routeStopScores: Map<String, Int>? = null,
    val letterScores: Map<String, Int>? = null,
    val completedDailies: List<String>? = null,
    val totalScore: Int? = null
) {
    fun toDomainModel(): GameProgress {
        val base = GameProgress(
            awardScores = awardScores.orEmpty(),
            timelineScores = timelineScores.orEmpty(),
            radioScores = radioScores.orEmpty(),
            heroScores = heroScores.orEmpty(),
            routeStopScores = routeStopScores.orEmpty(),
            letterScores = letterScores.orEmpty(),
            completedDailies = completedDailies.orEmpty().toSet()
        )
        return base.copy(totalScore = GameScoreCalculator.totalScore(base))
    }

    companion object {
        fun fromDomainModel(progress: GameProgress) = GameProgressStorageDto(
            awardScores = progress.awardScores,
            timelineScores = progress.timelineScores,
            radioScores = progress.radioScores,
            heroScores = progress.heroScores,
            routeStopScores = progress.routeStopScores,
            letterScores = progress.letterScores,
            completedDailies = progress.completedDailies.sorted(),
            totalScore = progress.totalScore
        )
    }
}
