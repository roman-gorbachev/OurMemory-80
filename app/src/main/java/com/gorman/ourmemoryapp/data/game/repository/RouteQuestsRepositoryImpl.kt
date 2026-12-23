package com.gorman.ourmemoryapp.data.game.repository

import com.gorman.ourmemoryapp.data.game.datasource.local.RouteQuestsLocalDataSource
import com.gorman.ourmemoryapp.domain.game.model.QuestRoute
import com.gorman.ourmemoryapp.domain.game.repository.RouteQuestsRepository
import javax.inject.Inject

class RouteQuestsRepositoryImpl @Inject constructor(
    private val localDataSource: RouteQuestsLocalDataSource
) : RouteQuestsRepository {

    override suspend fun getRoutes(): List<QuestRoute> = localDataSource.loadRoutes()
}
