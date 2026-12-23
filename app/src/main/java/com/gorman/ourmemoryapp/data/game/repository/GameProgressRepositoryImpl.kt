package com.gorman.ourmemoryapp.data.game.repository

import com.gorman.ourmemoryapp.data.account.datasource.remote.GoogleAccountRemoteDataSource
import com.gorman.ourmemoryapp.data.game.datasource.local.GameProgressLocalDataSource
import com.gorman.ourmemoryapp.data.game.datasource.remote.GameProgressRemoteDataSource
import com.gorman.ourmemoryapp.domain.game.logic.GameProgressMerger
import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import com.gorman.ourmemoryapp.domain.game.repository.GameProgressRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

class GameProgressRepositoryImpl @Inject constructor(
    private val localDataSource: GameProgressLocalDataSource,
    private val remoteDataSource: GameProgressRemoteDataSource,
    private val accountDataSource: GoogleAccountRemoteDataSource
) : GameProgressRepository {

    private val syncMutex = Mutex()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeProgress(): Flow<GameProgress> =
        accountDataSource.observeOwner().distinctUntilChanged().flatMapLatest { uid ->
            if (uid == null) {
                localDataSource.observe()
            } else {
                remoteDataSource.observe(uid)
                    .map { remote -> reconcile(uid, remote) }
                    .catch { emitAll(localDataSource.observe()) }
            }
        }

    override suspend fun getProgress(): GameProgress {
        val uid = accountDataSource.observeOwner().first() ?: return localDataSource.read()
        val remote = runCatching { remoteDataSource.read(uid) }.getOrElse { error ->
            if (error is CancellationException) throw error
            return localDataSource.read()
        }
        return reconcile(uid, remote)
    }

    override suspend fun mergeAndSave(incoming: GameProgress): GameProgress = syncMutex.withLock {
        val merged = localDataSource.mergeAndSave(incoming)
        val uid = accountDataSource.observeOwner().first()
        if (uid != null) {
            pushRemoteSafely(uid, merged)
        }
        merged
    }

    override suspend fun clearLocal() = localDataSource.clear()

    private suspend fun reconcile(uid: String, remote: GameProgress?): GameProgress = syncMutex.withLock {
        val local = localDataSource.read()
        val merged = if (remote == null) local else GameProgressMerger.merge(local, remote)
        if (merged != local) {
            localDataSource.mergeAndSave(merged)
        }
        if (merged != remote && merged.totalScore > 0) {
            pushRemoteSafely(uid, merged)
        }
        merged
    }

    private suspend fun pushRemoteSafely(uid: String, progress: GameProgress) {
        runCatching { remoteDataSource.write(uid, progress) }.onFailure { error ->
            if (error is CancellationException) throw error
        }
    }
}
