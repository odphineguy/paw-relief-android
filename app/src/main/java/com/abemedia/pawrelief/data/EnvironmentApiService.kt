package com.abemedia.pawrelief.data

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

// --- Open-Meteo Models ---

@Serializable
data class OpenMeteoWeatherResponse(val current: CurrentWeather? = null)

@Serializable
data class CurrentWeather(
    val temperature_2m: Double? = null,
    val relative_humidity_2m: Double? = null,
    val wind_speed_10m: Double? = null
)

@Serializable
data class OpenMeteoAqiResponse(val current: CurrentAqi? = null)

@Serializable
data class CurrentAqi(val us_aqi: Int? = null)

// --- Google Pollen Models ---

@Serializable
data class GooglePollenResponse(val dailyInfo: List<DailyInfo>? = null)

@Serializable
data class DailyInfo(val pollenTypeInfo: List<PollenTypeInfo>? = null)

@Serializable
data class PollenTypeInfo(
    val code: String? = null,
    val indexInfo: IndexInfo? = null
)

@Serializable
data class IndexInfo(
    val category: String? = null,
    val value: Int? = null
)

// --- API Service ---

interface EnvironmentApiService {

    @GET
    suspend fun getWeather(@Url url: String): OpenMeteoWeatherResponse

    @GET
    suspend fun getAqi(@Url url: String): OpenMeteoAqiResponse

    @GET
    suspend fun getPollen(@Url url: String): GooglePollenResponse
}

// State Data Class for the UI
data class EnvironmentalState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val temperature: Int? = null,
    val humidity: Int? = null,
    val windSpeed: Int? = null,
    val aqi: Int? = null,
    val pollenRisk: String = "Unknown",
    val highPollenTypes: List<String> = emptyList()
)
