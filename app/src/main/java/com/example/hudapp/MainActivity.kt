package com.example.hudapp

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var mirrorCb: CheckBox
    private lateinit var colorGroup: RadioGroup
    private lateinit var sizeSeek: SeekBar
    private lateinit var intervalSeek: SeekBar
    private lateinit var intervalLabel: TextView
    private lateinit var cityField: EditText
    private lateinit var cityResult: TextView
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildLayout())
        updateStatus()
    }

    private fun buildLayout(): View {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        fun label(text: String): TextView = TextView(this).apply {
            this.text = text; setTextColor(Color.WHITE); textSize = 14f
        }

        val title = TextView(this).apply {
            text = "HUD — дата, время, погода"; textSize = 20f; setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(16))
        }
        root.addView(title)

        statusText = label("Статус: …")
        root.addView(statusText)

        val launchBtn = Button(this).apply { text = "Запустить HUD" }
        launchBtn.setOnClickListener { startActivity(Intent(this@MainActivity, HudActivity::class.java)) }
        root.addView(launchBtn)

        mirrorCb = CheckBox(this).apply {
            text = "Зеркалировать для стекла"; setTextColor(Color.WHITE); isChecked = SettingsStore.mirror(this@MainActivity)
        }
        mirrorCb.setOnCheckedChangeListener { _, c -> SettingsStore.setMirror(this@MainActivity, c) }
        root.addView(mirrorCb)

        root.addView(label("Цвет текста"))
        colorGroup = RadioGroup(this).apply { orientation = LinearLayout.HORIZONTAL }
        val whiteRb = RadioButton(this).apply { text = "Белый"; setTextColor(Color.WHITE); id = 1 }
        val amberRb = RadioButton(this).apply { text = "Янтарь"; setTextColor(Color.WHITE); id = 2 }
        val greenRb = RadioButton(this).apply { text = "Зелёный"; setTextColor(Color.WHITE); id = 3 }
        colorGroup.addView(whiteRb); colorGroup.addView(amberRb); colorGroup.addView(greenRb)
        colorGroup.check(when (SettingsStore.color(this)) {
            Color.parseColor("#FFB300") -> 2; Color.parseColor("#00FF99") -> 3; else -> 1
        })
        colorGroup.setOnCheckedChangeListener { _, id ->
            SettingsStore.setColor(this@MainActivity, when (id) { 2 -> "amber"; 3 -> "green"; else -> "white" })
        }
        root.addView(colorGroup)

        root.addView(label("Размер текста"))
        sizeSeek = SeekBar(this).apply { max = 4; progress = SettingsStore.sizeIndex(this@MainActivity) }
        root.addView(sizeSeek)
        sizeSeek.setOnSeekBarChangeListener(simpleSeek { SettingsStore.setSizeIndex(this@MainActivity, it) })

        intervalLabel = label("Интервал погоды: ${SettingsStore.weatherIntervalMin(this)} мин")
        root.addView(intervalLabel)
        intervalSeek = SeekBar(this).apply { max = 59; progress = SettingsStore.weatherIntervalMin(this@MainActivity) }
        intervalSeek.setOnSeekBarChangeListener(simpleSeek { m ->
            SettingsStore.setWeatherIntervalMin(this@MainActivity, m)
            intervalLabel.text = "Интервал погоды: $m мин"
        })
        root.addView(intervalSeek)

        root.addView(label("Резервный город (если GPS молчит)"))
        cityField = EditText(this).apply { hint = "Москва"; setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#99FFFFFF")) }
        root.addView(cityField)
        val searchBtn = Button(this).apply { text = "Найти город" }
        searchBtn.setOnClickListener { searchCity() }
        root.addView(searchBtn)
        cityResult = label("")
        root.addView(cityResult)

        val permBtn = Button(this).apply { text = "Разрешить доступ к геолокации" }
        permBtn.setOnClickListener { requestPerms() }
        root.addView(permBtn)

        scroll.addView(root)
        return scroll
    }

    private fun searchCity() {
        val q = cityField.text.toString().trim()
        if (q.isBlank()) { cityResult.text = "Введите название города"; return }
        cityResult.text = "Поиск…"
        Thread {
            val results = GeoSearch.searchSync(q)
            runOnUiThread {
                if (results.isEmpty()) { cityResult.text = "Не найдено"; return@runOnUiThread }
                val names = results.map { "${it.name} (${it.country}) · ${it.lat}, ${it.lon}" }.toTypedArray()
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Выберите город")
                    .setItems(names) { _, which ->
                        val r = results[which]
                        SettingsStore.setFallbackCity(this@MainActivity, r.name, r.lat, r.lon)
                        cityResult.text = "${r.name} (${r.country}) — резервный город"
                        updateStatus()
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }
        }.start()
    }

    private fun requestPerms() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 1001)
        } else {
            updateStatus()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        updateStatus()
    }

    private fun updateStatus() {
        val granted = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        statusText.text = if (granted) "Геолокация: разрешена" else "Геолокация: запрещена — используется резервный город"
    }

    private fun simpleSeek(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) { if (fromUser) onChange(progress) }
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
