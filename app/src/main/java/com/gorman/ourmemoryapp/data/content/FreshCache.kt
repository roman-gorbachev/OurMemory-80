package com.gorman.ourmemoryapp.data.content

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.TimeSource

internal class FreshCache<T : Any> {
    private val mutex = Mutex()
    private var loaded = TimeSource.Monotonic.markNow()
    private var value: T? = null

    suspend fun get(load: suspend () -> T): T = mutex.withLock {
        value?.takeIf { loaded.elapsedNow().inWholeSeconds < TTL_SECONDS } ?: load().also {
            loaded = TimeSource.Monotonic.markNow()
            value = it
        }
    }

    suspend fun clear() = mutex.withLock { value = null }

    private companion object {
        const val TTL_SECONDS = 60L
    }
}
