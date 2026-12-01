package com.example.hudapp

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

class HudView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paintTime = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }
    private val paintDate = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintWeather = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintCity = Paint(Paint.ANTI_ALIAS_FLAG)

    var mirror: Boolean = true
    var textColor: Int = Color.WHITE
    var sizeScale: Float = 1.0f

    var timeText: String = "--:--:--"
    var dateText: String = ""
    var weatherText: String = ""
    var cityText: String = ""

    private var w = 0
    private var h = 0

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        this.w = w
        this.h = h
        recomputeSizes()
    }

    private fun recomputeSizes() {
        if (w == 0 || h == 0) return
        val density = resources.displayMetrics.density
        val wdp = w / density
        val base = (wdp * 0.055f * sizeScale).coerceIn(16f, 140f) * density
        paintTime.textSize = base
        paintDate.textSize = base * 0.46f
        paintWeather.textSize = base * 0.40f
        paintCity.textSize = base * 0.34f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
        if (w == 0 || h == 0) return
        paintTime.color = textColor
        paintDate.color = textColor
        paintWeather.color = textColor
        paintCity.color = textColor

        val cx = w / 2f
        val cy = h / 2f

        if (mirror) canvas.save()
        if (mirror) canvas.scale(-1f, 1f, cx, cy)

        paintTime.textAlign = Paint.Align.CENTER
        canvas.drawText(timeText, cx, cy - paintTime.textSize * 0.5f, paintTime)

        paintDate.textAlign = Paint.Align.CENTER
        canvas.drawText(dateText, cx, cy + paintTime.textSize * 0.55f, paintDate)

        paintWeather.textAlign = Paint.Align.CENTER
        canvas.drawText(weatherText, cx, cy + paintTime.textSize * 1.15f, paintWeather)

        paintCity.textAlign = Paint.Align.CENTER
        canvas.drawText(cityText, cx, cy + paintTime.textSize * 1.65f, paintCity)

        if (mirror) canvas.restore()
    }

    fun refreshFromPrefs(context: Context) {
        mirror = SettingsStore.mirror(context)
        textColor = SettingsStore.color(context)
        sizeScale = SettingsStore.sizeScale(context)
        post { recomputeSizes(); invalidate() }
    }
}
