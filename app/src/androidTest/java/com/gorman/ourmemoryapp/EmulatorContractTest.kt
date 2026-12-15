package com.gorman.ourmemoryapp

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storageMetadata
import com.gorman.ourmemoryapp.data.favorites.datasource.remote.FavoritesRemoteDataSourceImpl
import com.gorman.ourmemoryapp.data.firebase.DatabaseNodes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class EmulatorContractTest {
    @Test
    fun reviewOperationSurvivesReopeningWithoutStoringTheDraft() {
        check(BuildConfig.USE_FIREBASE_EMULATORS)
        val context = FirebaseApp.getInstance().applicationContext
        val preferences = context.getSharedPreferences("test_operations", android.content.Context.MODE_PRIVATE)
        val id = UUID.randomUUID().toString()
        val decision = UUID.randomUUID().toString()
        val first = com.gorman.ourmemoryapp.data.moderation.PendingReviews(preferences)
        val operation = first.operation("A", id, decision)
        val reopened = com.gorman.ourmemoryapp.data.moderation.PendingReviews(preferences)
        assertEquals(operation, reopened.operation("A", id, decision))
        assertTrue(preferences.all.values.none { it.toString().contains(decision) })
        assertTrue(operation != reopened.operation("B", id, decision))
        reopened.finish(id, operation)
        assertTrue(operation != reopened.operation("A", id, decision))
    }

    @Test
    fun accountsCannotWriteEachOthersFavoritesAndGuestsCannotEditPhotoMetadata() {
        check(BuildConfig.USE_FIREBASE_EMULATORS)
        val primary = FirebaseApp.getInstance()
        check(primary.options.projectId == "demo-ourmemory")
        val app = FirebaseApp.initializeApp(primary.applicationContext, primary.options, UUID.randomUUID().toString())
        try {
            runBlocking { withTimeout(TIMEOUT_MS) { verifyContract(app) } }
        } finally {
            app.delete()
        }
    }

    private suspend fun verifyContract(app: FirebaseApp) {
        val auth = FirebaseAuth.getInstance(app).apply { useEmulator(HOST, AUTH) }
        val database = FirebaseDatabase.getInstance(app).apply { useEmulator(HOST, DATABASE) }
        val storage = FirebaseStorage.getInstance(app).apply { useEmulator(HOST, STORAGE) }
        val favorites = FavoritesRemoteDataSourceImpl(database.getReference(DatabaseNodes.ROOT))
        val first = checkNotNull(auth.createUserWithEmailAndPassword(email(), password()).await().user)
        favorites.set(first.uid, "123", true)
        assertEquals(setOf("123"), favorites.observe(first.uid).first())
        auth.signOut()
        val second = checkNotNull(auth.createUserWithEmailAndPassword(email(), password()).await().user)
        assertTrue(favorites.observe(second.uid).first().isEmpty())
        val denied = runCatching { favorites.set(first.uid, "456", true) }.exceptionOrNull()
        assertTrue(denied is com.google.firebase.database.DatabaseException)
        auth.signOut()
        auth.signInAnonymously().await()
        val reference = storage.getReference("OurMemory/Submissions/" + UUID.randomUUID() + "/0.jpg")
        val metadata = storageMetadata { contentType = "image/jpeg" }
        reference.putBytes(byteArrayOf(1), metadata).await()
        val change = runCatching { reference.updateMetadata(metadata).await() }.exceptionOrNull()
        assertDenied(change)
        val options = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        if (options.getString("verifyDuplicateUpload") == "true") {
            val overwrite = runCatching { reference.putBytes(byteArrayOf(2), metadata).await() }.exceptionOrNull()
            assertDenied(overwrite)
        }
    }

    private fun assertDenied(error: Throwable?) {
        val storageError = error as? com.google.firebase.storage.StorageException
        assertEquals(com.google.firebase.storage.StorageException.ERROR_NOT_AUTHORIZED, storageError?.errorCode)
    }

    private fun email() = UUID.randomUUID().toString() + "@example.invalid"
    private fun password() = UUID.randomUUID().toString()

    private companion object {
        const val HOST = "10.0.2.2"
        const val AUTH = 9099
        const val DATABASE = 9000
        const val STORAGE = 9199
        const val TIMEOUT_MS = 60000L
    }
}
