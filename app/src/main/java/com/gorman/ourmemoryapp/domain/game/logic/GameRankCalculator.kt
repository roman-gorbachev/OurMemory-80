package com.gorman.ourmemoryapp.domain.game.logic

object GameRankCalculator {

    fun levelForScore(score: Int): Int {
        val safeScore = score.coerceAtLeast(MIN_SCORE)
        return when {
            safeScore >= CHRONICLER_MIN_SCORE -> LEVEL_CHRONICLER
            safeScore >= KEEPER_MIN_SCORE -> LEVEL_KEEPER
            safeScore >= EXPERT_MIN_SCORE -> LEVEL_EXPERT
            safeScore >= PATHFINDER_MIN_SCORE -> LEVEL_PATHFINDER
            else -> LEVEL_NOVICE
        }
    }

    private const val MIN_SCORE = 0
    private const val PATHFINDER_MIN_SCORE = 200
    private const val EXPERT_MIN_SCORE = 500
    private const val KEEPER_MIN_SCORE = 1000
    private const val CHRONICLER_MIN_SCORE = 1500
    private const val LEVEL_NOVICE = 1
    private const val LEVEL_PATHFINDER = 2
    private const val LEVEL_EXPERT = 3
    private const val LEVEL_KEEPER = 4
    private const val LEVEL_CHRONICLER = 5
}
