package com.gorman.ourmemoryapp.data.account.datasource.remote

import com.google.firebase.database.DatabaseReference
import com.gorman.ourmemoryapp.data.firebase.AccountKeys
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AccountDataCleanupDataSourceImpl @Inject constructor(
    @param:MemoryRoot private val root: DatabaseReference
) : AccountDataCleanupDataSource {

    override suspend fun deleteUserData(uid: String, email: String) {
        val updates = buildMap<String, Any?> {
            put("${DatabaseNodes.USERS}/$uid", null)
            put("${DatabaseNodes.GAME_LEADERBOARD}/$uid", null)
            if (email.isNotBlank()) {
                put("${DatabaseNodes.ACCOUNTS}/${AccountKeys.forEmail(email)}", null)
            }
        }
        root.updateChildren(updates).await()
    }
}
