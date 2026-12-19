package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StudioConfig
import com.example.data.StudioMode
import com.example.data.StudioPattern
import com.example.engine.ProceduralWallpaperRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class StudioPalettePreset(
    val name: String,
    val primary: Long,
    val secondary: Long,
    val accent: Long
)

private val StudioPalettes = listOf(
    StudioPalettePreset("Coral Dusk", 0xFF191B2C, 0xFFFF7A59, 0xFFF6B951),
    StudioPalettePreset("Aurora Teal", 0xFF071A26, 0xFF0D9488, 0xFF5EEAD4),
    StudioPalettePreset("Royal Plum", 0xFF1A1033, 0xFF7C3AED, 0xFFF472B6),
    StudioPalettePreset("Terracotta", 0xFF3E1F1C, 0xFFD97757, 0xFFFDE68A),
    StudioPalettePreset("Midnight Gold", 0xFF0D0F14, 0xFF1E293B, 0xFFFBBF24),
    StudioPalettePreset("Ocean Breeze", 0xFF0F172A, 0xFF0284C7, 0xFF38BDF8),
    StudioPalettePreset("Forest Sage", 0xFF0D1F18, 0xFF2D6A4F, 0xFF95D5B2),
    StudioPalettePreset("Blush Mist", 0xFFFCE7F3, 0xFFFBCFE8, 0xFFDDD6FE)
)

private val SwatchColors = listOf(
    0xFF0D0F14, 0xFF1E293B, 0xFFFF7A59, 0xFFF6B951,
    0xFF4AD9C8, 0xFF6366F1, 0xFFEC4899, 0xFF10B981,
    0xFFF43F5E, 0xFFFAF8F5
)

@Composable
fun StudioScreen(
    config: StudioConfig,
    isBusy: Boolean,
    onUpdateConfig: ((StudioConfig) -> StudioConfig) -> Unit,
    onSaveOnly: () -> Unit,
    onSaveAndPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = config) {
        value = withContext(Dispatchers.Default) {
            ProceduralWallpaperRenderer.renderStudio(context, config, 420, 900).asImageBitmap()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    StudioPhonePreview(previewBitmap = previewBitmap, modifier = Modifier.widthIn(max = 280.dp))
                }
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StudioControlsContent(
                        config = config,
                        isBusy = isBusy,
                        onUpdateConfig = onUpdateConfig,
                        onSaveOnly = onSaveOnly,
                        onSaveAndPreview = onSaveAndPreview
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.studio_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    StudioPhonePreview(
                        previewBitmap = previewBitmap,
                        modifier = Modifier.width(176.dp)
                    )
                }

                StudioControlsContent(
                    config = config,
                    isBusy = isBusy,
                    onUpdateConfig = onUpdateConfig,
                    onSaveOnly = onSaveOnly,
                    onSaveAndPreview = onSaveAndPreview
                )
            }
        }
    }
}

@Composable
private fun StudioPhonePreview(
    previewBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.aspectRatio(0.48f),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = "Live custom wallpaper preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            // Subtle simulated status pill at top
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(width = 48.dp, height = 10.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
            )
        }
    }
}

@Composable
private fun StudioControlsContent(
    config: StudioConfig,
    isBusy: Boolean,
    onUpdateConfig: ((StudioConfig) -> StudioConfig) -> Unit,
    onSaveOnly: () -> Unit,
    onSaveAndPreview: () -> Unit
) {
    // Mode Switcher
    val modes = StudioMode.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = config.mode == mode,
                onClick = { onUpdateConfig { it.copy(mode = mode) } },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                modifier = Modifier.testTag("studio_mode_${mode.name.lowercase()}")
            ) {
                Text(
                    text = when (mode) {
                        StudioMode.GRADIENT -> stringResource(R.string.studio_mode_gradient)
                        StudioMode.PATTERN -> stringResource(R.string.studio_mode_pattern)
                        StudioMode.SOLID -> stringResource(R.string.studio_mode_solid)
                    },
                    maxLines = 1
                )
            }
        }
    }

    // Curated Palette Presets
    Text(
        text = "Color Palettes",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(StudioPalettes) { preset ->
            val selected = config.primaryColor == preset.primary &&
                config.secondaryColor == preset.secondary
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onUpdateConfig {
                            it.copy(
                                primaryColor = preset.primary,
                                secondaryColor = preset.secondary,
                                accentColor = preset.accent
                            )
                        }
                    }
                    .testTag("palette_${preset.name.lowercase().replace(" ", "_")}"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(preset.primary))
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(preset.secondary))
                    )
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }

    // Primary / Secondary Swatch Pickers
    ColorSwatchRow(
        label = if (config.mode == StudioMode.SOLID) "Canvas Color" else "Primary Shade",
        selectedColor = config.primaryColor,
        onSelectColor = { color -> onUpdateConfig { it.copy(primaryColor = color) } }
    )

    if (config.mode != StudioMode.SOLID) {
        ColorSwatchRow(
            label = "Secondary Glow",
            selectedColor = config.secondaryColor,
            onSelectColor = { color -> onUpdateConfig { it.copy(secondaryColor = color) } }
        )

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Gradient Angle", style = MaterialTheme.typography.labelLarge)
                Text("${config.gradientAngleDeg.toInt()}°", style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = config.gradientAngleDeg,
                onValueChange = { deg -> onUpdateConfig { it.copy(gradientAngleDeg = deg) } },
                valueRange = 0f..360f
            )
        }
    }

    // Pattern Options
    if (config.mode == StudioMode.PATTERN) {
        Text(
            text = "Pattern Style",
            style = MaterialTheme.typography.titleMedium
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioPattern.entries) { pattern ->
                FilterChip(
                    selected = config.pattern == pattern,
                    onClick = { onUpdateConfig { it.copy(pattern = pattern) } },
                    label = {
                        Text(pattern.name.lowercase().replaceFirstChar { it.uppercase() })
                    }
                )
            }
        }
    }

    // Custom Quote / Name Text Overlay
    OutlinedTextField(
        value = config.quoteText,
        onValueChange = { txt -> onUpdateConfig { it.copy(quoteText = txt) } },
        label = { Text(stringResource(R.string.studio_quote_label)) },
        placeholder = { Text(stringResource(R.string.studio_quote_hint)) },
        singleLine = false,
        maxLines = 3,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_quote_input")
    )

    if (config.quoteText.isNotBlank()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.studio_text_size), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0xFFFFFFFF, 0xFFF6B951, 0xFF10121A).forEach { col ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(col))
                            .border(
                                width = if (config.textColor == col) 2.5.dp else 1.dp,
                                color = if (config.textColor == col) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { onUpdateConfig { it.copy(textColor = col) } }
                    )
                }
            }
        }
        Slider(
            value = config.textSizeSp,
            onValueChange = { sz -> onUpdateConfig { it.copy(textSizeSp = sz) } },
            valueRange = 18f..56f
        )
    }

    // Action Buttons
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onSaveOnly,
            enabled = !isBusy,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("studio_save_button"),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.studio_save_only), maxLines = 1)
        }

        Button(
            onClick = onSaveAndPreview,
            enabled = !isBusy,
            modifier = Modifier
                .weight(1.2f)
                .height(52.dp)
                .testTag("studio_preview_set_button"),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.studio_save_and_preview), maxLines = 1)
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    selectedColor: Long,
    onSelectColor: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SwatchColors) { colorHex ->
                val isSelected = selectedColor == colorHex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(colorHex))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(colorHex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected color",
                            tint = if (colorHex == 0xFFFAF8F5) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
