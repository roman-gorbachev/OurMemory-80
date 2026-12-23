package com.gorman.ourmemoryapp.game

import com.gorman.ourmemoryapp.data.account.datasource.remote.AccountDataCleanupDataSource
import com.gorman.ourmemoryapp.data.account.datasource.remote.GoogleAccountRemoteDataSource
import com.gorman.ourmemoryapp.data.account.repository.VisitorAccountRepositoryImpl
import com.gorman.ourmemoryapp.data.accounts.datasource.remote.AccountIndexRemoteDataSource
import com.gorman.ourmemoryapp.data.favorites.datasource.local.FavoritesLocalDataSource
import com.gorman.ourmemoryapp.data.game.datasource.local.GameProgressLocalDataSource
import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import com.gorman.ourmemoryapp.domain.models.AccountDeletionResult
import com.gorman.ourmemoryapp.domain.models.VisitorAccount
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisitorAccountDeletionTest {

    @Test
    fun failedReauthenticationLeavesCloudAndLocalDataUntouched() = runTest {
        val events = mutableListOf<String>()
        val repository = createRepository(events = events, reauthAccount = null)

        val result = repository.deleteAccount("expired-token")

        assertEquals(AccountDeletionResult.FAILED, result)
        assertEquals(listOf("reauth"), events)
    }

    @Test
    fun deletesInSafeOrderAfterReauthentication() = runTest {
        val events = mutableListOf<String>()
        val account = VisitorAccount(uid = "uid_42", name = "Test", email = "user@example.com", photoUrl = "")
        val repository = createRepository(events = events, reauthAccount = account)

        val result = repository.deleteAccount("fresh-token")

        assertEquals(AccountDeletionResult.SUCCESS, result)
        assertEquals(
            listOf(
                "reauth",
                "resetIndex",
                "deleteRtdb:uid_42:user@example.com",
                "deleteAuth",
                "clearFavorites:uid_42",
                "clearGameProgress"
            ),
            events
        )
        assertTrue(events.indexOf("reauth") < events.indexOf("deleteRtdb:uid_42:user@example.com"))
    }

    private fun createRepository(
        events: MutableList<String>,
        reauthAccount: VisitorAccount?
    ): VisitorAccountRepositoryImpl {
        val accountDataSource = object : GoogleAccountRemoteDataSource {
            override fun observeOwner() = emptyFlow<String?>()
            override fun observeAccount() = emptyFlow<VisitorAccount?>()
            override suspend fun signInWithGoogle(idToken: String) = null
            override suspend fun reauthenticateWithGoogle(idToken: String): VisitorAccount? {
                events += "reauth"
                return reauthAccount
            }
            override suspend fun deleteCurrentUser() {
                events += "deleteAuth"
            }
            override fun signOut() = Unit
        }
        val accountIndex = object : AccountIndexRemoteDataSource {
            override suspend fun register(uid: String, email: String) = Unit
            override fun resetRegistration() {
                events += "resetIndex"
            }
        }
        val cleanup = object : AccountDataCleanupDataSource {
            override suspend fun deleteUserData(uid: String, email: String) {
                events += "deleteRtdb:$uid:$email"
            }
        }
        val favoritesLocal = object : FavoritesLocalDataSource {
            override fun legacy() = emptyFlow<Set<String>>()
            override fun cached(uid: String) = emptyFlow<Set<String>>()
            override suspend fun cache(uid: String, ids: Set<String>) = Unit
            override fun observe() = emptyFlow<Set<String>>()
            override suspend fun set(veteranId: String, isFavorite: Boolean) = Unit
            override suspend fun clearForAccount(uid: String) {
                events += "clearFavorites:$uid"
            }
        }
        val gameLocal = object : GameProgressLocalDataSource {
            override fun observe() = emptyFlow<GameProgress>()
            override suspend fun read() = GameProgress()
            override suspend fun mergeAndSave(incoming: GameProgress) = incoming
            override suspend fun clear() {
                events += "clearGameProgress"
            }
        }
        return VisitorAccountRepositoryImpl(
            accountDataSource = accountDataSource,
            accountIndex = accountIndex,
            cleanupDataSource = cleanup,
            favoritesLocalDataSource = favoritesLocal,
            gameProgressLocalDataSource = gameLocal
        )
    }
}
