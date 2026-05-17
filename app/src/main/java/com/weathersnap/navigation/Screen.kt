package com.weathersnap.navigation

import android.os.Build
import android.os.Bundle
import androidx.navigation.NavType
import com.google.gson.Gson
import com.weathersnap.data.model.WeatherData

sealed class Screen(val route: String) {
    object Weather : Screen("weather")
    object CreateReport : Screen("create_report/{weatherData}") {
        fun createRoute(weatherData: WeatherData): String {
            val json = Gson().toJson(weatherData)
            return "create_report/${java.net.URLEncoder.encode(json, "UTF-8")}"
        }
    }
    object Camera : Screen("camera")
    object SavedReports : Screen("saved_reports")
}

val WeatherDataNavType = object : NavType<WeatherData>(isNullableAllowed = false) {
    override fun get(bundle: Bundle, key: String): WeatherData? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bundle.getParcelable(key, WeatherData::class.java)
        } else {
            @Suppress("DEPRECATION")
            bundle.getParcelable(key)
        }
    }

    override fun parseValue(value: String): WeatherData {
        val decoded = java.net.URLDecoder.decode(value, "UTF-8")
        return Gson().fromJson(decoded, WeatherData::class.java)
    }

    override fun put(bundle: Bundle, key: String, value: WeatherData) {
        bundle.putParcelable(key, value)
    }
}
