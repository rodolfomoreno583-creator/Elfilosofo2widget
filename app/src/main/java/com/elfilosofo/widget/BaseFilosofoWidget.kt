package com.elfilosofo.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import java.util.Locale
import kotlin.random.Random

abstract class BaseFilosofoWidget(
    private val layoutResId: Int,
    private val isWide: Boolean
) : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateWidget(context, manager, id, burstFrame = 0)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (intent.action == ACTION_TOGGLE_QUOTE) {
            // Keep exact thought-bubble behavior: 1st tap hides, 2nd tap shows new quote!
            val currentlyVisible = prefs.getBoolean(KEY_VISIBLE, true)
            if (currentlyVisible) {
                prefs.edit().putBoolean(KEY_VISIBLE, false).apply()
            } else {
                val currentIdx = prefs.getInt(KEY_INDEX, 0)
                var nextIdx = Random.nextInt(PhilosophyQuotes.ALL.size)
                if (nextIdx == currentIdx) nextIdx = (nextIdx + 1) % PhilosophyQuotes.ALL.size
                val wood = prefs.getInt(KEY_WOOD, 3) + 1
                prefs.edit()
                    .putBoolean(KEY_VISIBLE, true)
                    .putInt(KEY_INDEX, nextIdx)
                    .putInt(KEY_WOOD, wood)
                    .apply()
            }

            // Trigger smooth 8-second animated burst (32 frames x 250ms = 8.0 seconds!)
            val appCtx = context.applicationContext
            val targetClass = javaClass
            burstHandler.removeCallbacksAndMessages(targetClass.name)
            for (step in 1..TOTAL_BURST_FRAMES) {
                val delayMs = (step - 1) * FRAME_INTERVAL_MS
                burstHandler.postAtTime({
                    val manager = AppWidgetManager.getInstance(appCtx)
                    val ids = manager.getAppWidgetIds(ComponentName(appCtx, targetClass))
                    val f = if (step == TOTAL_BURST_FRAMES) 0 else step
                    for (id in ids) updateWidget(appCtx, manager, id, burstFrame = f)
                }, targetClass.name, android.os.SystemClock.uptimeMillis() + delayMs)
            }
        } else if (intent.action == ACTION_REFRESH_ALL) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
            for (id in ids) updateWidget(context, manager, id, burstFrame = 0)
        }
    }

    private fun updateWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        burstFrame: Int
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val idx = prefs.getInt(KEY_INDEX, 0).coerceIn(0, PhilosophyQuotes.ALL.lastIndex)
        val showBubble = prefs.getBoolean(KEY_VISIBLE, true)
        val wood = prefs.getInt(KEY_WOOD, 3)
        val defaultLang = if (Locale.getDefault().language.startsWith("en")) "en" else "es"
        val lang = prefs.getString(KEY_LANG, defaultLang) ?: defaultLang
        val quote = PhilosophyQuotes.ALL[idx]

        val bmp = MascotRenderer.render(
            widthPx = if (isWide) 840 else 520,
            heightPx = if (isWide) 460 else 480,
            quote = quote,
            showBubble = showBubble,
            isWide = isWide,
            woodCount = wood,
            frameIndex = burstFrame,
            burstFrame = burstFrame,
            lang = lang
        )

        val views = RemoteViews(context.packageName, layoutResId)
        views.setImageViewBitmap(R.id.widget_image, bmp)

        val clickIntent = Intent(context, javaClass).apply { action = ACTION_TOGGLE_QUOTE }
        val pi = PendingIntent.getBroadcast(
            context,
            appWidgetId,
            clickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pi)
        manager.updateAppWidget(appWidgetId, views)
    }

    companion object {
        const val ACTION_TOGGLE_QUOTE = "com.elfilosofo.widget.ACTION_TOGGLE_QUOTE"
        const val ACTION_REFRESH_ALL = "com.elfilosofo.widget.ACTION_REFRESH_ALL"
        const val PREFS = "elfilosofo_prefs"
        const val KEY_INDEX = "quote_index"
        const val KEY_VISIBLE = "bubble_visible"
        const val KEY_WOOD = "wood_count"
        const val KEY_LANG = "app_lang"
        private const val TOTAL_BURST_FRAMES = 32
        private const val FRAME_INTERVAL_MS = 250L
        private val burstHandler = Handler(Looper.getMainLooper())
    }
}
