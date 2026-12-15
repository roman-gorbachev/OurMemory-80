package com.gorman.ourmemoryapp.data.burials.repository

import com.gorman.ourmemoryapp.data.burials.datasource.remote.BurialsRemoteDataSource
import com.gorman.ourmemoryapp.data.content.FreshCache
import com.gorman.ourmemoryapp.data.settings.language.ContentLanguageProvider
import com.gorman.ourmemoryapp.domain.models.Burial
import com.gorman.ourmemoryapp.domain.models.localized
import com.gorman.ourmemoryapp.domain.repository.BurialsRepository
import javax.inject.Inject

class BurialsRepositoryImpl @Inject constructor(
    private val dataSource: BurialsRemoteDataSource,
    private val contentLanguage: ContentLanguageProvider
) : BurialsRepository {

    private val cache = FreshCache<List<Burial>>()

    override suspend fun getAllBurials(): List<Burial> {
        val language = contentLanguage.current()
        return getOriginalBurials().map { it.localized(language) }
    }

    override suspend fun getOriginalBurials(): List<Burial> = cache.get { dataSource.getAllBurials() }

    override suspend fun invalidate() = cache.clear()
}
