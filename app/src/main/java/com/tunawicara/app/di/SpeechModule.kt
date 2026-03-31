package com.tunawicara.app.di

import com.tunawicara.app.data.repository.SpeechRepositoryImpl
import com.tunawicara.app.domain.repository.SpeechRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SpeechModule {

    @Binds
    @Singleton
    abstract fun bindSpeechRepository(
        speechRepositoryImpl: SpeechRepositoryImpl
    ): SpeechRepository

    // Note: SpeechClassifier is @Singleton @Inject constructor, so Hilt provides it automatically.
    // No explicit @Provides needed here.
}
