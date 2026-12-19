package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WallpaperBackdrop
import com.example.data.WallpaperFilter
import com.example.data.WallpaperFitMode
import com.example.engine.CropAndAdjustParams
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PreviewAdjustPanel(
    params: CropAndAdjustParams,
    activeTab: Int,
    showGrid: Boolean,
    onTabChange: (Int) -> Unit,
    onToggleGrid: () -> Unit,
    onUpdateParams: (CropAndAdjustParams) -> Unit,
    onAnchorSelected: (col: Int, row: Int) -> Unit,
    onNudge: (dxNorm: Float, dyNorm: Float) -> Unit,
    onResetCurrentTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 310.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        tonalElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: 3 Tabs (Frame | Align | Color) + Reset current tab
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabs = listOf(
                    stringResource(R.string.preview_tab_frame),
                    stringResource(R.string.preview_tab_align),
                    stringResource(R.string.preview_tab_color)
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    tabs.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = activeTab == index,
                            onClick = { onTabChange(index) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                            icon = {},
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.testTag("preview_adjust_tab_$index")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onResetCurrentTab,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.testTag("preview_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(stringResource(R.string.preview_reset_tab), maxLines = 1)
                }
            }

            // Scrollable compact content area so nothing clips on small screens or large fonts
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (activeTab) {
                    0 -> FrameTabContent(
                        params = params,
                        showGrid = showGrid,
                        onToggleGrid = onToggleGrid,
                        onUpdateParams = onUpdateParams
                    )
                    1 -> AlignTabContent(
                        params = params,
                        onAnchorSelected = onAnchorSelected,
                        onNudge = onNudge
                    )
                    else -> ColorTabContent(
                        params = params,
                        onUpdateParams = onUpdateParams
                    )
                }
            }
        }
    }
}

@Composable
private fun FrameTabContent(
    params: CropAndAdjustParams,
    showGrid: Boolean,
    onToggleGrid: () -> Unit,
    onUpdateParams: (CropAndAdjustParams) -> Unit
) {
    // Fit / Fill + Backdrop pills
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = params.fitMode == WallpaperFitMode.FILL,
                onClick = {
                    onUpdateParams(params.copy(fitMode = WallpaperFitMode.FILL, normOffsetX = 0f, normOffsetY = 0f))
                },
                leadingIcon = { Icon(Icons.Rounded.CropFree, null, Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.preview_fit_fill)) },
                colors = selectedPrimaryChipColors(),
                modifier = Modifier.testTag("preview_fit_fill_chip")
            )
        }
        item {
            FilterChip(
                selected = params.fitMode == WallpaperFitMode.FIT,
                onClick = {
                    onUpdateParams(params.copy(fitMode = WallpaperFitMode.FIT, scale = 1f, normOffsetX = 0f, normOffsetY = 0f))
                },
                leadingIcon = { Icon(Icons.Rounded.FitScreen, null, Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.preview_fit_full)) },
                colors = selectedPrimaryChipColors(),
                modifier = Modifier.testTag("preview_fit_full_chip")
            )
        }
        if (params.fitMode == WallpaperFitMode.FIT) {
            item {
                FilterChip(
                    selected = params.backdrop == WallpaperBackdrop.BLURRED,
                    onClick = { onUpdateParams(params.copy(backdrop = WallpaperBackdrop.BLURRED)) },
                    label = { Text(stringResource(R.string.preview_backdrop_blur)) },
                    modifier = Modifier.testTag("preview_bg_blur_chip")
                )
            }
            item {
                FilterChip(
                    selected = params.backdrop == WallpaperBackdrop.COLOR_MATCH,
                    onClick = { onUpdateParams(params.copy(backdrop = WallpaperBackdrop.COLOR_MATCH)) },
                    label = { Text(stringResource(R.string.preview_backdrop_match)) },
                    modifier = Modifier.testTag("preview_bg_match_chip")
                )
            }
            item {
                FilterChip(
                    selected = params.backdrop == WallpaperBackdrop.BLACK,
                    onClick = { onUpdateParams(params.copy(backdrop = WallpaperBackdrop.BLACK)) },
                    label = { Text(stringResource(R.string.preview_backdrop_black)) },
                    modifier = Modifier.testTag("preview_bg_black_chip")
                )
            }
        }
    }

    // Rotate, Flip H, Flip V, Grid
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            ActionToggleChip(
                icon = Icons.AutoMirrored.Rounded.RotateRight,
                label = stringResource(R.string.preview_rotate),
                selected = params.rotationDegrees % 360 != 0,
                testTag = "preview_rotate_button",
                onClick = {
                    onUpdateParams(
                        params.copy(
                            rotationDegrees = (params.rotationDegrees + 90) % 360,
                            normOffsetX = 0f,
                            normOffsetY = 0f
                        )
                    )
                }
            )
        }
        item {
            ActionToggleChip(
                icon = Icons.Rounded.Flip,
                label = stringResource(R.string.preview_flip_h),
                selected = params.flipHorizontal,
                testTag = "preview_flip_button",
                onClick = { onUpdateParams(params.copy(flipHorizontal = !params.flipHorizontal)) }
            )
        }
        item {
            ActionToggleChip(
                icon = Icons.Rounded.SwapVert,
                label = stringResource(R.string.preview_flip_v),
                selected = params.flipVertical,
                testTag = "preview_flip_v_button",
                onClick = { onUpdateParams(params.copy(flipVertical = !params.flipVertical)) }
            )
        }
        item {
            ActionToggleChip(
                icon = Icons.Rounded.GridOn,
                label = stringResource(R.string.preview_grid),
                selected = showGrid,
                testTag = "preview_grid_button",
                onClick = onToggleGrid
            )
        }
    }

    // Precision Zoom Slider with -/+ Stepper Buttons
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Rounded.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            text = stringResource(R.string.preview_zoom_label),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .width(44.dp)
                .clickable { onUpdateParams(params.copy(scale = 1f, normOffsetX = 0f, normOffsetY = 0f)) }
        )
        IconButton(
            onClick = { onUpdateParams(params.copy(scale = (params.scale - 0.1f).coerceIn(1f, 4f))) },
            modifier = Modifier.testTag("preview_zoom_out_btn")
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.preview_zoom_out), modifier = Modifier.size(18.dp))
        }
        Slider(
            value = params.scale,
            onValueChange = { onUpdateParams(params.copy(scale = it)) },
            valueRange = 1f..4f,
            modifier = Modifier
                .weight(1f)
                .testTag("preview_zoom_slider")
        )
        IconButton(
            onClick = { onUpdateParams(params.copy(scale = (params.scale + 0.1f).coerceIn(1f, 4f))) },
            modifier = Modifier.testTag("preview_zoom_in_btn")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.preview_zoom_in), modifier = Modifier.size(18.dp))
        }
        Text(
            text = String.format(Locale.US, "%.1f×", params.scale),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.width(34.dp)
        )
    }

    // Border & Rounded Corners controls when Fit Full Photo mode is active
    if (params.fitMode == WallpaperFitMode.FIT) {
        LabeledAdjustSlider(
            icon = Icons.Rounded.SpaceBar,
            label = stringResource(R.string.preview_padding),
            value = params.fitPaddingPercent,
            valueRange = 0f..0.18f,
            displayText = "${(params.fitPaddingPercent * 100).roundToInt()}%",
            onReset = { onUpdateParams(params.copy(fitPaddingPercent = 0f)) },
            onValueChange = { onUpdateParams(params.copy(fitPaddingPercent = it)) }
        )
        LabeledAdjustSlider(
            icon = Icons.Rounded.RoundedCorner,
            label = stringResource(R.string.preview_corners),
            value = params.fitCornerRadiusDp,
            valueRange = 0f..36f,
            displayText = "${params.fitCornerRadiusDp.roundToInt()}dp",
            onReset = { onUpdateParams(params.copy(fitCornerRadiusDp = 0f)) },
            onValueChange = { onUpdateParams(params.copy(fitCornerRadiusDp = it)) }
        )
    }
}

@Composable
private fun AlignTabContent(
    params: CropAndAdjustParams,
    onAnchorSelected: (col: Int, row: Int) -> Unit,
    onNudge: (dxNorm: Float, dyNorm: Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 3x3 Visual Anchor Pad
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.preview_position_pad),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (row in -1..1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (col in -1..1) {
                                val isCenter = col == 0 && row == 0
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onAnchorSelected(col, row) }
                                        .testTag("anchor_${col + 1}_${row + 1}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isCenter) 14.dp else 9.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isCenter) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Precision D-Pad Fine Nudge arrows
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.preview_nudge_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    IconButton(
                        onClick = { onNudge(0f, 0.03f) },
                        modifier = Modifier.testTag("nudge_up")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move photo down")
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        IconButton(
                            onClick = { onNudge(0.03f, 0f) },
                            modifier = Modifier.testTag("nudge_left")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move photo right")
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        IconButton(
                            onClick = { onAnchorSelected(0, 0) },
                            modifier = Modifier.testTag("nudge_center")
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.preview_align_center),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        IconButton(
                            onClick = { onNudge(-0.03f, 0f) },
                            modifier = Modifier.testTag("nudge_right")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move photo left")
                        }
                    }
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    IconButton(
                        onClick = { onNudge(0f, -0.03f) },
                        modifier = Modifier.testTag("nudge_down")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move photo up")
                    }
                }
            }
        }
    }

    Text(
        text = stringResource(R.string.preview_double_tap_hint),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun ColorTabContent(
    params: CropAndAdjustParams,
    onUpdateParams: (CropAndAdjustParams) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(WallpaperFilter.entries) { filter ->
            FilterChip(
                selected = params.filter == filter,
                onClick = { onUpdateParams(params.copy(filter = filter)) },
                label = { Text(filterDisplayLabel(filter)) },
                colors = selectedPrimaryChipColors()
            )
        }
    }

    LabeledAdjustSlider(
        icon = Icons.Rounded.Brightness6,
        label = stringResource(R.string.preview_brightness),
        value = params.brightness,
        valueRange = -0.35f..0.35f,
        displayText = "${(params.brightness * 100).roundToInt()}%",
        onReset = { onUpdateParams(params.copy(brightness = 0f)) },
        onValueChange = { onUpdateParams(params.copy(brightness = it)) }
    )

    LabeledAdjustSlider(
        icon = Icons.Rounded.Contrast,
        label = stringResource(R.string.preview_contrast),
        value = params.contrast,
        valueRange = 0.7f..1.5f,
        displayText = "${((params.contrast - 1f) * 100).roundToInt()}%",
        onReset = { onUpdateParams(params.copy(contrast = 1f)) },
        onValueChange = { onUpdateParams(params.copy(contrast = it)) }
    )

    LabeledAdjustSlider(
        icon = Icons.Rounded.Palette,
        label = stringResource(R.string.preview_saturation),
        value = params.saturation,
        valueRange = 0f..2f,
        displayText = "${(params.saturation * 100).roundToInt()}%",
        onReset = { onUpdateParams(params.copy(saturation = 1f)) },
        onValueChange = { onUpdateParams(params.copy(saturation = it)) }
    )

    LabeledAdjustSlider(
        icon = Icons.Rounded.NightsStay,
        label = stringResource(R.string.preview_dim),
        value = params.dimOverlay,
        valueRange = 0f..0.6f,
        displayText = "${(params.dimOverlay * 100).roundToInt()}%",
        onReset = { onUpdateParams(params.copy(dimOverlay = 0f)) },
        onValueChange = { onUpdateParams(params.copy(dimOverlay = it)) }
    )

    LabeledAdjustSlider(
        icon = Icons.Rounded.BlurOn,
        label = stringResource(R.string.preview_blur),
        value = params.blurAmount,
        valueRange = 0f..24f,
        displayText = "${params.blurAmount.roundToInt()}",
        onReset = { onUpdateParams(params.copy(blurAmount = 0f)) },
        onValueChange = { onUpdateParams(params.copy(blurAmount = it)) }
    )
}

@Composable
private fun LabeledAdjustSlider(
    icon: ImageVector,
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    displayText: String,
    onReset: () -> Unit,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier
                .width(74.dp)
                .clickable(onClick = onReset)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = displayText,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Composable
private fun ActionToggleChip(
    icon: ImageVector,
    label: String,
    testTag: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
        label = { Text(label, maxLines = 1) },
        colors = selectedPrimaryChipColors(),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun selectedPrimaryChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
)

@Composable
private fun filterDisplayLabel(filter: WallpaperFilter): String {
    return when (filter) {
        WallpaperFilter.ORIGINAL -> stringResource(R.string.preview_filter_normal)
        WallpaperFilter.VIVID -> stringResource(R.string.preview_filter_vivid)
        WallpaperFilter.WARM -> stringResource(R.string.preview_filter_warm)
        WallpaperFilter.COOL -> stringResource(R.string.preview_filter_cool)
        WallpaperFilter.NOIR -> stringResource(R.string.preview_filter_noir)
    }
}
