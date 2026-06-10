package com.imgcleaner.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("imgcleaner_settings", Context.MODE_PRIVATE)

    private val _swipeThreshold = MutableStateFlow(prefs.getFloat("swipe_threshold", 0.20f))
    val swipeThreshold: StateFlow<Float> = _swipeThreshold.asStateFlow()

    private val _excludedAlbumIds = MutableStateFlow(
        prefs.getStringSet("excluded_albums", emptySet())!!.map { it.toLong() }.toSet()
    )
    val excludedAlbumIds: StateFlow<Set<Long>> = _excludedAlbumIds.asStateFlow()

    fun setSwipeThreshold(value: Float) {
        val clamped = value.coerceIn(0.10f, 0.40f)
        prefs.edit().putFloat("swipe_threshold", clamped).apply()
        _swipeThreshold.value = clamped
    }

    fun setExcludedAlbums(ids: Set<Long>) {
        prefs.edit().putStringSet("excluded_albums", ids.map { it.toString() }.toSet()).apply()
        _excludedAlbumIds.value = ids
    }

    fun toggleAlbum(id: Long) {
        val current = _excludedAlbumIds.value.toMutableSet()
        if (id in current) current.remove(id) else current.add(id)
        setExcludedAlbums(current)
    }
}
