package com.gorman.ourmemoryapp.ui.details.viewmodels

import com.gorman.ourmemoryapp.data.firebase.VeteranEditorialDataSource
import com.gorman.ourmemoryapp.data.settings.language.ContentLanguageProvider
import javax.inject.Inject

class DetailsSources @Inject constructor(
    val editorial: VeteranEditorialDataSource,
    val contentLanguage: ContentLanguageProvider
)
