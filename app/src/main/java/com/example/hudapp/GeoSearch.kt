package com.example.hudapp

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class GeoResult(val name: String, val country: String, val lat: Double, val lon: Double)

object GeoSearch {
    fun searchSync(query: String): List<GeoResult> {
        if (query.isBlank()) return emptyList()
        val q = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=10&language=ru&format=json")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        try {
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            val arr = root.optJSONArray("results") ?: return emptyList()
            val out = mutableListOf<GeoResult>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(GeoResult(
                    name = o.optString("name", ""),
                    country = o.optString("country", ""),
                    lat = o.optDouble("latitude", 0.0),
                    lon = o.optDouble("longitude", 0.0)
                ))
            }
            return out
        } catch (e: Exception) {
            return emptyList()
        } finally {
            try { conn.disconnect() } catch (_: Exception) {}
        }
    }
}
