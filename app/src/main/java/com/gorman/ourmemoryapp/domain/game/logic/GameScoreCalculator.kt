package com.gorman.ourmemoryapp.domain.game.logic

import com.gorman.ourmemoryapp.domain.game.model.GameProgress

object GameScoreCalculator {

    fun totalScore(progress: GameProgress): Int {
        val awards = sumClamped(progress.awardScores, MAX_AWARD_POINTS)
        val timeline = sumClamped(progress.timelineScores, MAX_TIMELINE_POINTS)
        val radio = sumClamped(progress.radioScores, MAX_RADIO_POINTS)
        val heroes = progress.heroScores.values
            .map { it.coerceIn(MIN_POINTS, MAX_HERO_POINTS) }
            .sortedDescending()
            .take(MAX_COUNTED_HEROES)
            .sum()
        val routes = sumClamped(progress.routeStopScores, MAX_ROUTE_STOP_POINTS)
        val letters = sumClamped(progress.letterScores, MAX_LETTER_POINTS)
        val dailies = progress.completedDailies.size * DAILY_CHALLENGE_POINTS
        return awards + timeline + radio + heroes + routes + letters + dailies
    }

    private fun sumClamped(scores: Map<String, Int>, maxPoints: Int) =
        scores.values.sumOf { it.coerceIn(MIN_POINTS, maxPoints) }

    const val MIN_POINTS = 0
    const val MAX_AWARD_POINTS = 10
    const val MAX_TIMELINE_POINTS = 20
    const val MAX_RADIO_POINTS = 15
    const val MAX_HERO_POINTS = 10
    const val MAX_COUNTED_HEROES = 40
    const val MAX_ROUTE_STOP_POINTS = 40
    const val MAX_LETTER_POINTS = 30
    const val DAILY_CHALLENGE_POINTS = 50
}
