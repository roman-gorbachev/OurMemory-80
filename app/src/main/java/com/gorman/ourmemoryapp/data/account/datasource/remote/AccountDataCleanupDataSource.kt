package com.gorman.ourmemoryapp.data.account.datasource.remote

interface AccountDataCleanupDataSource {
    suspend fun deleteUserData(uid: String, email: String)
}
