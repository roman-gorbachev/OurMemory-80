package com.gorman.ourmemoryapp.domain.game.logic

import com.gorman.ourmemoryapp.domain.game.model.LeaderboardNicknameError
import com.gorman.ourmemoryapp.domain.repository.ContentCheckRepository

object LeaderboardNicknameValidator {

    private val allowedPattern = Regex("^[А-Яа-яЁёІіЎўA-Za-z0-9 _-]+$")

    fun validate(rawName: String, contentCheck: ContentCheckRepository): LeaderboardNicknameError? {
        val trimmed = rawName.trim()
        return when {
            trimmed.length !in MIN_LENGTH..MAX_LENGTH -> LeaderboardNicknameError.TOO_SHORT_OR_LONG
            !allowedPattern.matches(trimmed) -> LeaderboardNicknameError.INVALID_CHARACTERS
            contentCheck.containsOffensiveText(trimmed) -> LeaderboardNicknameError.OFFENSIVE
            else -> null
        }
    }

    private const val MIN_LENGTH = 2
    private const val MAX_LENGTH = 24
}
