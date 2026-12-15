package com.gorman.ourmemoryapp.data.settings.repository

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.gorman.ourmemoryapp.data.favorites.datasource.local.FavoritesLocalDataSourceImpl
import com.gorman.ourmemoryapp.data.requests.datasource.local.RequestsSeenLocalDataSource
import com.gorman.ourmemoryapp.data.tours.repository.TourProgressRepositoryImpl
import com.gorman.ourmemoryapp.domain.models.MyRequest
import com.gorman.ourmemoryapp.domain.models.RequestKind
import com.gorman.ourmemoryapp.domain.models.RequestStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalIsolationTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob())

    private val store by lazy {
        PreferenceDataStoreFactory.create(
            storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
                folder.root.resolve("settings.preferences_pb").toOkioPath()
            },
            scope = scope
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun guestAndBothAccountsAreIndependentOfLegacyFavorites() = runTest {
        val favorites = FavoritesLocalDataSourceImpl(store)
        store.edit { it[stringSetPreferencesKey("favorite_veterans")] = setOf("old") }
        assertTrue(favorites.observe().first().isEmpty())
        favorites.cache("A", setOf("1"))
        assertTrue(favorites.cached("B").first().isEmpty())
        favorites.cache("B", setOf("2"))
        favorites.set("3", true)
        assertEquals(setOf("1"), favorites.cached("A").first())
        assertEquals(setOf("2"), favorites.cached("B").first())
        assertEquals(setOf("3"), favorites.observe().first())
        assertEquals(setOf("old"), favorites.legacy().first())
    }

    @Test
    fun legacyProgressRequiresConfirmationAndResetPreservesBackup() = runTest {
        val progress = TourProgressRepositoryImpl(store)
        val old = stringSetPreferencesKey("tour_progress_t")
        store.edit { it[old] = setOf("0", "1") }
        assertTrue(progress.observeProgress().first().isEmpty())
        assertEquals(setOf(0, 1), progress.legacy("t").first())
        progress.confirm("t", setOf("a:1"))
        assertEquals(setOf("a:1"), progress.observeProgress().first()["t"])
        progress.reset("t")
        assertTrue(progress.legacy("t").first().isEmpty())
        assertEquals(setOf("0", "1"), store.data.first()[old])
    }

    @Test
    fun onlyDisplayedVersionAndOwnerAndKindAreSeen() = runTest {
        val source = RequestsSeenLocalDataSource(store)
        val record = MyRequest("id", RequestKind.FEEDBACK, "", "", RequestStatus.REVIEWED, "", 1, 2, "A")
        source.markSeen(listOf(record))
        val others = listOf(
            record.copy(owner = "B"),
            record.copy(kind = RequestKind.SUBMISSION),
            record.copy(reviewedAt = 3)
        )
        assertEquals(others.size, source.unseen(others + record).first())
    }
}
