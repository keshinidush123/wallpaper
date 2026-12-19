package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WallpaperDao {
    @Query("SELECT * FROM saved_wallpapers ORDER BY createdAt DESC")
    fun observeSavedWallpapers(): Flow<List<SavedWallpaperEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedWallpaper(entity: SavedWallpaperEntity)

    @Query("DELETE FROM saved_wallpapers WHERE id = :id")
    suspend fun deleteSavedWallpaper(id: String)

    @Query("SELECT * FROM favorite_wallpapers ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteWallpaperEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_wallpapers WHERE wallpaperId = :wallpaperId)")
    suspend fun isFavorite(wallpaperId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteWallpaperEntity)

    @Query("DELETE FROM favorite_wallpapers WHERE wallpaperId = :wallpaperId")
    suspend fun removeFavorite(wallpaperId: String)
}
