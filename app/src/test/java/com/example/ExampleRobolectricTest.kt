package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ProceduralStyle
import com.example.data.StudioConfig
import com.example.data.StudioMode
import com.example.data.StudioPattern
import com.example.data.WallpaperFilter
import com.example.data.WallpaperFitMode
import com.example.engine.CropAndAdjustParams
import com.example.engine.ProceduralWallpaperRenderer
import com.example.engine.WallpaperEngine
import com.example.engine.WallpaperTransformMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `procedural renderer generates requested bitmap dimensions`() {
        val bitmap = ProceduralWallpaperRenderer.renderProcedural(
            style = ProceduralStyle.CORAL_SILK,
            width = 360,
            height = 720
        )
        assertEquals(360, bitmap.width)
        assertEquals(720, bitmap.height)
    }

    @Test
    fun `studio renderer generates pattern and quote wallpaper offline`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = StudioConfig(
            mode = StudioMode.PATTERN,
            pattern = StudioPattern.WAVES,
            quoteText = "Stay Inspired"
        )
        val bitmap = ProceduralWallpaperRenderer.renderStudio(
            context = context,
            config = config,
            width = 400,
            height = 800
        )
        assertEquals(400, bitmap.width)
        assertEquals(800, bitmap.height)
    }

    @Test
    fun `rotation swaps effective dimensions accurately`() {
        val (w0, h0) = WallpaperTransformMath.effectiveDimensions(1000, 2000, 0)
        assertEquals(1000f, w0, 0.01f)
        assertEquals(2000f, h0, 0.01f)

        val (w90, h90) = WallpaperTransformMath.effectiveDimensions(1000, 2000, 90)
        assertEquals(2000f, w90, 0.01f)
        assertEquals(1000f, h90, 0.01f)
    }

    @Test
    fun `fill covers viewport and fit contains whole photo with padding`() {
        val fillScale = WallpaperTransformMath.baseScale(2000, 1000, 1000f, 2000f, 0, WallpaperFitMode.FILL)
        val fitScale = WallpaperTransformMath.baseScale(2000, 1000, 1000f, 2000f, 0, WallpaperFitMode.FIT)
        val paddedFit = WallpaperTransformMath.baseScale(2000, 1000, 1000f, 2000f, 0, WallpaperFitMode.FIT, 0.1f)
        assertEquals(2.0f, fillScale, 0.001f)
        assertEquals(0.5f, fitScale, 0.001f)
        assertEquals(0.4f, paddedFit, 0.001f)
    }

    @Test
    fun `normalized offset clamping prevents blank edges while allowing panning`() {
        val params = CropAndAdjustParams(scale = 2.0f, normOffsetX = 5f, normOffsetY = -5f)
        val (cx, cy) = WallpaperTransformMath.clampNormalizedOffsets(1000, 2000, 1000f, 2000f, params)
        assertEquals(0.5f, cx, 0.001f)
        assertEquals(-0.5f, cy, 0.001f)
    }

    @Test
    fun `3x3 anchor offset maps corners and center cleanly`() {
        val params = CropAndAdjustParams(scale = 2.0f)
        val (tlx, tly) = WallpaperTransformMath.anchorOffset(1000, 2000, 1000f, 2000f, params, -1, -1)
        val (cx, cy) = WallpaperTransformMath.anchorOffset(1000, 2000, 1000f, 2000f, params, 0, 0)
        val (brx, bry) = WallpaperTransformMath.anchorOffset(1000, 2000, 1000f, 2000f, params, 1, 1)
        assertEquals(0.5f, tlx, 0.001f)
        assertEquals(0.5f, tly, 0.001f)
        assertEquals(0f, cx, 0.001f)
        assertEquals(0f, cy, 0.001f)
        assertEquals(-0.5f, brx, 0.001f)
        assertEquals(-0.5f, bry, 0.001f)
    }

    @Test
    fun `color matrix stays null when unmodified and builds when contrast or saturation adjusted`() {
        val defaults = CropAndAdjustParams()
        assertFalse(defaults.hasFrameChanges)
        assertFalse(defaults.hasColorChanges)
        assertNull(WallpaperEngine.buildColorMatrix(defaults))

        val adjusted = defaults.copy(contrast = 1.25f, saturation = 1.3f, filter = WallpaperFilter.ORIGINAL)
        assertTrue(adjusted.hasColorChanges)
        assertNotNull(WallpaperEngine.buildColorMatrix(adjusted))
    }

    @Test
    fun `quality warning flags only heavy upscaling beyond native pixels`() {
        val normal = CropAndAdjustParams(scale = 1.0f, fitMode = WallpaperFitMode.FILL)
        assertFalse(WallpaperTransformMath.isUpscaledBeyondNative(2160, 4800, 1080f, 2400f, normal))

        val zoomed = CropAndAdjustParams(scale = 3.5f, fitMode = WallpaperFitMode.FILL)
        assertTrue(WallpaperTransformMath.isUpscaledBeyondNative(1080, 2400, 1080f, 2400f, zoomed))
    }
}
