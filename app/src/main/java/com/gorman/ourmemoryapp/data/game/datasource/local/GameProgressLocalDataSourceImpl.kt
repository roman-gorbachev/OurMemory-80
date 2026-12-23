package com.gorman.ourmemoryapp.data.game.datasource.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.gorman.ourmemoryapp.data.game.model.GameProgressStorageDto
import com.gorman.ourmemoryapp.domain.game.logic.GameProgressMerger
import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GameProgressLocalDataSourceImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val gson: Gson
) : GameProgressLocalDataSource {

    override fun observe() = dataStore.data.map { decode(it[PROGRESS_KEY]) }

    override suspend fun read() = observe().first()

    override suspend fun mergeAndSave(incoming: GameProgress): GameProgress {
        var merged = incoming
        dataStore.edit { preferences ->
            val stored = decode(preferences[PROGRESS_KEY])
            merged = GameProgressMerger.merge(stored, incoming)
            preferences[PROGRESS_KEY] = gson.toJson(GameProgressStorageDto.fromDomainModel(merged))
        }
        return merged
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(PROGRESS_KEY) }
    }

    private fun decode(raw: String?): GameProgress {
        if (raw.isNullOrBlank()) return GameProgress()
        return runCatching { gson.fromJson(raw, GameProgressStorageDto::class.java)?.toDomainModel() }
            .getOrNull() ?: GameProgress()
    }

    companion object {
        private val PROGRESS_KEY = stringPreferencesKey("game_progress_v1")
    }
}
