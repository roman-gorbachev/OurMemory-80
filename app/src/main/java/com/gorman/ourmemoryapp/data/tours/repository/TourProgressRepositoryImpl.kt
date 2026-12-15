package com.gorman.ourmemoryapp.data.tours.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.gorman.ourmemoryapp.domain.repository.TourProgressRepository
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TourProgressRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : TourProgressRepository {

    override fun observeProgress() = dataStore.data.map { preferences ->
        preferences.asMap()
            .filterKeys { it.name.startsWith(KEY_PREFIX) }
            .map { (key, value) ->
                key.name.removePrefix(KEY_PREFIX) to (value as? Set<*>).orEmpty()
                    .mapNotNull { it as? String }
                    .toSet()
            }
            .toMap()
    }

    override suspend fun toggleStop(tourId: String, stop: String) {
        val key = progressKey(tourId)
        dataStore.edit { preferences ->
            val visited = preferences[key].orEmpty()
            preferences[key] = if (stop in visited) visited - stop else visited + stop
        }
    }

    private fun archived(id: String) = stringSetPreferencesKey("tour_progress_" + id)
    private fun confirmed(id: String) = androidx.datastore.preferences.core.booleanPreferencesKey("confirmed_" + id)

    override fun legacy(tourId: String) = dataStore.data.map { preferences ->
        if (preferences[confirmed(tourId)] == true) {
            emptySet()
        } else {
            preferences[archived(tourId)].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
        }
    }

    override suspend fun confirm(tourId: String, stops: Set<String>) {
        dataStore.edit {
            val key = progressKey(tourId)
            it[key] = it[key].orEmpty() + stops
            it[confirmed(tourId)] = true
        }
    }

    override suspend fun reset(tourId: String) {
        dataStore.edit {
            it.remove(progressKey(tourId))
            it[confirmed(tourId)] = true
        }
    }

    private fun progressKey(tourId: String) = stringSetPreferencesKey("$KEY_PREFIX$tourId")

    companion object {
        private const val KEY_PREFIX = "visited_v2_"
    }
}
