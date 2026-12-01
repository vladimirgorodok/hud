package com.example.hudapp

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WeatherResult(
    val temp: Double,
    val code: Int,
    val windspeed: Double,
    val winddir: Int,
    val isDay: Boolean,
    val time: String,
    val description: String
)

object WeatherCode {
    fun describe(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "Ясно" else "Ясно"
        1 -> if (isDay) "В основном ясно" else "В основном ясно"
        2 -> "Переменная облачность"
        3 -> "Пасмурно"
        45, 48 -> "Туман"
        51, 53, 55 -> "Морось"
        56, 57 -> "Ледяная морось"
        61, 63, 65 -> "Дождь"
        66, 67 -> "Ледяной дождь"
        71, 73, 75 -> "Снег"
        77 -> "Снежная крупа"
        80, 81, 82 -> "Ливень"
        85, 86 -> "Снег с дождём"
        95 -> "Гроза"
        96, 99 -> "Гроза с градом"
        else -> "Погода: $code"
    }
}

object WeatherFetcher {
    fun fetchSync(lat: Double, lon: Double): WeatherResult? {
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}&current_weather=true")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        try {
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            val cw = root.optJSONObject("current_weather") ?: return null
            val isDay = cw.optInt("is_day", 1) == 1
            val code = cw.optInt("weathercode", 0)
            return WeatherResult(
                temp = cw.optDouble("temperature", 0.0),
                code = code,
                windspeed = cw.optDouble("windspeed", 0.0),
                winddir = cw.optInt("winddirection", 0),
                isDay = isDay,
                time = cw.optString("time", ""),
                description = WeatherCode.describe(code, isDay)
            )
        } catch (e: Exception) {
            return null
        } finally {
            try { conn.disconnect() } catch (_: Exception) {}
        }
    }
}
