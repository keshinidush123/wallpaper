package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.StudioConfig
import com.example.data.WallpaperCategory
import com.example.data.WallpaperItem
import com.example.data.WallpaperRepository
import com.example.data.WallpaperTarget
import com.example.data.local.WallCraftDatabase
import com.example.engine.CropAndAdjustParams
import com.example.engine.WallpaperEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WallCraftViewModel(application: Application) : AndroidViewModel(application) {

    private val database = WallCraftDatabase.getInstance(application)
    private val repository = WallpaperRepository(application, database.wallpaperDao())

    private val _selectedCategory = MutableStateFlow(WallpaperCategory.ALL)
    val selectedCategory: StateFlow<WallpaperCategory> = _selectedCategory.asStateFlow()

    private val _studioConfig = MutableStateFlow(StudioConfig())
    val studioConfig: StateFlow<StudioConfig> = _studioConfig.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val allWallpapers: StateFlow<List<WallpaperItem>> = repository.allWallpapers
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredExploreWallpapers: StateFlow<List<WallpaperItem>> = combine(
        allWallpapers,
        selectedCategory
    ) { items, category ->
        if (category == WallpaperCategory.ALL) {
            items
        } else {
            items.filter { it.category == category }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val userWallpapers: StateFlow<List<WallpaperItem>> = allWallpapers
        .map { list -> list.filter { it.isUserCreated } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val favoriteWallpapers: StateFlow<List<WallpaperItem>> = allWallpapers
        .map { list -> list.filter { it.isFavorite } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun selectCategory(category: WallpaperCategory) {
        _selectedCategory.value = category
    }

    fun updateStudioConfig(transform: (StudioConfig) -> StudioConfig) {
        _studioConfig.value = transform(_studioConfig.value)
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun findWallpaperById(id: String): WallpaperItem? {
        return allWallpapers.value.firstOrNull { it.id == id }
    }

    fun toggleFavorite(wallpaperId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(wallpaperId)
        }
    }

    fun deleteUserWallpaper(item: WallpaperItem) {
        viewModelScope.launch {
            repository.deleteLocalWallpaper(item)
        }
    }

    fun importGalleryPhoto(uri: Uri, onImported: (WallpaperItem) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importGalleryPhoto(uri)
            _isBusy.value = false
            result.onSuccess { item ->
                _snackbarMessage.value = getApplication<Application>().getString(R.string.wallpaper_imported_toast)
                onImported(item)
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to import photo"
            }
        }
    }

    fun saveStudioWallpaper(openAfterSave: Boolean, onSaved: (WallpaperItem) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createStudioWallpaper(_studioConfig.value)
            _isBusy.value = false
            result.onSuccess { item ->
                _snackbarMessage.value = getApplication<Application>().getString(R.string.wallpaper_created_toast)
                if (openAfterSave) {
                    onSaved(item)
                }
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not save custom wallpaper"
            }
        }
    }

    fun applyWallpaper(
        item: WallpaperItem,
        params: CropAndAdjustParams,
        target: WallpaperTarget
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val ctx = getApplication<Application>()
            val result = WallpaperEngine.applyWallpaper(ctx, item, params, target)
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.value = when (target) {
                    WallpaperTarget.HOME -> ctx.getString(R.string.preview_applied_home)
                    WallpaperTarget.LOCK -> ctx.getString(R.string.preview_applied_lock)
                    WallpaperTarget.BOTH -> ctx.getString(R.string.preview_applied_both)
                }
            }.onFailure {
                _snackbarMessage.value = ctx.getString(R.string.preview_error_apply)
            }
        }
    }

    fun saveWallpaperToPhotos(item: WallpaperItem, params: CropAndAdjustParams) {
        viewModelScope.launch {
            _isBusy.value = true
            val ctx = getApplication<Application>()
            val result = WallpaperEngine.saveToDevicePhotos(ctx, item, params)
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.value = ctx.getString(R.string.preview_saved_gallery)
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not save to Photos"
            }
        }
    }
}
