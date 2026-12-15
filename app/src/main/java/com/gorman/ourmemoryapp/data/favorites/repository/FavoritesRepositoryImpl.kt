package com.gorman.ourmemoryapp.data.favorites.repository

import com.gorman.ourmemoryapp.data.account.datasource.remote.GoogleAccountRemoteDataSource
import com.gorman.ourmemoryapp.data.favorites.datasource.local.FavoritesLocalDataSource
import com.gorman.ourmemoryapp.data.favorites.datasource.remote.FavoritesRemoteDataSource
import com.gorman.ourmemoryapp.data.firebase.VeteranEditorialDataSource
import com.gorman.ourmemoryapp.domain.repository.FavoritesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val localDataSource: FavoritesLocalDataSource,
    private val remoteDataSource: FavoritesRemoteDataSource,
    private val accountDataSource: GoogleAccountRemoteDataSource,
    private val editorial: VeteranEditorialDataSource
) : FavoritesRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeFavorites(): Flow<Set<String>> = observeAccountUid().flatMapLatest { uid ->
        if (uid == null) {
            observeLocal()
        } else {
            remoteDataSource.observe(uid)
                .map { editorial.resolvedIds(it) }
                .onEach { localDataSource.cache(uid, it) }
                .catch { emitAll(localDataSource.cached(uid)) }
        }
    }

    private val lock = Mutex()

    override fun importOptions() = combine(observeAccountUid(), localDataSource.legacy(), observeLocal()) {
        uid, legacy, guest ->
        uid to editorial.resolvedIds(if (uid == null) legacy else legacy + guest)
    }

    override suspend fun importSelected(uid: String?, ids: Set<String>) = lock.withLock {
        val available = importOptions().first()
        check(available.first == uid && available.second.containsAll(ids))
        check(observeAccountUid().first() == uid)
        if (uid == null) {
            ids.forEach { localDataSource.set(it, true) }
        } else {
            remoteDataSource.addAll(uid, ids)
        }
    }

    override suspend fun toggle(veteranId: String) = lock.withLock {
        val uid = observeAccountUid().first()
        val current = if (uid == null) observeLocal().first() else remoteDataSource.observe(uid).first()
        val resolved = editorial.resolvedIds(current)
        check(observeAccountUid().first() == uid)
        if (uid == null) {
            localDataSource.set(veteranId, veteranId !in current)
        } else {
            remoteDataSource.set(uid, veteranId, veteranId !in resolved)
        }
    }

    private fun observeLocal() = localDataSource.observe().map { ids ->
        if (ids.all { it.toLongOrNull() != null }) return@map ids
        val mapping = ids.filter { it.toLongOrNull() == null }.mapNotNull { id ->
            editorial.alias(id)?.let { id to it }
        }.toMap()
        if (mapping.isNotEmpty()) localDataSource.remap(mapping)
        ids.map { mapping[it] ?: it }.toSet()
    }

    private fun observeAccountUid() = accountDataSource.observeOwner()
        .distinctUntilChanged()
}
