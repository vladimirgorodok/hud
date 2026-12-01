package com.example.hudapp

import android.content.Context
import android.graphics.Color

object SettingsStore {
    private const val NAME = "hud_prefs"
    private const val KEY_MIRROR = "mirror"
    private const val KEY_COLOR = "color"
    private const val KEY_SIZE = "size_index"
    private const val KEY_INTERVAL = "weather_interval_min"
    private const val KEY_CITY_NAME = "fallback_city_name"
    private const val KEY_CITY_LAT = "fallback_city_lat"
    private const val KEY_CITY_LON = "fallback_city_lon"
    private const val KEY_LAST_LAT = "last_lat"
    private const val KEY_LAST_LON = "last_lon"

    private fun prefs(context: Context) = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun mirror(context: Context): Boolean = prefs(context).getBoolean(KEY_MIRROR, true)
    fun setMirror(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_MIRROR, v).apply()

    fun color(context: Context): Int = when (prefs(context).getString(KEY_COLOR, "white")) {
        "amber" -> Color.parseColor("#FFB300")
        "green" -> Color.parseColor("#00FF99")
        else -> Color.WHITE
    }
    fun setColor(context: Context, name: String) = prefs(context).edit().putString(KEY_COLOR, name).apply()

    fun sizeIndex(context: Context): Int = prefs(context).getInt(KEY_SIZE, 2)
    fun setSizeIndex(context: Context, i: Int) = prefs(context).edit().putInt(KEY_SIZE, i).apply()

    fun weatherIntervalMin(context: Context): Int =
        prefs(context).getInt(KEY_INTERVAL, 15).coerceIn(1, 60)
    fun setWeatherIntervalMin(context: Context, m: Int) = prefs(context).edit().putInt(KEY_INTERVAL, m).apply()

    fun fallbackCity(context: Context): Triple<String, Double, Double> {
        val p = prefs(context)
        return Triple(
            p.getString(KEY_CITY_NAME, "Москва") ?: "Москва",
            p.getFloat(KEY_CITY_LAT, 55.752f).toDouble(),
            p.getFloat(KEY_CITY_LON, 37.618f).toDouble()
        )
    }
    fun setFallbackCity(context: Context, name: String, lat: Double, lon: Double) =
        prefs(context).edit()
            .putString(KEY_CITY_NAME, name)
            .putFloat(KEY_CITY_LAT, lat.toFloat())
            .putFloat(KEY_CITY_LON, lon.toFloat())
            .apply()

    fun lastCoords(context: Context): Pair<Double, Double>? {
        val p = prefs(context)
        val lat = p.getFloat(KEY_LAST_LAT, Float.NaN)
        val lon = p.getFloat(KEY_LAST_LON, Float.NaN)
        return if (lat.isNaN() || lon.isNaN()) null else Pair(lat.toDouble(), lon.toDouble())
    }
    fun setLastCoords(context: Context, lat: Double, lon: Double) =
        prefs(context).edit().putFloat(KEY_LAST_LAT, lat.toFloat()).putFloat(KEY_LAST_LON, lon.toFloat()).apply()

    fun sizeScale(context: Context): Float {
        val i = sizeIndex(context).coerceIn(0, 4)
        return 0.6f + i * 0.35f
    }
}
