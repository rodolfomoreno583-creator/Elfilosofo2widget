package com.elfilosofo.widget

import android.graphics.*
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object MascotRenderer {

    fun render(
        widthPx: Int,
        heightPx: Int,
        quote: MexicanQuote,
        showBubble: Boolean,
        isWide: Boolean,
        woodCount: Int,
        frameIndex: Int = 0,
        burstFrame: Int = 0,
        lang: String = "es",
        nowMillis: Long = System.currentTimeMillis()
    ): Bitmap {
        val w = widthPx.coerceAtLeast(360)
        val h = heightPx.coerceAtLeast(320)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0
        val isDay = hour in 6.0..18.75
        val moon = MoonPhaseHelper.currentMoonInfo(nowMillis)

        val logicalW = if (isWide) 460f else 360f
        val logicalH = if (isWide) 250f else 320f
        val scale = minOf(w / logicalW, h / logicalH)
        val offsetX = (w - logicalW * scale) / 2f
        val offsetY = (h - logicalH * scale) / 2f

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val groundY = if (isWide) 216f else 284f
        val charX = if (isWide) 128f else 125f

        // Phase animation factors
        val isBurst = burstFrame in 1..32
        val b = burstFrame.toFloat()
        val f = if (isBurst) b else frameIndex.toFloat()
        val flameSway = if (isBurst) sin(b * 1.35f) * 7.5f else sin(f * 0.5f) * 1.5f
        val flameStretch = if (isBurst) 1f + sin(b * 1.9f) * 0.18f else 1f
        val shiverX = if (!isDay && isBurst) sin(b * 2.8f) * 2.8f else 0f
        val shiverY = if (!isDay && isBurst) abs(cos(b * 3.2f)) * 1.2f else 0f
        val manWoodLean = if (isDay && isBurst) sin((b / 32f) * PI.toFloat()) * 14f else 0f

        // 1. Stars / Moon (Night) or Sun Arc (Day)
        if (isDay) {
            val prog = ((hour - 6.0) / 12.75).coerceIn(0.0, 1.0)
            val sunX = (if (isWide) 55f else 50f) + (prog * (logicalW - 110f)).toFloat()
            val sunY = (if (isWide) 110f else 128f) - (sin(prog * PI) * 65f).toFloat()
            p.shader = RadialGradient(
                sunX, sunY, 44f,
                intArrayOf(Color.parseColor("#FFFBEB"), Color.parseColor("#FDE047"), Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(sunX, sunY, 44f, p)
            p.shader = null
            p.color = Color.parseColor("#FEF08A")
            canvas.drawCircle(sunX, sunY, 17f, p)

            // ZOPILOTE: perched on cactus when idle, flies across sky during 8s tap burst!
            val zCactusX = charX - 48f
            val zCactusY = groundY - 118f
            if (!isBurst) {
                drawZopilote(canvas, p, zCactusX, zCactusY, 0f, perched = true)
            } else {
                val t = (burstFrame - 1) / 31f
                val vx = zCactusX + t * (logicalW - 20f)
                val vy = zCactusY - sin(t * PI.toFloat()) * 78f
                val wingFlap = sin(b * 1.9f) * 9f
                drawZopilote(canvas, p, vx, vy, wingFlap, perched = false)
            }
        } else {
            // Vibrating / twinkling stars at night!
            val starPts = listOf(
                30f to 28f, 92f to 18f, 152f to 36f, 198f to 16f,
                248f to 30f, 304f to 18f, 360f to 28f, 412f to 22f
            )
            starPts.forEachIndexed { i, (sx, sy) ->
                if (sx < logicalW - 15f) {
                    val pulse = 0.55f + 0.45f * abs(sin(f * 1.5f + i * 1.1f))
                    val jx = sin(f * 2.2f + i) * 0.9f
                    val jy = cos(f * 2.0f + i) * 0.9f
                    p.color = Color.argb((120 + pulse * 135).toInt(), 255, 255, 240)
                    canvas.drawCircle(sx + jx, sy + jy, 1.3f + pulse * 1.6f, p)
                }
            }

            // Real astronomical moon phase
            val moonX = logicalW - 62f
            val moonY = 58f
            val r = 22f
            p.shader = RadialGradient(
                moonX, moonY, 38f,
                intArrayOf(Color.argb(120, 254, 249, 195), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(moonX, moonY, 38f, p)
            p.shader = null
            p.color = Color.argb(190, 23, 37, 84)
            canvas.drawCircle(moonX, moonY, r, p)

            val litRect = RectF(moonX - r, moonY - r, moonX + r, moonY + r)
            val moonPath = Path()
            val angle = moon.phase * 2.0 * PI
            val rx = (abs(cos(angle)) * r).toFloat()
            val innerRect = RectF(moonX - rx, moonY - r, moonX + rx, moonY + r)
            if (moon.phase > 0.485 && moon.phase < 0.515) {
                moonPath.addCircle(moonX, moonY, r, Path.Direction.CW)
            } else if (moon.phase >= 0.015 && moon.phase <= 0.985) {
                val waxing = moon.phase < 0.5
                moonPath.arcTo(litRect, if (waxing) -90f else 90f, 180f, true)
                val sweep = if (waxing) {
                    if (cos(angle) > 0) -180f else 180f
                } else {
                    if (cos(angle) < 0) -180f else 180f
                }
                moonPath.arcTo(innerRect, if (waxing) 90f else -90f, sweep, false)
                moonPath.close()
            }
            p.color = Color.parseColor("#FEF9C3")
            canvas.drawPath(moonPath, p)
        }

        // 2. Floating ground shadow
        p.color = Color.argb(150, 124, 45, 18)
        canvas.drawOval(RectF(18f, groundY - 12f, logicalW - 18f, groundY + 24f), p)
        p.color = Color.argb(165, 180, 83, 9)
        canvas.drawOval(RectF(36f, groundY - 9f, logicalW - 36f, groundY + 18f), p)

        // 3. Tall Saguaro Cactus (Left)
        val cX = charX - 84f
        p.color = Color.parseColor("#183226")
        canvas.drawRoundRect(RectF(cX, groundY - 140f, cX + 20f, groundY + 4f), 10f, 10f, p)
        canvas.drawRoundRect(RectF(cX + 16f, groundY - 82f, cX + 42f, groundY - 68f), 6f, 6f, p)
        canvas.drawRoundRect(RectF(cX + 30f, groundY - 110f, cX + 42f, groundY - 70f), 6f, 6f, p)

        // TECOLOTE (Owl): perched on cactus when idle, takes off & flies across sky during 8s tap burst!
        if (!isDay) {
            if (!isBurst) {
                drawTecolote(canvas, p, cX + 36f, groundY - 118f, flying = false, wingOffset = 0f)
            } else if (burstFrame <= 26) {
                val t = (burstFrame - 1) / 25f
                val ox = (cX + 36f) + t * (logicalW + 30f)
                val oy = (groundY - 118f) - t * 68f + sin(b * 1.4f) * 6f
                drawTecolote(canvas, p, ox, oy, flying = true, wingOffset = sin(b * 2.2f) * 11f)
            }
        }

        // 4. Campfire logs / smoke (day) / ANIMATED moving flame (night)
        val fireX = charX + 162f
        val fireY = groundY + 2f
        p.color = Color.argb(140, 28, 25, 23)
        canvas.drawOval(RectF(fireX - 30f, fireY - 7f, fireX + 30f, fireY + 7f), p)
        p.strokeWidth = 6.5f
        p.strokeCap = Paint.Cap.ROUND
        p.color = Color.parseColor("#451A03")
        canvas.drawLine(fireX - 24f, fireY, fireX + 22f, fireY - 7f, p)
        p.color = Color.parseColor("#3B1502")
        canvas.drawLine(fireX - 20f, fireY - 7f, fireX + 20f, fireY + 2f, p)

        val extraCount = woodCount.coerceAtMost(6)
        p.strokeWidth = 3.8f
        p.color = Color.parseColor("#92400E")
        for (i in 0 until extraCount) {
            val dx = (i % 3 - 1) * 8f
            val dy = (i / 3) * -6f - 8f
            canvas.drawLine(fireX - 18f + dx, fireY + dy, fireX + 16f + dx, fireY + dy - 5f, p)
        }

        if (isDay) {
            p.style = Paint.Style.FILL
            p.color = Color.argb(110, 226, 232, 240)
            canvas.drawCircle(fireX, fireY - 22f, 6f, p)
            p.color = Color.argb(75, 203, 213, 225)
            canvas.drawCircle(fireX + 6f, fireY - 36f, 8f, p)
        } else {
            val glowR = 78f + sin(f * 2.1f) * 8f
            p.shader = RadialGradient(
                fireX, fireY - 20f, glowR,
                intArrayOf(Color.argb(185, 254, 240, 138), Color.argb(115, 251, 146, 60), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(fireX, fireY - 20f, glowR, p)
            p.shader = null
            p.style = Paint.Style.FILL
            val topY = fireY - 68f * flameStretch
            val flameOuter = Path().apply {
                moveTo(fireX, fireY)
                cubicTo(fireX - 24f, fireY - 10f, fireX - 24f + flameSway * 0.5f, fireY - 36f, fireX + flameSway, topY)
                cubicTo(fireX + 24f + flameSway * 0.5f, fireY - 36f, fireX + 24f, fireY - 10f, fireX, fireY)
                close()
            }
            p.color = Color.parseColor("#DC2626")
            canvas.drawPath(flameOuter, p)
            val flameCore = Path().apply {
                moveTo(fireX, fireY - 2f)
                cubicTo(fireX - 13f, fireY - 10f, fireX - 12f + flameSway * 0.4f, fireY - 26f, fireX + flameSway * 0.7f, fireY - 42f * flameStretch)
                cubicTo(fireX + 12f + flameSway * 0.4f, fireY - 26f, fireX + 13f, fireY - 10f, fireX, fireY - 2f)
                close()
            }
            p.color = Color.parseColor("#FEF08A")
            canvas.drawPath(flameCore, p)
            // Tiny rising spark
            p.color = Color.parseColor("#FDE047")
            canvas.drawCircle(fireX + sin(f * 3f) * 14f, fireY - 58f - (frameIndex % 5) * 6f, 2f, p)
        }

        // 5. Daytime ALEBRIJE LIZARD or Nighttime DESERT MOUSE (rests when idle, moves during 8s tap burst!)
        if (isDay) {
            val lx = if (isBurst) {
                (cX + 24f) + sin(((burstFrame - 1) / 31f) * PI.toFloat()) * 135f
            } else {
                cX + 28f
            }
            val ly = groundY + 12f + if (isBurst) sin(b * 2.2f) * 1.8f else 0f
            drawAlebrijeLizard(canvas, p, lx, ly, if (isBurst) burstFrame else 0)
        } else {
            val mx = if (isBurst) {
                (logicalW - 46f) - sin(((burstFrame - 1) / 31f) * PI.toFloat()) * 150f
            } else {
                logicalW - 56f
            }
            val my = groundY + 10f
            drawMouse(canvas, p, mx, my, if (isBurst) burstFrame else 0)
        }

        // 6. Jarrito de Barro con Espuma de Pulque
        val cupX = charX + 94f
        val cupY = groundY - 26f
        p.color = Color.argb(110, 0, 0, 0)
        canvas.drawOval(RectF(cupX - 2f, cupY + 26f, cupX + 26f, cupY + 34f), p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3.2f
        p.color = Color.parseColor("#9A3412")
        canvas.drawOval(RectF(cupX + 20f, cupY + 8f, cupX + 30f, cupY + 22f), p)
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#C2410C")
        canvas.drawRoundRect(RectF(cupX, cupY + 6f, cupX + 24f, cupY + 30f), 8f, 8f, p)
        p.color = Color.parseColor("#FEF3C7")
        canvas.drawCircle(cupX + 6f, cupY + 18f, 1.3f, p)
        canvas.drawCircle(cupX + 12f, cupY + 19f, 1.3f, p)
        canvas.drawCircle(cupX + 18f, cupY + 18f, 1.3f, p)
        p.color = Color.WHITE
        canvas.drawCircle(cupX + 7f, cupY + 4f, 4f, p)
        canvas.drawCircle(cupX + 12f, cupY + 2f, 4.6f, p)
        canvas.drawCircle(cupX + 17f, cupY + 4f, 3.8f, p)

        // 7. Character with BRIGHT WOVEN MEXICAN SARAPE (never dark!) shivering slightly at night!
        canvas.save()
        canvas.translate(shiverX + manWoodLean, shiverY)

        val poncho = Path().apply {
            moveTo(charX - 58f, groundY + 4f)
            quadTo(charX - 38f, groundY - 62f, charX - 10f, groundY - 82f)
            quadTo(charX + 20f, groundY - 84f, charX + 42f, groundY - 12f)
            quadTo(charX + 28f, groundY + 12f, charX - 58f, groundY + 4f)
            close()
        }
        // Bright traditional sarape body (warm terracotta/crimson base with colorful woven stripes!)
        p.color = Color.parseColor("#C2410C")
        canvas.drawPath(poncho, p)

        canvas.save()
        canvas.clipPath(poncho)
        // Colorful traditional sarape horizontal stripes
        val stripeColors = listOf("#0D9488", "#FACC15", "#B91C1C", "#FDE68A", "#15803D", "#EA580C")
        for (i in 0 until 6) {
            p.color = Color.parseColor(stripeColors[i])
            val sy = groundY - 76f + i * 11f
            canvas.drawRect(charX - 65f, sy, charX + 52f, sy + 7f, p)
        }
        canvas.restore()

        // Bold crisp outline around sarape
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.4f
        p.color = Color.parseColor("#451A03")
        canvas.drawPath(poncho, p)
        p.style = Paint.Style.FILL

        // Classic red/yellow zigzag sarape band
        p.color = Color.parseColor("#FACC15")
        canvas.drawRect(charX - 18f, groundY - 26f, charX + 38f, groundY - 6f, p)
        p.color = Color.parseColor("#0F766E")
        canvas.drawRect(charX - 16f, groundY - 22f, charX + 36f, groundY - 10f, p)
        p.color = Color.parseColor("#DC2626")
        val zig = Path().apply {
            moveTo(charX - 14f, groundY - 11f)
            for (i in 0 until 5) {
                val zx = charX - 14f + i * 10f
                lineTo(zx + 5f, groundY - 22f)
                lineTo(zx + 10f, groundY - 11f)
            }
            close()
        }
        canvas.drawPath(zig, p)

        // Red Converse Sneakers (kept exactly as requested!)
        p.color = Color.parseColor("#DC2626")
        canvas.drawRoundRect(RectF(charX + 4f, groundY - 10f, charX + 66f, groundY + 12f), 8f, 8f, p)
        p.color = Color.WHITE
        canvas.drawRect(charX + 4f, groundY + 6f, charX + 64f, groundY + 12f, p)
        canvas.drawCircle(charX + 60f, groundY + 2f, 8f, p)
        canvas.drawCircle(charX + 20f, groundY + 1f, 4.8f, p)
        p.color = Color.parseColor("#1E293B")
        canvas.drawCircle(charX + 20f, groundY + 1f, 1.8f, p)

        // YELLOW STRAW MEXICAN SOMBRERO matching attached reference image 1000581233.jpg!
        canvas.save()
        canvas.translate(charX + 2f, groundY - 82f)
        canvas.rotate(10f)
        drawReferenceYellowSombrero(canvas, p)
        canvas.restore()

        canvas.restore() // end shiver/lean transform

        // Daytime 8s burst: visible wooden branch moving from man to the woodpile!
        if (isDay && isBurst) {
            val t = (burstFrame - 1) / 31f
            val bx = (charX + 28f) + t * 116f
            val by = (groundY - 46f) + t * 34f
            p.strokeWidth = 4.6f
            p.strokeCap = Paint.Cap.ROUND
            p.color = Color.parseColor("#78350F")
            canvas.drawLine(bx, by, bx + 28f, by - 8f, p)
            p.strokeWidth = 2.4f
            p.color = Color.parseColor("#92400E")
            canvas.drawLine(bx + 14f, by - 4f, bx + 20f, by - 14f, p)
        }

        // 8. Thought Bubble coming from character's head
        if (showBubble) {
            val bubbleLeft = if (isWide) 186f else 18f
            val bubbleRight = logicalW - 16f
            val bubbleTop = if (isWide) 24f else 18f
            val bubbleBottom = if (isWide) 122f else 130f

            p.color = Color.argb(245, 255, 253, 247)
            if (isWide) {
                canvas.drawCircle(charX + 46f, groundY - 112f, 5f, p)
                canvas.drawCircle(charX + 58f, groundY - 126f, 7.5f, p)
                canvas.drawCircle(charX + 74f, groundY - 138f, 10f, p)
            } else {
                canvas.drawCircle(charX + 8f, groundY - 126f, 5f, p)
                canvas.drawCircle(charX + 16f, groundY - 140f, 8f, p)
                canvas.drawCircle(charX + 26f, groundY - 154f, 10.5f, p)
            }

            p.setShadowLayer(8f, 0f, 4f, Color.argb(90, 0, 0, 0))
            canvas.drawRoundRect(RectF(bubbleLeft, bubbleTop, bubbleRight, bubbleBottom), 28f, 28f, p)
            p.clearShadowLayer()

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = if (isWide) 13.5f else 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B45309")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            val cx = (bubbleLeft + bubbleRight) / 2f
            val maxLineWidth = (bubbleRight - bubbleLeft) - 24f
            val quoteText = quote.textFor(lang)
            val lines = wrapText("“$quoteText”", textPaint, maxLineWidth, if (isWide) 3 else 4)
            var ty = bubbleTop + 26f
            for (line in lines) {
                canvas.drawText(line, cx, ty, textPaint)
                ty += 17f
            }
            canvas.drawText("${quote.author} · ${quote.id}/100", cx, bubbleBottom - 11f, authorPaint)
        }

        canvas.restore()
        return bitmap
    }

    private fun drawReferenceYellowSombrero(canvas: Canvas, p: Paint) {
        val ink = Color.parseColor("#111111")
        // Rounded dome crown (straw cream-yellow like image)
        val crown = Path().apply {
            moveTo(-26f, -2f)
            cubicTo(-26f, -34f, -12f, -38f, 0f, -38f)
            cubicTo(12f, -38f, 26f, -34f, 26f, -2f)
            close()
        }
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#EDE29D")
        canvas.drawPath(crown, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = ink
        canvas.drawPath(crown, p)

        // Underside curved darker tan brim
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#B89F6A")
        val underBrim = Path().apply {
            moveTo(-62f, 2f)
            quadTo(0f, 34f, 62f, 2f)
            quadTo(0f, 16f, -62f, 2f)
            close()
        }
        canvas.drawPath(underBrim, p)

        // Wide upturned curved outer brim (cream/straw yellow with bold black outline!)
        val outerBrim = Path().apply {
            moveTo(-66f, -12f)
            quadTo(0f, 12f, 66f, -12f)
            lineTo(58f, 12f)
            quadTo(0f, 28f, -58f, 12f)
            close()
        }
        p.color = Color.parseColor("#EDE29D")
        canvas.drawPath(outerBrim, p)

        // Alternating RED & YELLOW triangle zigzag border right across the upturned brim (exact match to 1000581233.jpg!)
        val numTris = 10
        val step = 120f / numTris
        for (i in 0 until numTris) {
            val x1 = -60f + i * step
            val x2 = x1 + step
            val xm = (x1 + x2) / 2f
            val yTop1 = -10f + (1f - (x1 * x1) / 3600f) * 16f
            val yTop2 = -10f + (1f - (x2 * x2) / 3600f) * 16f
            val yBot = 6f + (1f - (xm * xm) / 3600f) * 16f
            val tri = Path().apply {
                moveTo(x1, yTop1)
                lineTo(x2, yTop2)
                lineTo(xm, yBot)
                close()
            }
            p.style = Paint.Style.FILL
            p.color = if (i % 2 == 0) Color.parseColor("#DC2626") else Color.parseColor("#FACC15")
            canvas.drawPath(tri, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.8f
            p.color = ink
            canvas.drawPath(tri, p)
        }

        // Bold cartoon outline over outer brim
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = ink
        canvas.drawPath(outerBrim, p)
        p.style = Paint.Style.FILL
    }

    private fun drawZopilote(canvas: Canvas, p: Paint, x: Float, y: Float, flap: Float, perched: Boolean = false) {
        p.style = Paint.Style.FILL
        if (perched) {
            // Compact dark body perched calmly on cactus
            p.color = Color.parseColor("#18181B")
            canvas.drawOval(RectF(x - 8f, y - 8f, x + 8f, y + 12f), p)
            p.color = Color.parseColor("#27272A")
            canvas.drawOval(RectF(x - 6f, y - 2f, x + 6f, y + 10f), p)
            // Classic red turkey-vulture head + tiny beak
            p.color = Color.parseColor("#B91C1C")
            canvas.drawCircle(x + 1f, y - 10f, 4.2f, p)
            p.color = Color.parseColor("#FDE68A")
            canvas.drawCircle(x + 5f, y - 9f, 1.8f, p)
        } else {
            val wing = Path().apply {
                moveTo(x, y)
                quadTo(x - 14f, y - 10f - flap, x - 28f, y - 2f - flap)
                quadTo(x - 14f, y + 4f, x, y + 4f)
                quadTo(x + 14f, y + 4f, x + 28f, y - 2f - flap)
                quadTo(x + 14f, y - 10f - flap, x, y)
                close()
            }
            p.color = Color.parseColor("#18181B")
            canvas.drawPath(wing, p)
            p.color = Color.parseColor("#B91C1C")
            canvas.drawCircle(x - 4f, y + 2f, 2.8f, p)
        }
    }

    private fun drawAlebrijeLizard(canvas: Canvas, p: Paint, x: Float, y: Float, frame: Int) {
        // Curly folk-art tail
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.6f
        p.color = Color.parseColor("#EC4899")
        canvas.drawArc(RectF(x - 18f, y - 8f, x - 4f, y + 4f), 90f, 220f, false, p)
        // Vibrant turquoise body
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#06B6D4")
        canvas.drawOval(RectF(x - 8f, y - 5f, x + 12f, y + 5f), p)
        // Alebrije bright yellow/orange/magenta dots!
        p.color = Color.parseColor("#FACC15")
        canvas.drawCircle(x - 2f, y, 2f, p)
        p.color = Color.parseColor("#F97316")
        canvas.drawCircle(x + 4f, y - 1f, 1.8f, p)
        p.color = Color.parseColor("#EC4899")
        canvas.drawCircle(x + 10f, y - 1f, 2.2f, p)
        // Tiny legs stepping
        p.color = Color.parseColor("#FACC15")
        val step = if (frame % 2 == 0) 2f else -2f
        canvas.drawCircle(x - 3f, y + 5f + step * 0.4f, 1.5f, p)
        canvas.drawCircle(x + 7f, y + 5f - step * 0.4f, 1.5f, p)
    }

    private fun drawMouse(canvas: Canvas, p: Paint, x: Float, y: Float, frame: Int) {
        // Tiny tail
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.6f
        p.color = Color.parseColor("#FCA5A5")
        canvas.drawArc(RectF(x + 8f, y - 6f, x + 22f, y + 4f), 20f, 150f, false, p)
        // Body
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#94A3B8")
        canvas.drawOval(RectF(x - 8f, y - 6f, x + 10f, y + 5f), p)
        // Ears
        canvas.drawCircle(x - 4f, y - 7f, 3f, p)
        canvas.drawCircle(x + 1f, y - 7f, 2.8f, p)
        p.color = Color.parseColor("#FDA4AF")
        canvas.drawCircle(x - 4f, y - 7f, 1.5f, p)
        // Tiny eye & nose
        p.color = Color.parseColor("#0F172A")
        canvas.drawCircle(x - 5.5f, y - 1f, 1.1f, p)
        p.color = Color.parseColor("#FB7185")
        canvas.drawCircle(x - 8.5f, y + 1f, 1.2f, p)
        // Subtle hop
        val _ignored = frame
    }

    private fun drawTecolote(canvas: Canvas, p: Paint, x: Float, y: Float, flying: Boolean, wingOffset: Float) {
        p.style = Paint.Style.FILL
        if (flying) {
            p.color = Color.parseColor("#78350F")
            val wings = Path().apply {
                moveTo(x, y)
                quadTo(x - 16f, y - 12f - wingOffset, x - 26f, y - 2f - wingOffset)
                quadTo(x - 12f, y + 6f, x, y + 5f)
                quadTo(x + 12f, y + 6f, x + 26f, y - 2f - wingOffset)
                quadTo(x + 16f, y - 12f - wingOffset, x, y)
                close()
            }
            canvas.drawPath(wings, p)
        }
        // Round owl body
        p.color = Color.parseColor("#92400E")
        canvas.drawOval(RectF(x - 9f, y - 10f, x + 9f, y + 12f), p)
        // Light belly
        p.color = Color.parseColor("#FDE68A")
        canvas.drawOval(RectF(x - 5f, y - 1f, x + 5f, y + 10f), p)
        // Ear tufts
        p.color = Color.parseColor("#78350F")
        canvas.drawCircle(x - 6f, y - 9f, 3f, p)
        canvas.drawCircle(x + 6f, y - 9f, 3f, p)
        // Big glowing owl eyes
        p.color = Color.parseColor("#FEF08A")
        canvas.drawCircle(x - 3.5f, y - 4f, 3f, p)
        canvas.drawCircle(x + 3.5f, y - 4f, 3f, p)
        p.color = Color.BLACK
        canvas.drawCircle(x - 3.5f, y - 4f, 1.4f, p)
        canvas.drawCircle(x + 3.5f, y - 4f, 1.4f, p)
        // Tiny beak
        p.color = Color.parseColor("#F59E0B")
        canvas.drawCircle(x, y - 1f, 1.6f, p)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val test = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(test) <= maxWidth) {
                current = StringBuilder(test)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
                if (lines.size == maxLines - 1) break
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current.toString())
        }
        return lines
    }
}
