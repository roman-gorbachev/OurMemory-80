package com.gorman.ourmemoryapp.data.favorites.datasource.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class FavoritesLocalDataSourceImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : FavoritesLocalDataSource {

    override fun legacy() = dataStore.data.map { it[LEGACY_KEY].orEmpty() }

    private fun accountKey(uid: String) = stringSetPreferencesKey("favorites_user_" + uid)

    override fun cached(uid: String) = dataStore.data.map { it[accountKey(uid)].orEmpty() }

    override suspend fun cache(uid: String, ids: Set<String>) {
        dataStore.edit { it[accountKey(uid)] = ids }
    }

    override fun observe() = dataStore.data.map { it[FAVORITES_KEY].orEmpty() }

    override suspend fun set(veteranId: String, isFavorite: Boolean) {
        dataStore.edit { preferences ->
            val favorites = preferences[FAVORITES_KEY].orEmpty()
            preferences[FAVORITES_KEY] = if (isFavorite) favorites + veteranId else favorites - veteranId
        }
    }

    override suspend fun clearForAccount(uid: String) {
        dataStore.edit { preferences ->
            preferences.remove(accountKey(uid))
            preferences.remove(FAVORITES_KEY)
        }
    }

    override suspend fun remap(aliases: Map<String, String>) {
        dataStore.edit { preferences ->
            val ids = preferences[FAVORITES_KEY].orEmpty()
            preferences[FAVORITES_KEY] = ids.map { aliases[it] ?: it }.toSet()
        }
    }

    companion object {
        private val LEGACY_KEY = stringSetPreferencesKey("favorite_veterans")
        private val FAVORITES_KEY = stringSetPreferencesKey("favorites_guest")
    }
}
