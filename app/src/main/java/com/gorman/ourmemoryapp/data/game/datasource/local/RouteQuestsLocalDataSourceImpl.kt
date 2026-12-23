package com.gorman.ourmemoryapp.data.game.datasource.local

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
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
        val type = object : TypeToken<List<QuestRoute>>() {}.type
        gson.fromJson<List<QuestRoute>>(raw, type).orEmpty()
    }

    companion object {
        private const val ASSET_PATH = "game-web/route_quests.json"
    }
}
