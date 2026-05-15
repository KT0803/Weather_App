package com.weathersnap.di

import android.content.Context
import androidx.room.Room
import com.weathersnap.data.db.AppDatabase
import com.weathersnap.data.db.ReportDao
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
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "weathersnap_db"
        ).build()

    @Provides
    @Singleton
    fun provideReportDao(db: AppDatabase): ReportDao = db.reportDao()
}
