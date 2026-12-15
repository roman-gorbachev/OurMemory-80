package com.gorman.ourmemoryapp.data.tours.repository

import com.gorman.ourmemoryapp.data.content.FreshCache
import com.gorman.ourmemoryapp.data.settings.language.ContentLanguageProvider
import com.gorman.ourmemoryapp.data.tours.datasource.remote.ToursRemoteDataSource
import com.gorman.ourmemoryapp.domain.models.Tour
import com.gorman.ourmemoryapp.domain.models.localized
import com.gorman.ourmemoryapp.domain.repository.ToursRepository
import javax.inject.Inject

class ToursRepositoryImpl @Inject constructor(
    private val dataSource: ToursRemoteDataSource,
    private val contentLanguage: ContentLanguageProvider
) : ToursRepository {

    private val cache = FreshCache<List<Tour>>()

    override suspend fun getAllTours(): List<Tour> {
        val language = contentLanguage.current()
        return getOriginalTours().map { it.localized(language) }
    }

    override suspend fun getOriginalTours(): List<Tour> = cache.get { dataSource.getAllTours() }

    override suspend fun invalidate() = cache.clear()
}
