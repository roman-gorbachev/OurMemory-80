package com.gorman.ourmemoryapp.di

import com.google.firebase.Firebase
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.gson.Gson
import com.gorman.ourmemoryapp.data.inscription.datasource.remote.InscriptionRemoteDataSource
import com.gorman.ourmemoryapp.data.inscription.datasource.remote.InscriptionRemoteDataSourceImpl
import com.gorman.ourmemoryapp.data.inscription.repository.InscriptionRepositoryImpl
import com.gorman.ourmemoryapp.data.submissionanalysis.datasource.remote.ReviewPhotoLoader
import com.gorman.ourmemoryapp.data.submissionanalysis.datasource.remote.SubmissionAnalysisRemoteDataSource
import com.gorman.ourmemoryapp.data.submissionanalysis.datasource.remote.SubmissionAnalysisRemoteDataSourceImpl
import com.gorman.ourmemoryapp.data.submissionanalysis.repository.SubmissionAnalysisRepositoryImpl
import com.gorman.ourmemoryapp.di.annotation.IoDispatcher
import com.gorman.ourmemoryapp.domain.repository.InscriptionRepository
import com.gorman.ourmemoryapp.domain.repository.SubmissionAnalysisRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AiModule {
    private const val MODEL_NAME = "gemini-3.8-flash"

    @Provides
    @Singleton
    fun provideFirebaseAi(): FirebaseAI {
        check(!com.gorman.ourmemoryapp.BuildConfig.USE_FIREBASE_EMULATORS)
        return Firebase.ai(
            backend = GenerativeBackend.agentPlatform(),
            useLimitedUseAppCheckTokens = true
        )
    }

    @Provides
    @Singleton
    fun provideInscriptionRemoteDataSource(firebaseAi: FirebaseAI): InscriptionRemoteDataSource =
        InscriptionRemoteDataSourceImpl(firebaseAi, MODEL_NAME)

    @Provides
    @Singleton
    fun provideInscriptionRepository(
        remoteDataSource: dagger.Lazy<InscriptionRemoteDataSource>,
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ): InscriptionRepository = if (com.gorman.ourmemoryapp.BuildConfig.USE_FIREBASE_EMULATORS) {
        object : InscriptionRepository {
            override suspend fun recognizeInscription(jpeg: ByteArray) = ""
        }
    } else {
        InscriptionRepositoryImpl(remoteDataSource.get(), ioDispatcher)
    }

    @Provides
    @Singleton
    fun provideSubmissionAnalysisRemoteDataSource(firebaseAi: FirebaseAI): SubmissionAnalysisRemoteDataSource =
        SubmissionAnalysisRemoteDataSourceImpl(firebaseAi, MODEL_NAME)

    @Provides
    @Singleton
    fun provideSubmissionAnalysisRepository(
        remoteDataSource: dagger.Lazy<SubmissionAnalysisRemoteDataSource>,
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ): SubmissionAnalysisRepository = if (com.gorman.ourmemoryapp.BuildConfig.USE_FIREBASE_EMULATORS) {
        object : SubmissionAnalysisRepository {
            override suspend fun analyze(input: com.gorman.ourmemoryapp.domain.models.SubmissionAnalysisInput) =
                com.gorman.ourmemoryapp.domain.models.SubmissionAnalysis()
        }
    } else {
        SubmissionAnalysisRepositoryImpl(
            remoteDataSource = remoteDataSource.get(),
            photoLoader = ReviewPhotoLoader(),
            gson = Gson(),
            ioDispatcher = ioDispatcher
        )
    }
}
