package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_wallpapers")
data class SavedWallpaperEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val filePath: String,
    val isCustomStudio: Boolean,
    val createdAt: Long
)

@Entity(tableName = "favorite_wallpapers")
data class FavoriteWallpaperEntity(
    @PrimaryKey val wallpaperId: String,
    val addedAt: Long
)
