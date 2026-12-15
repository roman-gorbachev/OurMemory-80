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
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@javax.inject.Singleton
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

    private val lock = kotlinx.coroutines.sync.Mutex()

    override suspend fun lightCandle(veteranId: String) = lock.withLock {
        val date = today()
        migrateLocalDate(veteranId)
        if (localDataSource.observeLastLitDate(veteranId).first() == date) return@withLock
        remoteDataSource.lightCandle(veteranId)
        localDataSource.saveLastLitDate(veteranId, date)
    }

    private suspend fun migrateLocalDate(id: String) {
        val aliases = runCatching { editorial?.aliases().orEmpty() }.getOrElse {
            if (it is kotlinx.coroutines.CancellationException) throw it
            emptyMap()
        }
        val oldIds = aliases.filterValues { it == id }.keys
        if (oldIds.isEmpty()) return
        val date = localDataSource.observeLastLitDate(id).first()
        val latest = oldIds.mapNotNull { localDataSource.observeLastLitDate(it).first() }.maxOrNull()
        if (latest != null && (date == null || latest > date)) localDataSource.saveLastLitDate(id, latest)
    }

    private fun today() = LocalDate.now(clock).toString()
}
