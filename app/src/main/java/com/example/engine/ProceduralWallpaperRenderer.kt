package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.ProceduralStyle
import com.example.data.StudioConfig
import com.example.data.StudioMode
import com.example.data.StudioPattern
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object ProceduralWallpaperRenderer {

    fun renderProcedural(
        style: ProceduralStyle,
        width: Int = 1080,
        height: Int = 2400
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        when (style) {
            ProceduralStyle.CORAL_SILK -> drawCoralSilk(canvas, width, height)
            ProceduralStyle.AURORA_MESH -> drawAuroraMesh(canvas, width, height)
            ProceduralStyle.TOPOGRAPHIC_GOLD -> drawTopographicGold(canvas, width, height)
            ProceduralStyle.OCEAN_HORIZON -> drawOceanHorizon(canvas, width, height)
            ProceduralStyle.SUNSET_ARCH -> drawSunsetArch(canvas, width, height)
            ProceduralStyle.COSMIC_DUST -> drawCosmicDust(canvas, width, height)
            ProceduralStyle.GRID_RETRO -> drawGridRetro(canvas, width, height)
            ProceduralStyle.PASTEL_CLOUD -> drawPastelCloud(canvas, width, height)
        }
        return bitmap
    }

    fun renderStudio(
        context: Context,
        config: StudioConfig,
        width: Int = 1080,
        height: Int = 2400
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pColor = config.primaryColor.toInt()
        val sColor = config.secondaryColor.toInt()
        val aColor = config.accentColor.toInt()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (config.mode) {
            StudioMode.SOLID -> {
                bgPaint.color = pColor
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            }
            StudioMode.GRADIENT, StudioMode.PATTERN -> {
                val rad = Math.toRadians(config.gradientAngleDeg.toDouble())
                val cx = width / 2f
                val cy = height / 2f
                val radius = min(width, height) * 0.85f
                val dx = (cos(rad) * radius).toFloat()
                val dy = (sin(rad) * radius).toFloat()
                bgPaint.shader = LinearGradient(
                    cx - dx, cy - dy, cx + dx, cy + dy,
                    intArrayOf(pColor, sColor, aColor),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            }
        }

        if (config.mode == StudioMode.PATTERN) {
            drawStudioPattern(canvas, width, height, config.pattern, aColor, sColor)
        }

        if (config.quoteText.isNotBlank()) {
            val typeface = ResourcesCompat.getFont(context, R.font.outfit) ?: Typeface.DEFAULT_BOLD
            val scaleFactor = width / 360f
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.textColor.toInt()
                textSize = config.textSizeSp * scaleFactor
                this.typeface = typeface
                setShadowLayer(12f * scaleFactor / 3f, 0f, 4f * scaleFactor / 3f, Color.argb(110, 0, 0, 0))
            }
            val maxTextWidth = (width * 0.82f).toInt().coerceAtLeast(100)
            val layout = StaticLayout.Builder.obtain(
                config.quoteText.trim(),
                0,
                config.quoteText.trim().length,
                textPaint,
                maxTextWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(6f * scaleFactor / 3f, 1.15f)
                .build()

            canvas.save()
            val x = (width - maxTextWidth) / 2f
            val y = (height - layout.height) / 2f
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
        }

        return bitmap
    }

    private fun drawStudioPattern(
        canvas: Canvas,
        width: Int,
        height: Int,
        pattern: StudioPattern,
        accentColor: Int,
        secondaryColor: Int
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (pattern) {
            StudioPattern.WAVES -> {
                for (layer in 0..4) {
                    val path = Path()
                    val baseY = h * (0.35f + layer * 0.13f)
                    val amp = h * (0.04f + (layer % 2) * 0.02f)
                    path.moveTo(0f, h)
                    path.lineTo(0f, baseY)
                    val steps = 60
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val x = t * w
                        val y = baseY + sin(t * 2 * PI + layer * 1.1).toFloat() * amp
                        path.lineTo(x, y)
                    }
                    path.lineTo(w, h)
                    path.close()
                    overlayPaint.style = Paint.Style.FILL
                    overlayPaint.color = withAlpha(if (layer % 2 == 0) accentColor else secondaryColor, 34 + layer * 10)
                    canvas.drawPath(path, overlayPaint)
                }
            }
            StudioPattern.CIRCLES -> {
                overlayPaint.style = Paint.Style.STROKE
                overlayPaint.strokeWidth = w * 0.005f
                val cx = w * 0.5f
                val cy = h * 0.45f
                for (i in 1..10) {
                    overlayPaint.color = withAlpha(Color.WHITE, (70 - i * 5).coerceAtLeast(15))
                    canvas.drawCircle(cx, cy, w * 0.09f * i, overlayPaint)
                }
                overlayPaint.style = Paint.Style.FILL
                overlayPaint.color = withAlpha(accentColor, 48)
                canvas.drawCircle(w * 0.2f, h * 0.22f, w * 0.28f, overlayPaint)
                canvas.drawCircle(w * 0.85f, h * 0.78f, w * 0.34f, overlayPaint)
            }
            StudioPattern.GRID -> {
                overlayPaint.style = Paint.Style.STROKE
                overlayPaint.strokeWidth = w * 0.0025f
                overlayPaint.color = withAlpha(Color.WHITE, 38)
                val step = w / 12f
                var x = 0f
                while (x <= w) {
                    canvas.drawLine(x, 0f, x, h, overlayPaint)
                    x += step
                }
                var y = 0f
                while (y <= h) {
                    canvas.drawLine(0f, y, w, y, overlayPaint)
                    y += step
                }
            }
            StudioPattern.STARS -> {
                val rng = Random(42)
                overlayPaint.style = Paint.Style.FILL
                for (i in 0..140) {
                    val sx = rng.nextFloat() * w
                    val sy = rng.nextFloat() * h
                    val r = (rng.nextFloat() * 0.0045f + 0.0012f) * w
                    overlayPaint.color = withAlpha(Color.WHITE, rng.nextInt(90, 230))
                    canvas.drawCircle(sx, sy, r, overlayPaint)
                }
            }
            StudioPattern.DIAGONAL -> {
                overlayPaint.style = Paint.Style.STROKE
                overlayPaint.strokeWidth = w * 0.032f
                val step = w * 0.12f
                var offset = -h
                var idx = 0
                while (offset < w + h) {
                    overlayPaint.color = withAlpha(if (idx % 2 == 0) Color.WHITE else accentColor, 32)
                    canvas.drawLine(offset, 0f, offset + h * 0.6f, h, overlayPaint)
                    offset += step
                    idx++
                }
            }
        }
    }

    private fun drawCoralSilk(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(Color.parseColor("#11131C"), Color.parseColor("#1E162B"), Color.parseColor("#0D0F14")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bg)

        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.shader = RadialGradient(
            w * 0.72f, h * 0.34f, w * 0.85f,
            intArrayOf(Color.parseColor("#99FF7A59"), Color.parseColor("#00FF7A59")),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.72f, h * 0.34f, w * 0.85f, glow)

        glow.shader = RadialGradient(
            w * 0.25f, h * 0.66f, w * 0.9f,
            intArrayOf(Color.parseColor("#884AD9C8"), Color.parseColor("#004AD9C8")),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.25f, h * 0.66f, w * 0.9f, glow)

        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val colors = listOf("#CCFF7A59", "#BAF6B951", "#994AD9C8", "#779B7BFF")
        colors.forEachIndexed { idx, hex ->
            val path = Path()
            val yStart = h * (0.28f + idx * 0.11f)
            path.moveTo(-w * 0.1f, h)
            path.lineTo(-w * 0.1f, yStart)
            path.cubicTo(
                w * 0.28f, yStart - h * 0.14f,
                w * 0.68f, yStart + h * 0.16f,
                w * 1.1f, yStart - h * 0.06f
            )
            path.lineTo(w * 1.1f, h)
            path.close()
            ribbonPaint.color = Color.parseColor(hex)
            canvas.drawPath(path, ribbonPaint)
        }
    }

    private fun drawAuroraMesh(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(Color.parseColor("#050B16"), Color.parseColor("#0B2027"), Color.parseColor("#090E17")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bg)

        val blobs = listOf(
            Triple(0.25f to 0.28f, 0.78f, "#AA10B981"),
            Triple(0.82f to 0.42f, 0.85f, "#9906B6D4"),
            Triple(0.42f to 0.68f, 0.88f, "#888B5CF6"),
            Triple(0.18f to 0.85f, 0.70f, "#6634D399")
        )
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        blobs.forEach { (pos, rad, hex) ->
            val cx = w * pos.first
            val cy = h * pos.second
            val r = w * rad
            val c = Color.parseColor(hex)
            p.shader = RadialGradient(cx, cy, r, intArrayOf(c, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, r, p)
        }
    }

    private fun drawTopographicGold(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(Color.parseColor("#111317"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.004f
        }
        for (i in 0..24) {
            val path = Path()
            val baseY = h * (i / 24f)
            path.moveTo(0f, baseY)
            val segs = 48
            for (s in 1..segs) {
                val t = s / segs.toFloat()
                val x = t * w
                val wave = sin(t * 3.5 * PI + i * 0.45).toFloat() * h * 0.032f +
                    cos(t * 1.8 * PI - i * 0.25).toFloat() * h * 0.02f
                path.lineTo(x, baseY + wave)
            }
            p.color = if (i % 4 == 0) Color.parseColor("#CCF6B951") else Color.parseColor("#44F6B951")
            canvas.drawPath(path, p)
        }
    }

    private fun drawOceanHorizon(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(
                    Color.parseColor("#041C2C"),
                    Color.parseColor("#0B4F6C"),
                    Color.parseColor("#14919B"),
                    Color.parseColor("#7CE8D8")
                ),
                floatArrayOf(0f, 0.38f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bg)

        val sun = Paint(Paint.ANTI_ALIAS_FLAG)
        sun.shader = RadialGradient(
            w * 0.5f, h * 0.42f, w * 0.45f,
            intArrayOf(Color.parseColor("#AAFFF3D1"), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, h * 0.42f, w * 0.45f, sun)
    }

    private fun drawSunsetArch(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(Color.parseColor("#F5E7DA"), Color.parseColor("#E8B49A"), Color.parseColor("#C96B4B")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bg)

        val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#2A1D28")
        }
        val archPath = Path().apply {
            moveTo(w * 0.16f, h)
            lineTo(w * 0.16f, h * 0.46f)
            arcTo(w * 0.16f, h * 0.25f, w * 0.84f, h * 0.67f, 180f, 180f, false)
            lineTo(w * 0.84f, h)
            close()
        }
        canvas.drawPath(archPath, archPaint)

        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F6B951")
        }
        canvas.drawCircle(w * 0.5f, h * 0.46f, w * 0.17f, sunPaint)
    }

    private fun drawCosmicDust(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(Color.parseColor("#080912"))
        val nebula = Paint(Paint.ANTI_ALIAS_FLAG)
        nebula.shader = RadialGradient(
            w * 0.6f, h * 0.45f, w * 0.9f,
            intArrayOf(Color.parseColor("#886366F1"), Color.parseColor("#44EC4899"), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.6f, h * 0.45f, w * 0.9f, nebula)

        val rng = Random(99)
        val star = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0..220) {
            val sx = rng.nextFloat() * w
            val sy = rng.nextFloat() * h
            val r = (rng.nextFloat() * 0.004f + 0.001f) * w
            star.color = withAlpha(Color.WHITE, rng.nextInt(80, 255))
            canvas.drawCircle(sx, sy, r, star)
        }
    }

    private fun drawGridRetro(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(Color.parseColor("#110D24"), Color.parseColor("#2B124C"), Color.parseColor("#19092B")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bg)

        val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.30f, 0f, h * 0.58f,
                intArrayOf(Color.parseColor("#FDE047"), Color.parseColor("#FB7185")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.5f, h * 0.44f, w * 0.28f, sun)

        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6638BDF8")
            strokeWidth = w * 0.003f
        }
        val horizon = h * 0.58f
        for (i in 0..14) {
            val frac = (i / 14f)
            val y = horizon + frac * frac * (h - horizon)
            canvas.drawLine(0f, y, w, y, grid)
        }
        for (i in -8..8) {
            canvas.drawLine(w * 0.5f + i * w * 0.04f, horizon, w * 0.5f + i * w * 0.24f, h, grid)
        }
    }

    private fun drawPastelCloud(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(Color.parseColor("#FDE2E4"), Color.parseColor("#E2ECE9"), Color.parseColor("#DFE7FD")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bg)

        val cloud = Paint(Paint.ANTI_ALIAS_FLAG)
        cloud.shader = RadialGradient(
            w * 0.3f, h * 0.32f, w * 0.7f,
            intArrayOf(Color.parseColor("#AAFFCCD5"), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.3f, h * 0.32f, w * 0.7f, cloud)

        cloud.shader = RadialGradient(
            w * 0.75f, h * 0.65f, w * 0.75f,
            intArrayOf(Color.parseColor("#AABDE0FE"), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.75f, h * 0.65f, w * 0.75f, cloud)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
