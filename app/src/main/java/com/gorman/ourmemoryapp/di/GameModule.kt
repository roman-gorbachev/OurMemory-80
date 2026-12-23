package com.gorman.ourmemoryapp.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.google.firebase.database.DatabaseReference
import com.google.gson.Gson
import com.gorman.ourmemoryapp.data.account.datasource.remote.GoogleAccountRemoteDataSource
import com.gorman.ourmemoryapp.data.game.datasource.local.GameProgressLocalDataSource
import com.gorman.ourmemoryapp.data.game.datasource.local.GameProgressLocalDataSourceImpl
import com.gorman.ourmemoryapp.data.game.datasource.local.RouteQuestsLocalDataSource
import com.gorman.ourmemoryapp.data.game.datasource.local.RouteQuestsLocalDataSourceImpl
import com.gorman.ourmemoryapp.data.game.datasource.remote.GameLeaderboardRemoteDataSource
import com.gorman.ourmemoryapp.data.game.datasource.remote.GameLeaderboardRemoteDataSourceImpl
import com.gorman.ourmemoryapp.data.game.datasource.remote.GameProgressRemoteDataSource
import com.gorman.ourmemoryapp.data.game.datasource.remote.GameProgressRemoteDataSourceImpl
import com.gorman.ourmemoryapp.data.game.repository.GameLeaderboardRepositoryImpl
import com.gorman.ourmemoryapp.data.game.repository.GameProgressRepositoryImpl
import com.gorman.ourmemoryapp.data.game.repository.RouteQuestsRepositoryImpl
import com.gorman.ourmemoryapp.di.annotation.IoDispatcher
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import com.gorman.ourmemoryapp.domain.game.repository.GameLeaderboardRepository
import com.gorman.ourmemoryapp.domain.game.repository.GameProgressRepository
import com.gorman.ourmemoryapp.domain.game.repository.RouteQuestsRepository
import com.gorman.ourmemoryapp.domain.repository.FeedbackRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object GameModule {

    @Provides
    @Singleton
    fun provideGameProgressLocalDataSource(
        dataStore: DataStore<Preferences>
    ): GameProgressLocalDataSource = GameProgressLocalDataSourceImpl(dataStore, Gson())

    @Provides
    @Singleton
    fun provideGameProgressRemoteDataSource(
        @MemoryRoot root: DatabaseReference
    ): GameProgressRemoteDataSource = GameProgressRemoteDataSourceImpl(root)

    @Provides
    @Singleton
    fun provideGameProgressRepository(
        localDataSource: GameProgressLocalDataSource,
        remoteDataSource: GameProgressRemoteDataSource,
        accountDataSource: GoogleAccountRemoteDataSource
    ): GameProgressRepository = GameProgressRepositoryImpl(localDataSource, remoteDataSource, accountDataSource)

    @Provides
    @Singleton
    fun provideRouteQuestsLocalDataSource(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ): RouteQuestsLocalDataSource = RouteQuestsLocalDataSourceImpl(context, Gson(), ioDispatcher)

    @Provides
    @Singleton
    fun provideRouteQuestsRepository(
        localDataSource: RouteQuestsLocalDataSource
    ): RouteQuestsRepository = RouteQuestsRepositoryImpl(localDataSource)

    @Provides
    @Singleton
    fun provideGameLeaderboardRemoteDataSource(
        @MemoryRoot root: DatabaseReference
    ): GameLeaderboardRemoteDataSource = GameLeaderboardRemoteDataSourceImpl(root)

    @Provides
    @Singleton
    fun provideGameLeaderboardRepository(
        remoteDataSource: GameLeaderboardRemoteDataSource,
        feedbackRepository: FeedbackRepository
    ): GameLeaderboardRepository = GameLeaderboardRepositoryImpl(remoteDataSource, feedbackRepository)
}
