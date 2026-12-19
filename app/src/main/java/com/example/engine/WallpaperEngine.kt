package com.example.engine

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.DisplayMetrics
import android.view.WindowManager
import com.example.data.WallpaperBackdrop
import com.example.data.WallpaperFilter
import com.example.data.WallpaperFitMode
import com.example.data.WallpaperItem
import com.example.data.WallpaperSourceType
import com.example.data.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Resolution-independent crop, framing, and color adjustment parameters.
 * [normOffsetX] and [normOffsetY] are normalized fractions of the viewport width and height,
 * guaranteeing pixel-exact identical framing between PreviewScreen and final full-resolution export.
 */
data class CropAndAdjustParams(
    val scale: Float = 1f,
    val normOffsetX: Float = 0f,
    val normOffsetY: Float = 0f,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val fitMode: WallpaperFitMode = WallpaperFitMode.FILL,
    val backdrop: WallpaperBackdrop = WallpaperBackdrop.BLURRED,
    val fitPaddingPercent: Float = 0f,
    val fitCornerRadiusDp: Float = 0f,
    val filter: WallpaperFilter = WallpaperFilter.ORIGINAL,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val dimOverlay: Float = 0f,
    val blurAmount: Float = 0f
) {
    val isRotatedSideways: Boolean
        get() = ((rotationDegrees % 360) + 360) % 360 in listOf(90, 270)

    val hasColorChanges: Boolean
        get() = filter != WallpaperFilter.ORIGINAL ||
            abs(brightness) >= 0.001f ||
            abs(contrast - 1f) >= 0.001f ||
            abs(saturation - 1f) >= 0.001f ||
            dimOverlay >= 0.001f ||
            blurAmount >= 0.5f

    val hasFrameChanges: Boolean
        get() = scale > 1.001f ||
            abs(normOffsetX) >= 0.001f ||
            abs(normOffsetY) >= 0.001f ||
            rotationDegrees % 360 != 0 ||
            flipHorizontal ||
            flipVertical ||
            fitMode != WallpaperFitMode.FILL ||
            fitPaddingPercent >= 0.001f ||
            fitCornerRadiusDp >= 0.5f
}

data class PixelSize(val width: Int, val height: Int)

object WallpaperTransformMath {

    fun effectiveDimensions(sourceW: Int, sourceH: Int, rotationDegrees: Int): Pair<Float, Float> {
        val normRot = ((rotationDegrees % 360) + 360) % 360
        return if (normRot == 90 || normRot == 270) {
            sourceH.toFloat() to sourceW.toFloat()
        } else {
            sourceW.toFloat() to sourceH.toFloat()
        }
    }

    fun baseScale(
        sourceW: Int,
        sourceH: Int,
        targetW: Float,
        targetH: Float,
        rotationDegrees: Int,
        fitMode: WallpaperFitMode,
        fitPaddingPercent: Float = 0f
    ): Float {
        if (sourceW <= 0 || sourceH <= 0 || targetW <= 0f || targetH <= 0f) return 1f
        val (effW, effH) = effectiveDimensions(sourceW, sourceH, rotationDegrees)
        return when (fitMode) {
            WallpaperFitMode.FILL -> max(targetW / effW, targetH / effH)
            WallpaperFitMode.FIT -> {
                val padFactor = (1f - fitPaddingPercent.coerceIn(0f, 0.25f) * 2f).coerceAtLeast(0.45f)
                min((targetW * padFactor) / effW, (targetH * padFactor) / effH)
            }
        }
    }

    fun maxNormalizedOffsets(
        sourceW: Int,
        sourceH: Int,
        targetW: Float,
        targetH: Float,
        params: CropAndAdjustParams
    ): Pair<Float, Float> {
        if (sourceW <= 0 || sourceH <= 0 || targetW <= 0f || targetH <= 0f) return 0f to 0f
        val (effW, effH) = effectiveDimensions(sourceW, sourceH, params.rotationDegrees)
        val bScale = baseScale(
            sourceW, sourceH, targetW, targetH,
            params.rotationDegrees, params.fitMode, params.fitPaddingPercent
        )
        val totalScale = bScale * params.scale.coerceIn(1f, 4f)
        val drawnW = effW * totalScale
        val drawnH = effH * totalScale
        val maxX = ((drawnW - targetW) / (2f * targetW)).coerceAtLeast(0f)
        val maxY = ((drawnH - targetH) / (2f * targetH)).coerceAtLeast(0f)
        return maxX to maxY
    }

    fun clampNormalizedOffsets(
        sourceW: Int,
        sourceH: Int,
        targetW: Float,
        targetH: Float,
        params: CropAndAdjustParams
    ): Pair<Float, Float> {
        val (maxX, maxY) = maxNormalizedOffsets(sourceW, sourceH, targetW, targetH, params)
        return params.normOffsetX.coerceIn(-maxX, maxX) to params.normOffsetY.coerceIn(-maxY, maxY)
    }

    /**
     * Maps a 3×3 anchor grid position (col in -1..1, row in -1..1) to exact clamped normalized offsets.
     * Note: col = -1 shows left edge (positive offset), col = +1 shows right edge (negative offset).
     */
    fun anchorOffset(
        sourceW: Int,
        sourceH: Int,
        targetW: Float,
        targetH: Float,
        params: CropAndAdjustParams,
        horizontalAnchor: Int,
        verticalAnchor: Int
    ): Pair<Float, Float> {
        val (maxX, maxY) = maxNormalizedOffsets(sourceW, sourceH, targetW, targetH, params)
        val x = (-horizontalAnchor.coerceIn(-1, 1)) * maxX
        val y = (-verticalAnchor.coerceIn(-1, 1)) * maxY
        return x to y
    }

    fun computeFitForegroundRect(
        sourceW: Int,
        sourceH: Int,
        targetW: Float,
        targetH: Float,
        params: CropAndAdjustParams
    ): RectF {
        val (effW, effH) = effectiveDimensions(sourceW, sourceH, params.rotationDegrees)
        val bScale = baseScale(
            sourceW, sourceH, targetW, targetH,
            params.rotationDegrees, WallpaperFitMode.FIT, params.fitPaddingPercent
        )
        val totalScale = bScale * params.scale.coerceIn(1f, 4f)
        val drawnW = effW * totalScale
        val drawnH = effH * totalScale
        val (cxOff, cyOff) = clampNormalizedOffsets(sourceW, sourceH, targetW, targetH, params)
        val cx = targetW / 2f + cxOff * targetW
        val cy = targetH / 2f + cyOff * targetH
        return RectF(
            cx - drawnW / 2f,
            cy - drawnH / 2f,
            cx + drawnW / 2f,
            cy + drawnH / 2f
        )
    }

    fun buildMatrix(
        sourceW: Int,
        sourceH: Int,
        targetW: Float,
        targetH: Float,
        params: CropAndAdjustParams
    ): Matrix {
        val clampedScale = params.scale.coerceIn(1f, 4f)
        val (clampedNormX, clampedNormY) = clampNormalizedOffsets(sourceW, sourceH, targetW, targetH, params)
        val bScale = baseScale(
            sourceW, sourceH, targetW, targetH,
            params.rotationDegrees, params.fitMode, params.fitPaddingPercent
        )
        val totalScale = bScale * clampedScale
        val normRot = ((params.rotationDegrees % 360) + 360) % 360

        return Matrix().apply {
            postTranslate(-sourceW / 2f, -sourceH / 2f)
            val sx = if (params.flipHorizontal) -1f else 1f
            val sy = if (params.flipVertical) -1f else 1f
            if (sx != 1f || sy != 1f) {
                postScale(sx, sy)
            }
            if (normRot != 0) {
                postRotate(normRot.toFloat())
            }
            postScale(totalScale, totalScale)
            postTranslate(
                targetW / 2f + clampedNormX * targetW,
                targetH / 2f + clampedNormY * targetH
            )
        }
    }

    fun isUpscaledBeyondNative(
        sourceW: Int,
        sourceH: Int,
        targetW: Float,
        targetH: Float,
        params: CropAndAdjustParams
    ): Boolean {
        if (sourceW <= 0 || sourceH <= 0 || targetW <= 0f || targetH <= 0f) return false
        val totalScale = baseScale(
            sourceW, sourceH, targetW, targetH,
            params.rotationDegrees, params.fitMode, params.fitPaddingPercent
        ) * params.scale.coerceIn(1f, 4f)
        return totalScale > 1.35f
    }
}

object WallpaperEngine {

    fun getRealDisplaySize(context: Context): PixelSize {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (wm != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bounds = wm.maximumWindowMetrics.bounds
                if (bounds.width() > 0 && bounds.height() > 0) {
                    return PixelSize(bounds.width(), bounds.height())
                }
            } else {
                @Suppress("DEPRECATION")
                val metrics = DisplayMetrics()
                @Suppress("DEPRECATION")
                wm.defaultDisplay?.getRealMetrics(metrics)
                if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
                    return PixelSize(metrics.widthPixels, metrics.heightPixels)
                }
            }
        }
        val dm = context.resources.displayMetrics
        return PixelSize(dm.widthPixels.coerceAtLeast(1080), dm.heightPixels.coerceAtLeast(2400))
    }

    /**
     * Computes a rich darkened dominant/average backdrop color from the image for Fit mode.
     */
    fun extractBackdropColor(bitmap: Bitmap): Int {
        val sample = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
        var r = 0L; var g = 0L; var b = 0L
        var count = 0L
        for (y in 0 until sample.height) {
            for (x in 0 until sample.width) {
                val px = sample.getPixel(x, y)
                r += Color.red(px)
                g += Color.green(px)
                b += Color.blue(px)
                count++
            }
        }
        if (count == 0L) return Color.BLACK
        val darkFactor = 0.55f
        return Color.rgb(
            ((r / count) * darkFactor).roundToInt().coerceIn(0, 255),
            ((g / count) * darkFactor).roundToInt().coerceIn(0, 255),
            ((b / count) * darkFactor).roundToInt().coerceIn(0, 255)
        )
    }

    suspend fun getSourceDimensions(context: Context, item: WallpaperItem): PixelSize? =
        withContext(Dispatchers.IO) {
            when (item.sourceType) {
                WallpaperSourceType.DRAWABLE -> {
                    val resId = item.drawableRes ?: return@withContext null
                    val opts = BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                        inScaled = false
                    }
                    BitmapFactory.decodeResource(context.resources, resId, opts)
                    if (opts.outWidth > 0 && opts.outHeight > 0) {
                        PixelSize(opts.outWidth, opts.outHeight)
                    } else null
                }
                WallpaperSourceType.PROCEDURAL -> getRealDisplaySize(context)
                WallpaperSourceType.LOCAL_FILE -> {
                    val path = item.localFilePath ?: return@withContext null
                    val file = File(path)
                    if (!file.exists()) return@withContext null
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    if (opts.outWidth <= 0 || opts.outHeight <= 0) return@withContext null
                    val orientation = readExifOrientation(file)
                    if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                        orientation == ExifInterface.ORIENTATION_ROTATE_270
                    ) {
                        PixelSize(opts.outHeight, opts.outWidth)
                    } else {
                        PixelSize(opts.outWidth, opts.outHeight)
                    }
                }
            }
        }

    suspend fun loadSourceBitmap(
        context: Context,
        item: WallpaperItem,
        maxDimension: Int = 0
    ): Bitmap? = withContext(Dispatchers.IO) {
        when (item.sourceType) {
            WallpaperSourceType.DRAWABLE -> {
                val resId = item.drawableRes ?: return@withContext null
                decodeResourceLossless(context, resId, maxDimension)
            }
            WallpaperSourceType.PROCEDURAL -> {
                val style = item.proceduralStyle ?: return@withContext null
                val realSize = getRealDisplaySize(context)
                val renderW = if (maxDimension > 0 && realSize.width > maxDimension) maxDimension else realSize.width
                val renderH = (renderW.toFloat() * realSize.height / realSize.width.coerceAtLeast(1)).roundToInt()
                    .coerceAtLeast(1)
                ProceduralWallpaperRenderer.renderProcedural(style, renderW, renderH)
            }
            WallpaperSourceType.LOCAL_FILE -> {
                val path = item.localFilePath ?: return@withContext null
                val file = File(path)
                if (!file.exists()) return@withContext null
                decodeFileLossless(file, maxDimension)
            }
        }
    }

    suspend fun renderFinalWallpaperBitmap(
        context: Context,
        item: WallpaperItem,
        params: CropAndAdjustParams
    ): Bitmap? = withContext(Dispatchers.IO) {
        val source = loadSourceBitmap(context, item, maxDimension = 8192) ?: return@withContext null
        val display = getRealDisplaySize(context)
        val targetW = display.width.coerceAtLeast(1080)
        val targetH = display.height.coerceAtLeast(2200)

        val (effW, effH) = WallpaperTransformMath.effectiveDimensions(source.width, source.height, params.rotationDegrees)
        val aspectMatches = abs((effW / effH) - (targetW.toFloat() / targetH.toFloat())) < 0.02f
        if (!params.hasFrameChanges && !params.hasColorChanges && aspectMatches && source.width >= targetW && source.height >= targetH) {
            return@withContext source
        }

        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val highQualityPaint = Paint(
            Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG
        )

        // Draw backdrop
        if (params.fitMode == WallpaperFitMode.FIT) {
            when (params.backdrop) {
                WallpaperBackdrop.BLURRED -> {
                    val fillMatrix = WallpaperTransformMath.buildMatrix(
                        sourceW = source.width,
                        sourceH = source.height,
                        targetW = targetW.toFloat(),
                        targetH = targetH.toFloat(),
                        params = CropAndAdjustParams(
                            scale = 1.08f,
                            rotationDegrees = params.rotationDegrees,
                            flipHorizontal = params.flipHorizontal,
                            flipVertical = params.flipVertical,
                            fitMode = WallpaperFitMode.FILL
                        )
                    )
                    val bgBitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    Canvas(bgBitmap).drawBitmap(source, fillMatrix, highQualityPaint)
                    val blurredBg = applyFastBlur(bgBitmap, 18)
                    canvas.drawBitmap(blurredBg, 0f, 0f, highQualityPaint)
                    canvas.drawColor(Color.argb(64, 0, 0, 0))
                }
                WallpaperBackdrop.COLOR_MATCH -> {
                    canvas.drawColor(extractBackdropColor(source))
                }
                WallpaperBackdrop.BLACK -> {
                    canvas.drawColor(Color.BLACK)
                }
            }
        } else {
            canvas.drawColor(Color.BLACK)
        }

        val colorMatrix = buildColorMatrix(params)
        if (colorMatrix != null) {
            highQualityPaint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        }

        val matrix = WallpaperTransformMath.buildMatrix(
            sourceW = source.width,
            sourceH = source.height,
            targetW = targetW.toFloat(),
            targetH = targetH.toFloat(),
            params = params
        )

        // Optional rounded corners clip when using Fit Full Photo
        if (params.fitMode == WallpaperFitMode.FIT && params.fitCornerRadiusDp > 0.5f) {
            val density = context.resources.displayMetrics.density
            val radiusPx = params.fitCornerRadiusDp * density
            val fgRect = WallpaperTransformMath.computeFitForegroundRect(
                source.width, source.height, targetW.toFloat(), targetH.toFloat(), params
            )
            val clipPath = Path().apply { addRoundRect(fgRect, radiusPx, radiusPx, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(source, matrix, highQualityPaint)
            canvas.restore()
        } else {
            canvas.drawBitmap(source, matrix, highQualityPaint)
        }

        val maybeBlurred = if (params.blurAmount > 0.5f) {
            applyFastBlur(output, params.blurAmount.roundToInt().coerceIn(1, 25))
        } else {
            output
        }

        // Optional subtle dark dim overlay for crisp launcher icon / clock readability
        if (params.dimOverlay > 0.005f) {
            val alpha = (params.dimOverlay.coerceIn(0f, 0.7f) * 255f).roundToInt()
            Canvas(maybeBlurred).drawColor(Color.argb(alpha, 0, 0, 0))
        }

        maybeBlurred
    }

    suspend fun applyWallpaper(
        context: Context,
        item: WallpaperItem,
        params: CropAndAdjustParams,
        target: WallpaperTarget
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val finalBitmap = renderFinalWallpaperBitmap(context, item, params)
                ?: error("Unable to render wallpaper bitmap")
            val wm = WallpaperManager.getInstance(context.applicationContext)
            val flags = when (target) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            wm.setBitmap(finalBitmap, null, true, flags)
            Unit
        }
    }

    suspend fun saveToDevicePhotos(
        context: Context,
        item: WallpaperItem,
        params: CropAndAdjustParams
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderFinalWallpaperBitmap(context, item, params)
                ?: error("Unable to render wallpaper bitmap")
            val fileName = "LCU_Craft_${System.currentTimeMillis()}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LCU Craft")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Failed to create MediaStore entry")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("Failed to open MediaStore stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                fileName
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                outFile.name
            }
        }
    }

    fun copyUriToLocalFileLossless(context: Context, uri: Uri, destFile: File): Boolean {
        val resolver = context.contentResolver
        destFile.parentFile?.mkdirs()
        return runCatching {
            val copied = resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
                true
            } ?: false

            if (!copied || destFile.length() == 0L) {
                destFile.delete()
                return false
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(destFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                val fallbackBitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: run {
                        destFile.delete()
                        return false
                    }
                FileOutputStream(destFile).use { out ->
                    fallbackBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
            true
        }.getOrDefault(false)
    }

    fun buildColorMatrix(params: CropAndAdjustParams): ColorMatrix? {
        return buildColorMatrix(
            filter = params.filter,
            brightness = params.brightness,
            contrast = params.contrast,
            saturation = params.saturation
        )
    }

    fun buildColorMatrix(
        filter: WallpaperFilter,
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f
    ): ColorMatrix? {
        if (filter == WallpaperFilter.ORIGINAL &&
            abs(brightness) < 0.001f &&
            abs(contrast - 1f) < 0.001f &&
            abs(saturation - 1f) < 0.001f
        ) {
            return null
        }

        val matrix = ColorMatrix()
        when (filter) {
            WallpaperFilter.ORIGINAL -> Unit
            WallpaperFilter.VIVID -> matrix.setSaturation(1.42f)
            WallpaperFilter.WARM -> {
                matrix.set(
                    floatArrayOf(
                        1.12f, 0f, 0f, 0f, 12f,
                        0f, 1.02f, 0f, 0f, 4f,
                        0f, 0f, 0.88f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            WallpaperFilter.COOL -> {
                matrix.set(
                    floatArrayOf(
                        0.90f, 0f, 0f, 0f, -6f,
                        0f, 1.02f, 0f, 0f, 4f,
                        0f, 0f, 1.15f, 0f, 14f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            WallpaperFilter.NOIR -> {
                matrix.setSaturation(0f)
                val c = 1.18f
                val shift = (-0.5f * c + 0.5f) * 255f
                matrix.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, shift,
                            0f, c, 0f, 0f, shift,
                            0f, 0f, c, 0f, shift,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }

        if (abs(saturation - 1f) >= 0.001f) {
            val satMatrix = ColorMatrix().apply { setSaturation(saturation.coerceIn(0f, 2f)) }
            matrix.postConcat(satMatrix)
        }

        if (abs(contrast - 1f) >= 0.001f) {
            val c = contrast.coerceIn(0.6f, 1.6f)
            val t = (-0.5f * c + 0.5f) * 255f
            matrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        if (abs(brightness) >= 0.001f) {
            val offset = brightness.coerceIn(-0.4f, 0.4f) * 255f
            matrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, offset,
                        0f, 1f, 0f, 0f, offset,
                        0f, 0f, 1f, 0f, offset,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        return matrix
    }

    private fun decodeResourceLossless(context: Context, resId: Int, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
        }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sampleSize = if (maxDim > 0) calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim) else 1
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inSampleSize = sampleSize
        }
        return decodeWithOomRetry { extraShift ->
            opts.inSampleSize = sampleSize shl extraShift
            BitmapFactory.decodeResource(context.resources, resId, opts)
        }
    }

    private fun decodeFileLossless(file: File, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sampleSize = if (maxDim > 0) calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim) else 1
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inSampleSize = sampleSize
        }
        val raw = decodeWithOomRetry { extraShift ->
            opts.inSampleSize = sampleSize shl extraShift
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } ?: return null

        val orientation = readExifOrientation(file)
        return rotateBitmapIfNeeded(raw, orientation)
    }

    private fun decodeWithOomRetry(decode: (extraShift: Int) -> Bitmap?): Bitmap? {
        for (shift in 0..3) {
            try {
                return decode(shift)
            } catch (_: OutOfMemoryError) {
                System.gc()
            }
        }
        return null
    }

    private fun readExifOrientation(file: File): Int {
        return runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (width / inSampleSize > maxDim || height / inSampleSize > maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun applyFastBlur(source: Bitmap, radius: Int): Bitmap {
        val scale = (1f / (1f + radius * 0.35f)).coerceIn(0.08f, 0.45f)
        val smallW = (source.width * scale).roundToInt().coerceAtLeast(16)
        val smallH = (source.height * scale).roundToInt().coerceAtLeast(16)
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val blurredSmall = stackBlur(small, (radius / 2).coerceIn(2, 12))
        return Bitmap.createScaledBitmap(blurredSmall, source.width, source.height, true)
    }

    private fun stackBlur(bitmap: Bitmap, radius: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1

        val r = IntArray(wh); val g = IntArray(wh); val b = IntArray(wh)
        var rsum: Int; var gsum: Int; var bsum: Int
        var x: Int; var y: Int; var i: Int; var p: Int; var yp: Int
        var yi = 0; var yw = 0

        val vmin = IntArray(max(w, h))
        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        for (idx in dv.indices) dv[idx] = idx / divsum

        val stack = Array(div) { IntArray(3) }
        var stackpointer: Int; var stackstart: Int; var sir: IntArray; var rbs: Int
        val r1 = radius + 1
        var routsum: Int; var goutsum: Int; var boutsum: Int
        var rinsum: Int; var ginsum: Int; var binsum: Int

        y = 0
        while (y < h) {
            bsum = 0; gsum = 0; rsum = 0
            boutsum = 0; goutsum = 0; routsum = 0
            binsum = 0; ginsum = 0; rinsum = 0
            i = -radius
            while (i <= radius) {
                p = pix[yi + min(wm, max(i, 0))]
                sir = stack[i + radius]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                rbs = r1 - abs(i)
                rsum += sir[0] * rbs; gsum += sir[1] * rbs; bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
                i++
            }
            stackpointer = radius
            x = 0
            while (x < w) {
                r[yi] = dv[rsum]; g[yi] = dv[gsum]; b[yi] = dv[bsum]
                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]
                if (y == 0) vmin[x] = min(x + radius + 1, wm)
                p = pix[yw + vmin[x]]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]
                yi++; x++
            }
            yw += w; y++
        }

        x = 0
        while (x < w) {
            bsum = 0; gsum = 0; rsum = 0
            boutsum = 0; goutsum = 0; routsum = 0
            binsum = 0; ginsum = 0; rinsum = 0
            yp = -radius * w
            i = -radius
            while (i <= radius) {
                yi = max(0, yp) + x
                sir = stack[i + radius]
                sir[0] = r[yi]; sir[1] = g[yi]; sir[2] = b[yi]
                rbs = r1 - abs(i)
                rsum += r[yi] * rbs; gsum += g[yi] * rbs; bsum += b[yi] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
                if (i < hm) yp += w
                i++
            }
            yi = x
            stackpointer = radius
            y = 0
            while (y < h) {
                pix[yi] = (-0x1000000 and pix[yi]) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]
                if (x == 0) vmin[y] = min(y + r1, hm) * w
                p = x + vmin[y]
                sir[0] = r[p]; sir[1] = g[p]; sir[2] = b[p]
                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]
                yi += w; y++
            }
            x++
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pix, 0, w, 0, 0, w, h)
        return out
    }
}
