package com.gorman.ourmemoryapp.data.accounts.datasource.remote

import com.google.firebase.database.DatabaseReference
import com.gorman.ourmemoryapp.data.firebase.AccountKeys
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@javax.inject.Singleton
class AccountIndexRemoteDataSourceImpl @Inject constructor(
    @param:MemoryRoot private val root: DatabaseReference,
    private val auth: com.google.firebase.auth.FirebaseAuth
) : AccountIndexRemoteDataSource {

    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob())
    private val mutex = Mutex()

    @Volatile private var registered: Pair<String, String>? = null

    init {
        auth.addAuthStateListener { if (it.currentUser?.uid != registered?.first) registered = null }
    }

    override fun resetRegistration() {
        registered = null
    }

    override suspend fun register(uid: String, email: String) {
        scope.launch {
            mutex.withLock {
                if (registered != (uid to email) && auth.currentUser?.uid == uid) {
                    runCatching { write(uid, email) }.onSuccess {
                        if (auth.currentUser?.uid == uid) registered = uid to email
                    }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                }
            }
        }
    }

    private suspend fun write(uid: String, email: String) {
        root.child(DatabaseNodes.ACCOUNTS)
            .child(AccountKeys.forEmail(email))
            .setValue(mapOf(UID to uid, EMAIL to email))
            .await()
    }

    companion object {
        private const val UID = "uid"
        private const val EMAIL = "email"
    }
}
