package com.gorman.ourmemoryapp.data.account.repository

import com.gorman.ourmemoryapp.data.account.datasource.remote.AccountDataCleanupDataSource
import com.gorman.ourmemoryapp.data.account.datasource.remote.GoogleAccountRemoteDataSource
import com.gorman.ourmemoryapp.data.accounts.datasource.remote.AccountIndexRemoteDataSource
import com.gorman.ourmemoryapp.data.favorites.datasource.local.FavoritesLocalDataSource
import com.gorman.ourmemoryapp.data.game.datasource.local.GameProgressLocalDataSource
import com.gorman.ourmemoryapp.domain.models.AccountDeletionResult
import com.gorman.ourmemoryapp.domain.models.GoogleSignInResult
import com.gorman.ourmemoryapp.domain.repository.VisitorAccountRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class VisitorAccountRepositoryImpl @Inject constructor(
    private val accountDataSource: GoogleAccountRemoteDataSource,
    private val accountIndex: AccountIndexRemoteDataSource,
    private val cleanupDataSource: AccountDataCleanupDataSource,
    private val favoritesLocalDataSource: FavoritesLocalDataSource,
    private val gameProgressLocalDataSource: GameProgressLocalDataSource
) : VisitorAccountRepository {

    override fun observeAccount() = accountDataSource.observeAccount()

    override suspend fun signInWithGoogle(idToken: String): GoogleSignInResult {
        val account = accountDataSource.signInWithGoogle(idToken) ?: return GoogleSignInResult.FAILED
        if (account.email.isNotBlank()) runCatching { accountIndex.register(account.uid, account.email) }
        return GoogleSignInResult.SUCCESS
    }

    override suspend fun deleteAccount(idToken: String): AccountDeletionResult {
        val verifiedAccount = accountDataSource.reauthenticateWithGoogle(idToken)
            ?: return AccountDeletionResult.FAILED
        return runCatching {
            accountIndex.resetRegistration()
            cleanupDataSource.deleteUserData(verifiedAccount.uid, verifiedAccount.email)
            accountDataSource.deleteCurrentUser()
            favoritesLocalDataSource.clearForAccount(verifiedAccount.uid)
            gameProgressLocalDataSource.clear()
            AccountDeletionResult.SUCCESS
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            AccountDeletionResult.FAILED
        }
    }

    override fun signOut() = accountDataSource.signOut()
}
