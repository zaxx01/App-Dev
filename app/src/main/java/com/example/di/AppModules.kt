package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.PennyTrackDatabase
import com.example.data.repository.FinanceRepositoryImpl
import com.example.domain.repository.FinanceRepository
import dagger.Binds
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
    fun provideDatabase(@ApplicationContext context: Context): PennyTrackDatabase {
        return Room.databaseBuilder(
            context,
            PennyTrackDatabase::class.java,
            PennyTrackDatabase.DATABASE_NAME
        )
            .addMigrations(PennyTrackDatabase.MIGRATION_1_2)
            .build()
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindFinanceRepository(
        impl: FinanceRepositoryImpl
    ): FinanceRepository
}
