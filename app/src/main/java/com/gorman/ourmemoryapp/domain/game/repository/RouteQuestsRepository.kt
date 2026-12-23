package com.gorman.ourmemoryapp.domain.game.repository

import com.gorman.ourmemoryapp.domain.game.model.QuestRoute

interface RouteQuestsRepository {
    suspend fun getRoutes(): List<QuestRoute>
}
