package com.example.data

import androidx.annotation.DrawableRes

enum class WallpaperCategory {
    ALL,
    BHAKTI,
    WARRIORS,
    DAYRO,
    LION,
    EAGLE,
    KATHIYAWADI,
    QUOTES,
    CURATED,
    ABSTRACT,
    MINIMAL,
    NATURE,
    GRADIENTS
}

enum class WallpaperSourceType {
    DRAWABLE,
    PROCEDURAL,
    LOCAL_FILE
}

enum class ProceduralStyle {
    CORAL_SILK,
    AURORA_MESH,
    TOPOGRAPHIC_GOLD,
    OCEAN_HORIZON,
    SUNSET_ARCH,
    COSMIC_DUST,
    GRID_RETRO,
    PASTEL_CLOUD
}

enum class WallpaperFilter {
    ORIGINAL,
    VIVID,
    WARM,
    COOL,
    NOIR
}

enum class WallpaperFitMode {
    FILL,
    FIT
}

enum class WallpaperBackdrop {
    BLACK,
    BLURRED,
    COLOR_MATCH
}

enum class WallpaperTarget {
    HOME,
    LOCK,
    BOTH
}

enum class StudioMode {
    GRADIENT,
    PATTERN,
    SOLID
}

enum class StudioPattern {
    WAVES,
    CIRCLES,
    GRID,
    STARS,
    DIAGONAL
}

data class StudioConfig(
    val mode: StudioMode = StudioMode.GRADIENT,
    val primaryColor: Long = 0xFF1A1F3C,
    val secondaryColor: Long = 0xFFFF7A59,
    val accentColor: Long = 0xFFF6B951,
    val pattern: StudioPattern = StudioPattern.WAVES,
    val quoteText: String = "",
    val textColor: Long = 0xFFFFFFFF,
    val textSizeSp: Float = 32f,
    val gradientAngleDeg: Float = 135f
)

data class WallpaperItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: WallpaperCategory,
    val sourceType: WallpaperSourceType,
    @DrawableRes val drawableRes: Int? = null,
    val proceduralStyle: ProceduralStyle? = null,
    val localFilePath: String? = null,
    val isUserCreated: Boolean = false,
    val isCustomStudio: Boolean = false,
    val isFavorite: Boolean = false,
    val createdAt: Long = 0L
)
