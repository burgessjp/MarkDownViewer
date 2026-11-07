package com.peng.markdownviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.FontSize
import com.peng.markdownviewer.data.RenderMode
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.data.ThemePreferenceRepository
import com.peng.markdownviewer.ui.theme.ReadingTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ThemePreferenceRepository(application)

    val themeMode = repository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ThemeMode.SYSTEM
    )

    val fontSize = repository.fontSize.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FontSize.DEFAULT
    )

    val appFont = repository.appFont.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppFont.SERIF
    )

    val readingTheme = repository.readingTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReadingTheme.PAPER
    )

    val renderMode = repository.renderMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RenderMode.NATIVE
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setFontSize(size: FontSize) {
        viewModelScope.launch {
            repository.setFontSize(size)
        }
    }

    fun setAppFont(font: AppFont) {
        viewModelScope.launch {
            repository.setAppFont(font)
        }
    }

    fun setReadingTheme(theme: ReadingTheme) {
        viewModelScope.launch {
            repository.setReadingTheme(theme)
        }
    }

    fun setRenderMode(mode: RenderMode) {
        viewModelScope.launch {
            repository.setRenderMode(mode)
        }
    }
}
