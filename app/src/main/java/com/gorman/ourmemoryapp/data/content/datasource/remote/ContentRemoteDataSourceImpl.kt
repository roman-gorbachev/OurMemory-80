package com.gorman.ourmemoryapp.data.content.datasource.remote

import com.google.firebase.database.DatabaseReference
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import com.gorman.ourmemoryapp.data.firebase.VeteranEditorialDataSource
import com.gorman.ourmemoryapp.data.firebase.VeteranKeys
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import com.gorman.ourmemoryapp.domain.models.Burial
import com.gorman.ourmemoryapp.domain.models.Tour
import com.gorman.ourmemoryapp.domain.models.Veteran
import com.gorman.ourmemoryapp.domain.models.VeteranEditorial
import javax.inject.Inject

class ContentRemoteDataSourceImpl @Inject constructor(
    @param:MemoryRoot private val root: DatabaseReference,
    private val auth: com.google.firebase.auth.FirebaseAuth
) : ContentRemoteDataSource {

    private val editorial = VeteranEditorialDataSource(root)
    private val burials = root.child(DatabaseNodes.BURIALS)
    private val tours = root.child(DatabaseNodes.TOURS)

    override fun editSession() = com.gorman.ourmemoryapp.data.content.EditSession(root, auth)

    override suspend fun saveVeteran(veteran: Veteran) {
        require(veteran.id.isNotBlank())
        editSession().save(DatabaseNodes.VETERANS + "/" + VeteranKeys.forId(veteran.id), veteran)
    }

    override suspend fun saveVeteran(veteran: Veteran, editorial: VeteranEditorial) {
        require(veteran.id.isNotBlank())
        editSession().save(DatabaseNodes.VETERANS + "/" + VeteranKeys.forId(veteran.id), veteran, editorial)
    }

    override suspend fun deleteVeteran(veteranId: String) {
        error("An edit session is required")
    }

    override suspend fun resolveVeteranId(id: String) =
        editorial.alias(id) ?: id

    override suspend fun loadVeteranEditorial(id: String) = editorial.load(id)

    override suspend fun newVeteranId() = editorial.allocateId()

    override fun newBurialId() = requireNotNull(burials.push().key)

    override suspend fun saveBurial(burial: Burial) {
        require(burial.id.isNotBlank())
        editSession().save(DatabaseNodes.BURIALS + "/" + burial.id, burial)
    }

    override fun newTourId() = requireNotNull(tours.push().key)

    override suspend fun saveTour(tour: Tour) {
        require(tour.id.isNotBlank())
        editSession().save(DatabaseNodes.TOURS + "/" + tour.id, tour)
    }

    override suspend fun deleteTour(tourId: String) {
        error("An edit session is required")
    }
}
