package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.WallpaperBackdrop
import com.example.data.WallpaperFilter
import com.example.data.WallpaperFitMode
import com.example.data.WallpaperItem
import com.example.data.WallpaperTarget
import com.example.engine.CropAndAdjustParams
import com.example.engine.PixelSize
import com.example.engine.WallpaperEngine
import com.example.engine.WallpaperTransformMath
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    item: WallpaperItem,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onApplyWallpaper: (CropAndAdjustParams, WallpaperTarget) -> Unit,
    onSaveToPhotos: (CropAndAdjustParams) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val sourceDimensions by produceState<PixelSize?>(initialValue = null, key1 = item.id) {
        value = WallpaperEngine.getSourceDimensions(context, item)
    }
    val sourceBitmap by produceState<Bitmap?>(initialValue = null, key1 = item.id) {
        value = WallpaperEngine.loadSourceBitmap(context, item, maxDimension = 3200)
    }
    val matchBackdropColor by produceState(initialValue = Color.Black, key1 = sourceBitmap) {
        val bmp = sourceBitmap
        value = if (bmp != null) Color(WallpaperEngine.extractBackdropColor(bmp)) else Color.Black
    }

    var params by remember { mutableStateOf(CropAndAdjustParams()) }
    var viewportSize by remember { mutableStateOf(IntSize(1080, 2400)) }
    var showAdjustments by remember { mutableStateOf(false) }
    var adjustTab by remember { mutableIntStateOf(0) } // 0 = Frame, 1 = Align, 2 = Color
    var showGrid by remember { mutableStateOf(false) }
    var isGesturing by remember { mutableStateOf(false) }
    var overlayMode by remember { mutableIntStateOf(0) } // 0 = none, 1 = lock clock, 2 = home icons
    var showApplySheet by remember { mutableStateOf(false) }

    // Hold-to-compare original button state
    val compareInteraction = remember { MutableInteractionSource() }
    val isComparingOriginal by compareInteraction.collectIsPressedAsState()

    val effectiveParams = if (isComparingOriginal) CropAndAdjustParams() else params
    val realDisplay = remember(context) { WallpaperEngine.getRealDisplaySize(context) }

    // Automatically hide transient drag grid shortly after gesture stops
    LaunchedEffect(isGesturing) {
        if (isGesturing) {
            delay(900)
            isGesturing = false
        }
    }

    val isUpscaledWarning = remember(sourceDimensions, realDisplay, params) {
        val dims = sourceDimensions ?: return@remember false
        WallpaperTransformMath.isUpscaledBeyondNative(
            sourceW = dims.width,
            sourceH = dims.height,
            targetW = realDisplay.width.toFloat(),
            targetH = realDisplay.height.toFloat(),
            params = params
        )
    }

    val highQualityPaint = remember(effectiveParams.filter, effectiveParams.brightness, effectiveParams.contrast, effectiveParams.saturation) {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            val matrix = WallpaperEngine.buildColorMatrix(effectiveParams)
            colorFilter = matrix?.let { ColorMatrixColorFilter(it) }
        }
    }

    val backdropPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    }

    fun updateParamsClamped(next: CropAndAdjustParams) {
        val bmp = sourceBitmap
        if (bmp == null) {
            params = next
            return
        }
        val vw = viewportSize.width.toFloat().coerceAtLeast(1f)
        val vh = viewportSize.height.toFloat().coerceAtLeast(1f)
        val (cx, cy) = WallpaperTransformMath.clampNormalizedOffsets(bmp.width, bmp.height, vw, vh, next)
        params = next.copy(normOffsetX = cx, normOffsetY = cy)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { viewportSize = it }
    ) {
        val bmp = sourceBitmap
        if (bmp != null) {
            // Optional backdrop for Fit Full Photo mode
            if (effectiveParams.fitMode == WallpaperFitMode.FIT) {
                when (effectiveParams.backdrop) {
                    WallpaperBackdrop.BLURRED -> {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(26.dp)
                                    else Modifier
                                )
                        ) {
                            val bgMatrix = WallpaperTransformMath.buildMatrix(
                                sourceW = bmp.width,
                                sourceH = bmp.height,
                                targetW = size.width,
                                targetH = size.height,
                                params = CropAndAdjustParams(
                                    scale = 1.08f,
                                    rotationDegrees = effectiveParams.rotationDegrees,
                                    flipHorizontal = effectiveParams.flipHorizontal,
                                    flipVertical = effectiveParams.flipVertical,
                                    fitMode = WallpaperFitMode.FILL
                                )
                            )
                            drawIntoCanvas { canvas ->
                                canvas.nativeCanvas.drawBitmap(bmp, bgMatrix, backdropPaint)
                            }
                            drawRect(Color.Black.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.25f else 0.55f))
                        }
                    }
                    WallpaperBackdrop.COLOR_MATCH -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(matchBackdropColor)
                        )
                    }
                    WallpaperBackdrop.BLACK -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                        )
                    }
                }
            }

            // Primary pixel-exact interactive wallpaper canvas (shares exact matrix with WallpaperEngine!)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && effectiveParams.blurAmount > 0.5f) {
                            Modifier.blur((effectiveParams.blurAmount * 0.9f).dp)
                        } else Modifier
                    )
                    .pointerInput(bmp, viewportSize) {
                        detectTapGestures(
                            onDoubleTap = {
                                val nextScale = if (params.scale > 1.25f) 1f else 2f
                                updateParamsClamped(
                                    if (nextScale == 1f) params.copy(scale = 1f, normOffsetX = 0f, normOffsetY = 0f)
                                    else params.copy(scale = nextScale)
                                )
                            }
                        )
                    }
                    .pointerInput(bmp, viewportSize) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            isGesturing = true
                            val vw = viewportSize.width.toFloat().coerceAtLeast(1f)
                            val vh = viewportSize.height.toFloat().coerceAtLeast(1f)
                            val nextScale = (params.scale * zoom).coerceIn(1f, 4f)
                            updateParamsClamped(
                                params.copy(
                                    scale = nextScale,
                                    normOffsetX = params.normOffsetX + (pan.x / vw),
                                    normOffsetY = params.normOffsetY + (pan.y / vh)
                                )
                            )
                        }
                    }
            ) {
                val matrix = WallpaperTransformMath.buildMatrix(
                    sourceW = bmp.width,
                    sourceH = bmp.height,
                    targetW = size.width,
                    targetH = size.height,
                    params = effectiveParams
                )
                drawIntoCanvas { canvas ->
                    if (effectiveParams.fitMode == WallpaperFitMode.FIT && effectiveParams.fitCornerRadiusDp > 0.5f) {
                        val radiusPx = with(density) { effectiveParams.fitCornerRadiusDp.dp.toPx() }
                        val fgRect = WallpaperTransformMath.computeFitForegroundRect(
                            bmp.width, bmp.height, size.width, size.height, effectiveParams
                        )
                        val clipPath = Path().apply {
                            addRoundRect(fgRect, radiusPx, radiusPx, Path.Direction.CW)
                        }
                        canvas.nativeCanvas.save()
                        canvas.nativeCanvas.clipPath(clipPath)
                        canvas.nativeCanvas.drawBitmap(bmp, matrix, highQualityPaint)
                        canvas.nativeCanvas.restore()
                    } else {
                        canvas.nativeCanvas.drawBitmap(bmp, matrix, highQualityPaint)
                    }
                }
            }

            // Soft frost scrim fallback on API < 31 during live preview
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && effectiveParams.blurAmount > 0.5f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = (effectiveParams.blurAmount / 25f) * 0.24f))
                )
            }

            // Optional Dim Scrim for crisp launcher icon / clock contrast
            if (effectiveParams.dimOverlay > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = effectiveParams.dimOverlay.coerceIn(0f, 0.7f)))
                )
            }
        } else {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Rule-of-thirds grid (shown when toggled ON or briefly while dragging/pinching)
        AnimatedVisibility(
            visible = (showGrid || isGesturing) && !isComparingOriginal,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            RuleOfThirdsGridOverlay()
        }

        // Optional Lock Screen / Home Screen Mockup Overlay
        AnimatedVisibility(
            visible = overlayMode != 0 && !isComparingOriginal,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (overlayMode == 1) LockScreenMockupOverlay()
            else if (overlayMode == 2) HomeScreenMockupOverlay()
        }

        // Floating Top Bar + Quality / Compare Badge
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)))
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.48f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("preview_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = Color.White
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Hold-to-Compare Original button (visible once any edit is made)
                    if (params.hasFrameChanges || params.hasColorChanges) {
                        Surface(
                            shape = CircleShape,
                            color = if (isComparingOriginal) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.48f)
                        ) {
                            IconButton(
                                onClick = {},
                                interactionSource = compareInteraction,
                                modifier = Modifier.testTag("preview_compare_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Compare,
                                    contentDescription = stringResource(R.string.preview_compare_hold),
                                    tint = if (isComparingOriginal) MaterialTheme.colorScheme.onPrimary else Color.White
                                )
                            }
                        }
                    }

                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.48f)) {
                        IconButton(
                            onClick = { overlayMode = (overlayMode + 1) % 3 },
                            modifier = Modifier.testTag("preview_toggle_overlay_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.preview_toggle_mockup),
                                tint = if (overlayMode != 0) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                    }

                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.48f)) {
                        IconButton(
                            onClick = { onSaveToPhotos(params) },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("preview_save_photos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.preview_save_device),
                                tint = Color.White
                            )
                        }
                    }

                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.48f)) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("preview_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(R.string.action_favorite),
                                tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                    }
                }
            }

            // Quality / Original Preview Status Pill
            sourceDimensions?.let { dims ->
                val (effW, effH) = WallpaperTransformMath.effectiveDimensions(dims.width, dims.height, effectiveParams.rotationDegrees)
                val badgeBg = when {
                    isComparingOriginal -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f)
                    isUpscaledWarning -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                    else -> Color.Black.copy(alpha = 0.56f)
                }
                val badgeFg = when {
                    isComparingOriginal -> MaterialTheme.colorScheme.onTertiaryContainer
                    isUpscaledWarning -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> Color.White
                }
                val label = when {
                    isComparingOriginal -> stringResource(R.string.preview_compare_hold)
                    isUpscaledWarning -> "${effW.roundToInt()}×${effH.roundToInt()} • " + stringResource(R.string.preview_quality_zoomed)
                    else -> "${effW.roundToInt()}×${effH.roundToInt()} • " + stringResource(R.string.preview_quality_original)
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("preview_quality_badge"),
                    shape = CircleShape,
                    color = badgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isUpscaledWarning && !isComparingOriginal) Icons.Rounded.WarningAmber else Icons.Rounded.Hd,
                            contentDescription = null,
                            tint = if (isUpscaledWarning || isComparingOriginal) badgeFg else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(text = label, style = MaterialTheme.typography.labelMedium, color = badgeFg)
                    }
                }
            }
        }

        // Bottom Controls Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedVisibility(visible = showAdjustments) {
                PreviewAdjustPanel(
                    params = params,
                    activeTab = adjustTab,
                    showGrid = showGrid,
                    onTabChange = { adjustTab = it },
                    onToggleGrid = { showGrid = !showGrid },
                    onUpdateParams = ::updateParamsClamped,
                    onAnchorSelected = { col, row ->
                        val b = sourceBitmap ?: return@PreviewAdjustPanel
                        val (ax, ay) = WallpaperTransformMath.anchorOffset(
                            sourceW = b.width,
                            sourceH = b.height,
                            targetW = viewportSize.width.toFloat().coerceAtLeast(1f),
                            targetH = viewportSize.height.toFloat().coerceAtLeast(1f),
                            params = params,
                            horizontalAnchor = col,
                            verticalAnchor = row
                        )
                        params = params.copy(normOffsetX = ax, normOffsetY = ay)
                    },
                    onNudge = { dx, dy ->
                        updateParamsClamped(
                            params.copy(
                                normOffsetX = params.normOffsetX + dx,
                                normOffsetY = params.normOffsetY + dy
                            )
                        )
                    },
                    onResetCurrentTab = {
                        params = when (adjustTab) {
                            0 -> params.copy(
                                scale = 1f,
                                rotationDegrees = 0,
                                flipHorizontal = false,
                                flipVertical = false,
                                fitMode = WallpaperFitMode.FILL,
                                fitPaddingPercent = 0f,
                                fitCornerRadiusDp = 0f,
                                normOffsetX = 0f,
                                normOffsetY = 0f
                            )
                            1 -> params.copy(normOffsetX = 0f, normOffsetY = 0f)
                            else -> params.copy(
                                filter = WallpaperFilter.ORIGINAL,
                                brightness = 0f,
                                contrast = 1f,
                                saturation = 1f,
                                dimOverlay = 0f,
                                blurAmount = 0f
                            )
                        }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (showAdjustments) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAdjustments = !showAdjustments }
                        .testTag("preview_adjust_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = if (showAdjustments) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(if (showAdjustments) R.string.preview_done else R.string.action_edit_adjust),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (showAdjustments) MaterialTheme.colorScheme.onPrimaryContainer else Color.White
                        )
                    }
                }

                Button(
                    onClick = { showApplySheet = true },
                    enabled = !isBusy && sourceBitmap != null,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("preview_set_wallpaper_button"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(stringResource(R.string.preview_applying))
                    } else {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.preview_set_wallpaper),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }

    if (showApplySheet) {
        ModalBottomSheet(
            onDismissRequest = { showApplySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.preview_choose_target),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = stringResource(R.string.preview_choose_target_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                WallpaperTargetOption(
                    icon = Icons.Rounded.Home,
                    title = stringResource(R.string.preview_home_screen),
                    testTag = "apply_home_option",
                    onClick = {
                        showApplySheet = false
                        onApplyWallpaper(params, WallpaperTarget.HOME)
                    }
                )
                WallpaperTargetOption(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.preview_lock_screen),
                    testTag = "apply_lock_option",
                    onClick = {
                        showApplySheet = false
                        onApplyWallpaper(params, WallpaperTarget.LOCK)
                    }
                )
                WallpaperTargetOption(
                    icon = Icons.Rounded.PhonelinkSetup,
                    title = stringResource(R.string.preview_both_screens),
                    testTag = "apply_both_option",
                    highlighted = true,
                    onClick = {
                        showApplySheet = false
                        onApplyWallpaper(params, WallpaperTarget.BOTH)
                    }
                )
            }
        }
    }
}

@Composable
private fun RuleOfThirdsGridOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val lineColor = Color.White.copy(alpha = 0.36f)
        val strokeWidth = 1.5f
        val x1 = size.width / 3f
        val x2 = size.width * 2f / 3f
        val y1 = size.height / 3f
        val y2 = size.height * 2f / 3f
        drawLine(lineColor, Offset(x1, 0f), Offset(x1, size.height), strokeWidth)
        drawLine(lineColor, Offset(x2, 0f), Offset(x2, size.height), strokeWidth)
        drawLine(lineColor, Offset(0f, y1), Offset(size.width, y1), strokeWidth)
        drawLine(lineColor, Offset(0f, y2), Offset(size.width, y2), strokeWidth)
    }
}

@Composable
private fun WallpaperTargetOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    testTag: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun LockScreenMockupOverlay() {
    val timeText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateText = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 128.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dateText,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = timeText,
            color = Color.White,
            fontSize = 76.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun HomeScreenMockupOverlay() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 132.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    repeat(4) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.28f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.6f))
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White.copy(alpha = 0.2f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.38f))
                    )
                }
            }
        }
    }
}
