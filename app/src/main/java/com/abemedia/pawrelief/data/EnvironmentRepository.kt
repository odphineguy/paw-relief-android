package com.abemedia.pawrelief.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

class EnvironmentRepository {
    
    private val json = Json { ignoreUnknownKeys = true }
    private val contentType = "application/json".toMediaType()

    // Base URL isn't strictly used since we use @Url for dynamic endpoints,
    // but Retrofit requires one to be set.
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://localhost/") 
        .client(OkHttpClient.Builder().build())
        .addConverterFactory(json.asConverterFactory(contentType))
        .build()

    private val service = retrofit.create(EnvironmentApiService::class.java)

    suspend fun getEnvironmentalData(lat: Double, lng: Double, googleApiKey: String): EnvironmentalState {
        return try {
            // Fetch Weather
            val weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng&current=temperature_2m,relative_humidity_2m,wind_speed_10m&temperature_unit=fahrenheit&wind_speed_unit=mph"
            val weatherResponse = service.getWeather(weatherUrl)

            // Fetch AQI
            val aqiUrl = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lng&current=us_aqi"
            val aqiResponse = service.getAqi(aqiUrl)

            // Fetch Pollen
            val pollenUrl = "https://pollen.googleapis.com/v1/forecast:lookup?location.latitude=$lat&location.longitude=$lng&days=1&key=$googleApiKey"
            val pollenResponse = try {
                service.getPollen(pollenUrl)
            } catch (e: Exception) {
                null // Fail gracefully if API key isn't set
            }

            // Map Pollen data
            val dailyInfo = pollenResponse?.dailyInfo?.firstOrNull()
            var highestRisk = "Low"
            val highTypes = mutableListOf<String>()
            
            dailyInfo?.pollenTypeInfo?.forEach { pollen ->
                val category = pollen.indexInfo?.category ?: "Low"
                if (category.contains("High", ignoreCase = true) || category.contains("Very High", ignoreCase = true)) {
                    highestRisk = category
                    pollen.code?.let { code -> highTypes.add(code) }
                } else if (category.contains("Moderate", ignoreCase = true) && highestRisk == "Low") {
                    highestRisk = category
                }
            }

            EnvironmentalState(
                isLoading = false,
                error = null,
                temperature = weatherResponse.current?.temperature_2m?.toInt(),
                humidity = weatherResponse.current?.relative_humidity_2m?.toInt(),
                windSpeed = weatherResponse.current?.wind_speed_10m?.toInt(),
                aqi = aqiResponse.current?.us_aqi,
                pollenRisk = highestRisk,
                highPollenTypes = highTypes
            )
        } catch (e: Exception) {
            EnvironmentalState(isLoading = false, error = e.message ?: "Failed to fetch data")
        }
    }
}
