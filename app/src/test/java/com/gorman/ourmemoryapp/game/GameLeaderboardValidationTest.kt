package com.gorman.ourmemoryapp.game

import com.gorman.ourmemoryapp.domain.game.logic.LeaderboardNicknameValidator
import com.gorman.ourmemoryapp.domain.game.model.LeaderboardNicknameError
import com.gorman.ourmemoryapp.domain.models.PhotoCheckResult
import com.gorman.ourmemoryapp.domain.repository.ContentCheckRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameLeaderboardValidationTest {

    private val checker = object : ContentCheckRepository {
        override fun containsOffensiveText(text: String) = text.lowercase().contains("badword")
        override suspend fun checkPhoto(uri: String) = PhotoCheckResult.ALLOWED
    }

    @Test
    fun acceptsValidRussianBelarusianAndLatinNicknames() {
        assertNull(LeaderboardNicknameValidator.validate("Мінск_1945", checker))
        assertNull(LeaderboardNicknameValidator.validate("Іван-Следопыт", checker))
        assertNull(LeaderboardNicknameValidator.validate("Ўладзімір 45", checker))
        assertNull(LeaderboardNicknameValidator.validate("MemoryKeeper", checker))
    }

    @Test
    fun rejectsTooShortOrTooLongNicknames() {
        assertEquals(
            LeaderboardNicknameError.TOO_SHORT_OR_LONG,
            LeaderboardNicknameValidator.validate("A", checker)
        )
        assertEquals(
            LeaderboardNicknameError.TOO_SHORT_OR_LONG,
            LeaderboardNicknameValidator.validate("A".repeat(25), checker)
        )
    }

    @Test
    fun rejectsDisallowedCharactersAndProfanity() {
        assertEquals(
            LeaderboardNicknameError.INVALID_CHARACTERS,
            LeaderboardNicknameValidator.validate("Hero@123!", checker)
        )
        assertEquals(
            LeaderboardNicknameError.OFFENSIVE,
            LeaderboardNicknameValidator.validate("Player badword", checker)
        )
    }
}
