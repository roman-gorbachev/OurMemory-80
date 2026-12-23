package com.gorman.ourmemoryapp.domain.game.logic

import com.gorman.ourmemoryapp.domain.game.model.GameProgress

object GameProgressMerger {

    fun merge(first: GameProgress, second: GameProgress): GameProgress {
        val merged = GameProgress(
            awardScores = mergeMax(first.awardScores, second.awardScores, GameScoreCalculator.MAX_AWARD_POINTS),
            timelineScores = mergeMax(
                first.timelineScores,
                second.timelineScores,
                GameScoreCalculator.MAX_TIMELINE_POINTS
            ),
            radioScores = mergeMax(first.radioScores, second.radioScores, GameScoreCalculator.MAX_RADIO_POINTS),
            heroScores = mergeMax(first.heroScores, second.heroScores, GameScoreCalculator.MAX_HERO_POINTS),
            routeStopScores = mergeMax(
                first.routeStopScores,
                second.routeStopScores,
                GameScoreCalculator.MAX_ROUTE_STOP_POINTS
            ),
            letterScores = mergeMax(first.letterScores, second.letterScores, GameScoreCalculator.MAX_LETTER_POINTS),
            completedDailies = first.completedDailies union second.completedDailies
        )
        return merged.copy(totalScore = GameScoreCalculator.totalScore(merged))
    }

    private fun mergeMax(left: Map<String, Int>, right: Map<String, Int>, maxPoints: Int): Map<String, Int> {
        val keys = left.keys + right.keys
        return buildMap {
            for (key in keys) {
                val best = maxOf(
                    left[key] ?: GameScoreCalculator.MIN_POINTS,
                    right[key] ?: GameScoreCalculator.MIN_POINTS
                ).coerceIn(GameScoreCalculator.MIN_POINTS, maxPoints)
                if (best > GameScoreCalculator.MIN_POINTS) {
                    put(key, best)
                }
            }
        }
    }
}
