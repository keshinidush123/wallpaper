package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedWallpaperEntity::class, FavoriteWallpaperEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WallCraftDatabase : RoomDatabase() {
    abstract fun wallpaperDao(): WallpaperDao

    companion object {
        @Volatile
        private var INSTANCE: WallCraftDatabase? = null

        fun getInstance(context: Context): WallCraftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WallCraftDatabase::class.java,
                    "wallcraft_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
