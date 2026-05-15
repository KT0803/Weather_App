package com.weathersnap.di

import com.weathersnap.data.repository.ReportRepository
import com.weathersnap.data.repository.WeatherRepository
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

// WeatherRepository and ReportRepository are @Singleton and @Inject constructor,
// so Hilt creates them automatically. This module is kept as an extension point.
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule
