package com.elfilosofo.widget

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

data class MoonInfo(
    val phase: Double,
    val illuminationPercent: Int,
    val name: String,
    val emoji: String
)

object MoonPhaseHelper {
    private const val SYNODIC_MONTH = 29.530588853

    fun currentMoonInfo(nowMillis: Long = System.currentTimeMillis()): MoonInfo {
        val refCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2000, Calendar.JANUARY, 6, 18, 14, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysSinceRef = (nowMillis - refCal.timeInMillis) / 86_400_000.0
        var phase = (daysSinceRef % SYNODIC_MONTH) / SYNODIC_MONTH
        if (phase < 0) phase += 1.0

        val illumination = (((1.0 - cos(phase * 2.0 * PI)) / 2.0) * 100.0).roundToInt()

        val (name, emoji) = when {
            phase < 0.03 || phase > 0.97 -> "Luna nueva" to "🌑"
            phase < 0.22 -> "Luna creciente" to "🌒"
            phase < 0.28 -> "Cuarto creciente" to "🌓"
            phase < 0.47 -> "Gibosa creciente" to "🌔"
            phase < 0.53 -> "Luna llena" to "🌕"
            phase < 0.72 -> "Gibosa menguante" to "🌖"
            phase < 0.78 -> "Cuarto menguante" to "🌗"
            else -> "Luna menguante" to "🌘"
        }

        return MoonInfo(phase, illumination, name, emoji)
    }
}
