package com.tunawicara.app.di

import android.content.Context
import com.tunawicara.app.data.local.PuzzleRewardDataStore
import com.tunawicara.app.data.repository.PuzzleRewardRepositoryImpl
import com.tunawicara.app.domain.repository.PuzzleRewardRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dependency injection module for puzzle reward feature
 */
@Module
@InstallIn(SingletonComponent::class)
object PuzzleRewardModule {
    
    @Provides
    @Singleton
    fun providePuzzleRewardDataStore(
        @ApplicationContext context: Context
    ): PuzzleRewardDataStore {
        return PuzzleRewardDataStore(context)
    }
    
    @Provides
    @Singleton
    fun providePuzzleRewardRepository(
        dataStore: PuzzleRewardDataStore
    ): PuzzleRewardRepository {
        return PuzzleRewardRepositoryImpl(dataStore)
    }
}
