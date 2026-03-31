package com.tunawicara.app.di

import android.content.Context
import androidx.room.Room
import com.tunawicara.app.data.local.room.AppDatabase
import com.tunawicara.app.data.local.room.dao.PendingSessionDao
import com.tunawicara.app.data.local.room.dao.TestingResultDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideTestingResultDao(db: AppDatabase): TestingResultDao = db.testingResultDao()

    @Provides
    @Singleton
    fun providePendingSessionDao(db: AppDatabase): PendingSessionDao = db.pendingSessionDao()
}
