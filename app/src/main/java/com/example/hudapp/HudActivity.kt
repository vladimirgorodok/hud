package com.example.hudapp

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HudActivity : Activity() {

    private lateinit var view: HudView
    private val handler = Handler(Looper.getMainLooper())
    private var lastWeatherFetch = 0L
    private var lat = 55.752
    private var lon = 37.618
    private var locManager: LocationManager? = null

    private val clockFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEEE, dd.MM.yyyy", Locale("ru"))

    private val locListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            lat = location.latitude
            lon = location.longitude
            SettingsStore.setLastCoords(this@HudActivity, lat, lon)
            view.cityText = "%.5f · %.5f".format(lat, lon)
            triggerWeather()
        }
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUI()
        view = HudView(this)
        view.refreshFromPrefs(this)
        setContentView(view)

        val (fName, fLat, fLon) = SettingsStore.fallbackCity(this)
        lat = fLat; lon = fLon
        view.cityText = fName

        locManager = getSystemService(LOCATION_SERVICE) as? LocationManager
        startGps()
    }

    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    private fun hasLocationPermission(): Boolean =
        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun startGps() {
        if (!hasLocationPermission()) { view.cityText = "GPS: нет разрешения"; triggerWeather(); return }
        val lm = locManager ?: return
        try {
            val lastGps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val lastNet = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val best = listOfNotNull(lastGps, lastNet).maxByOrNull { it.time }
            if (best != null) {
                lat = best.latitude; lon = best.longitude
                SettingsStore.setLastCoords(this, lat, lon)
            }
        } catch (_: SecurityException) {}
        try { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000L, 10f, locListener) } catch (_: Exception) {}
        try { lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 10000L, 20f, locListener) } catch (_: Exception) {}
        view.cityText = "%.5f · %.5f".format(lat, lon)
        triggerWeather()
    }

    override fun onResume() {
        super.onResume()
        view.refreshFromPrefs(this)
        handler.post(tick)
        startGps()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
        try { locManager?.removeUpdates(locListener) } catch (_: Exception) {}
    }

    private val tick = object : Runnable {
        override fun run() {
            val now = Date()
            view.timeText = clockFormat.format(now)
            view.dateText = dateFormat.format(now)
            val elapsed = System.currentTimeMillis() - lastWeatherFetch
            if (lastWeatherFetch == 0L || elapsed > SettingsStore.weatherIntervalMin(this@HudActivity) * 60_000L) {
                triggerWeather()
            }
            view.invalidate()
            handler.postDelayed(this, 1000L)
        }
    }

    private fun triggerWeather() {
        val interval = SettingsStore.weatherIntervalMin(this) * 60_000L
        val (fName, fLat, fLon) = SettingsStore.fallbackCity(this)
        val last = SettingsStore.lastCoords(this)
        val useLat: Double
        val useLon: Double
        if (last != null) { useLat = last.first; useLon = last.second }
        else { useLat = fLat; useLon = fLon }
        val t0 = System.currentTimeMillis()
        Thread {
            val r = WeatherFetcher.fetchSync(useLat, useLon)
            handler.post {
                if (r != null) {
                    view.weatherText = "${r.description} · ${fmtTemp(r.temp)} °C · ветер ${r.windspeed.toInt()} км/ч"
                    view.cityText = fName
                } else {
                    view.weatherText = "Погода недоступна"
                }
            }
            lastWeatherFetch = System.currentTimeMillis()
        }.start()
    }

    private fun fmtTemp(t: Double): String = "%.1f".format(t)

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}
