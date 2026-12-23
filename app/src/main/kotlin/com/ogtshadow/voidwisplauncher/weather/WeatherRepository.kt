package com.ogtshadow.voidwisplauncher.weather

data class WeatherInfo(
    val icon: String,
    val temperatureCelsius: Int
)

interface WeatherRepository {
    fun getCurrentWeather(): WeatherInfo
}

class MockWeatherRepository : WeatherRepository {
    override fun getCurrentWeather() = WeatherInfo(
        icon = "☀",
        temperatureCelsius = 21
    )
}
