package com.gorman.ourmemoryapp.data.account.datasource.remote

import com.gorman.ourmemoryapp.domain.models.VisitorAccount
import kotlinx.coroutines.flow.Flow

interface GoogleAccountRemoteDataSource {
    fun observeOwner(): Flow<String?>
    fun observeAccount(): Flow<VisitorAccount?>
    suspend fun signInWithGoogle(idToken: String): VisitorAccount?
    suspend fun reauthenticateWithGoogle(idToken: String): VisitorAccount?
    suspend fun deleteCurrentUser()
    fun signOut()
}
