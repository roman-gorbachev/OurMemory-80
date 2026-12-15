package com.gorman.ourmemoryapp.data.candles.repository

import com.gorman.ourmemoryapp.data.candles.datasource.local.CandlesLocalDataSource
import com.gorman.ourmemoryapp.data.candles.datasource.remote.CandlesRemoteDataSource
import com.gorman.ourmemoryapp.data.firebase.VeteranEditorialDataSource
import com.gorman.ourmemoryapp.domain.models.CandleState
import com.gorman.ourmemoryapp.domain.repository.CandlesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

class CandlesRepositoryImpl @Inject constructor(
    private val remoteDataSource: CandlesRemoteDataSource,
    private val localDataSource: CandlesLocalDataSource,
    private val clock: Clock,
    private val editorial: VeteranEditorialDataSource? = null
) : CandlesRepository {

    override fun observeCandleState(veteranId: String): Flow<CandleState> = flow {
        migrateLocalDate(veteranId)
        emitAll(
            combine(
            remoteDataSource.observeCandles(veteranId),
            localDataSource.observeLastLitDate(veteranId)
        ) { count, lastLitDate ->
            CandleState(count = count, isLitToday = lastLitDate == today())
        }
        )
    }

    override suspend fun lightCandle(veteranId: String) {
        migrateLocalDate(veteranId)
        if (localDataSource.observeLastLitDate(veteranId).first() == today()) return
        remoteDataSource.lightCandle(veteranId)
        localDataSource.saveLastLitDate(veteranId, today())
    }

    private suspend fun migrateLocalDate(id: String) {
        val aliases = runCatching { editorial?.aliases().orEmpty() }.getOrDefault(emptyMap())
        val oldIds = aliases.filterValues { it == id }.keys
        if (oldIds.isEmpty()) return
        val date = localDataSource.observeLastLitDate(id).first()
        val latest = oldIds.mapNotNull { localDataSource.observeLastLitDate(it).first() }.maxOrNull()
        if (latest != null && (date == null || latest > date)) localDataSource.saveLastLitDate(id, latest)
    }

    private fun today() = LocalDate.now(clock).toString()
}
