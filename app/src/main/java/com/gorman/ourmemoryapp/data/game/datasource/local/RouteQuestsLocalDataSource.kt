package com.gorman.ourmemoryapp.data.game.datasource.local

import com.gorman.ourmemoryapp.domain.game.model.QuestRoute

interface RouteQuestsLocalDataSource {
    suspend fun loadRoutes(): List<QuestRoute>
}
