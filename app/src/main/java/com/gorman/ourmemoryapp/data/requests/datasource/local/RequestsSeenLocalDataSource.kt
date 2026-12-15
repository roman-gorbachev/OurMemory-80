package com.gorman.ourmemoryapp.data.requests.datasource.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.gorman.ourmemoryapp.domain.models.MyRequest
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RequestsSeenLocalDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private fun key(item: MyRequest) = longPreferencesKey(
        "seen:" + item.owner.length + ":" + item.owner + ":" + item.kind.name + ":" + item.id
    )

    fun unseen(requests: List<MyRequest>) = dataStore.data.map { preferences ->
        requests.count { it.reviewedAt > (preferences[key(it)] ?: 0L) }
    }

    suspend fun markSeen(requests: List<MyRequest>) {
        dataStore.edit { preferences ->
            requests.filter { it.reviewedAt > 0 && it.owner.isNotBlank() }.forEach { item ->
                val key = key(item)
                preferences[key] = maxOf(item.reviewedAt, preferences[key] ?: 0L)
            }
        }
    }
}
