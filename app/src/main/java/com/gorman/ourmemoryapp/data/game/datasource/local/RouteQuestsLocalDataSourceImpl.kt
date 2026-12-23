package com.gorman.ourmemoryapp.data.game.datasource.local

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.gorman.ourmemoryapp.data.game.model.QuestRouteDto
import com.gorman.ourmemoryapp.di.annotation.IoDispatcher
import com.gorman.ourmemoryapp.domain.game.model.QuestRoute
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

class RouteQuestsLocalDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val gson: Gson,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : RouteQuestsLocalDataSource {

    override suspend fun loadRoutes(): List<QuestRoute> = withContext(ioDispatcher) {
        val raw = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
        parseRoutes(raw, gson)
    }

    companion object {
        private const val ASSET_PATH = "game-web/route_quests.json"

        fun parseRoutes(rawJson: String, gson: Gson): List<QuestRoute> {
            val type = object : TypeToken<List<QuestRouteDto>>() {}.type
            return gson.fromJson<List<QuestRouteDto>>(rawJson, type)
                .orEmpty()
                .mapNotNull { it.toDomainModel() }
        }
    }
}
