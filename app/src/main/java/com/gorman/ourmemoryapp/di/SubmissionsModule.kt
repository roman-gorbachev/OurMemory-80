package com.gorman.ourmemoryapp.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.gorman.ourmemoryapp.data.submissions.repository.SubmissionsRepositoryImpl
import com.gorman.ourmemoryapp.domain.repository.SubmissionsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SubmissionsModule {

    @Binds
    abstract fun bindSubmissionsRepository(implementation: SubmissionsRepositoryImpl): SubmissionsRepository

    companion object {

        @Provides
        @Singleton
        fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
            if (com.gorman.ourmemoryapp.BuildConfig.USE_FIREBASE_EMULATORS) {
                useEmulator(EmulatorEndpoint.HOST, EmulatorEndpoint.AUTH)
            }
        }

        @Provides
        @Singleton
        fun provideFirebaseStorage(): FirebaseStorage = FirebaseStorage.getInstance().apply {
            if (com.gorman.ourmemoryapp.BuildConfig.USE_FIREBASE_EMULATORS) {
                useEmulator(EmulatorEndpoint.HOST, EmulatorEndpoint.STORAGE)
            }
        }
    }
}
