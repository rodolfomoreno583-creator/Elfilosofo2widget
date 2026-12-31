package com.elfilosofo.widget

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import kotlin.random.Random

class MainActivity : AppCompatActivity() {
    private var idx = 0
    private var showBubble = true
    private var isWide = true
    private var frame = 0
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private lateinit var lang: String

    private val ticker = object : Runnable {
        override fun run() {
            frame = (frame + 1) % 3600
            redraw()
            handler.postDelayed(this, 240L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences(BaseFilosofoWidget.PREFS, Context.MODE_PRIVATE)
        val defaultLang = if (Locale.getDefault().language.startsWith("en")) "en" else "es"
        lang = prefs.getString(BaseFilosofoWidget.KEY_LANG, defaultLang) ?: defaultLang

        preview = findViewById(R.id.previewImage)
        status = findViewById(R.id.statusText)
        val btnQuote = findViewById<Button>(R.id.btnToggleQuote)
        val btnSize = findViewById<Button>(R.id.btnSwitchSize)
        val btnLang = findViewById<Button>(R.id.btnLanguage)

        preview.setOnClickListener {
            if (showBubble) showBubble = false
            else { idx = Random.nextInt(PhilosophyQuotes.ALL.size); showBubble = true }
            redraw()
        }

        btnQuote.setOnClickListener {
            idx = (idx + 1) % PhilosophyQuotes.ALL.size
            showBubble = true
            redraw()
        }

        btnSize.setOnClickListener {
            isWide = !isWide
            redraw()
        }

        btnLang.setOnClickListener {
            lang = if (lang == "es") "en" else "es"
            prefs.edit().putString(BaseFilosofoWidget.KEY_LANG, lang).apply()
            sendBroadcast(Intent(this, FilosofoWidget2Spaces::class.java).apply { action = BaseFilosofoWidget.ACTION_REFRESH_ALL })
            sendBroadcast(Intent(this, FilosofoWidget4Spaces::class.java).apply { action = BaseFilosofoWidget.ACTION_REFRESH_ALL })
            redraw()
        }

        redraw()
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun redraw() {
        val moon = MoonPhaseHelper.currentMoonInfo()
        status.text = if (lang == "en") {
            "${moon.emoji} ${moon.name} · ${moon.illuminationPercent}% lit · EN"
        } else {
            "${moon.emoji} ${moon.name} · ${moon.illuminationPercent}% iluminada · ES"
        }
        val q = PhilosophyQuotes.ALL[idx]
        val bmp = MascotRenderer.render(
            widthPx = if (isWide) 840 else 520,
            heightPx = if (isWide) 460 else 480,
            quote = q,
            showBubble = showBubble,
            isWide = isWide,
            woodCount = 4,
            frameIndex = frame,
            burstFrame = (frame % 32) + 1,
            lang = lang
        )
        preview.setImageBitmap(bmp)
    }
}
