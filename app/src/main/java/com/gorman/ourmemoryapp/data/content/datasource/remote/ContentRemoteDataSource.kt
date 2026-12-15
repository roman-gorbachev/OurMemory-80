package com.gorman.ourmemoryapp.data.content.datasource.remote

import com.gorman.ourmemoryapp.domain.models.Burial
import com.gorman.ourmemoryapp.domain.models.Tour
import com.gorman.ourmemoryapp.domain.models.Veteran
import com.gorman.ourmemoryapp.domain.models.VeteranEditorial

interface ContentRemoteDataSource {
    fun editSession(): com.gorman.ourmemoryapp.data.content.EditSession? = null
    suspend fun saveVeteran(veteran: Veteran)
    suspend fun saveVeteran(veteran: Veteran, editorial: VeteranEditorial) = saveVeteran(veteran)
    suspend fun deleteVeteran(veteranId: String)
    suspend fun resolveVeteranId(id: String): String = id
    suspend fun loadVeteranEditorial(id: String): VeteranEditorial = VeteranEditorial()
    suspend fun newVeteranId(): String
    fun newBurialId(): String
    suspend fun saveBurial(burial: Burial)
    fun newTourId(): String
    suspend fun saveTour(tour: Tour)
    suspend fun deleteTour(tourId: String)
}
