package com.weathersnap.data.repository

import com.weathersnap.data.db.ReportDao
import com.weathersnap.data.db.ReportEntity
import com.weathersnap.data.model.WeatherReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepository @Inject constructor(
    private val reportDao: ReportDao
) {
    suspend fun insertReport(report: ReportEntity) = withContext(Dispatchers.IO) {
        reportDao.insert(report)
    }

    fun getAllReports(): Flow<List<WeatherReport>> =
        reportDao.getAllReports().map { entities ->
            entities.map { entity ->
                WeatherReport(
                    id = entity.id,
                    cityName = entity.cityName,
                    temperature = entity.temperature,
                    condition = entity.condition,
                    humidity = entity.humidity,
                    windSpeed = entity.windSpeed,
                    pressure = entity.pressure,
                    imagePath = entity.imagePath,
                    originalSizeBytes = entity.originalSizeBytes,
                    compressedSizeBytes = entity.compressedSizeBytes,
                    notes = entity.notes,
                    timestamp = entity.timestamp
                )
            }
        }
}
