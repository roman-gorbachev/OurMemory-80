package com.gorman.ourmemoryapp.data.datasource

import com.google.firebase.database.DatabaseException
import com.google.firebase.database.DatabaseReference
import com.gorman.ourmemoryapp.domain.models.Veteran
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseDBImpl @Inject constructor(
    private val veteransReference: DatabaseReference
) : FirebaseDB {
    override suspend fun getAllVeterans(): List<Veteran> {
        val snapshot = veteransReference.get().await()
        val records = snapshot.children.mapNotNull { child ->
            try {
                child.getValue(Veteran::class.java)
            } catch (_: DatabaseException) {
                null
            }
        }
        check(!snapshot.exists() || records.isNotEmpty())
        return records
    }
}
