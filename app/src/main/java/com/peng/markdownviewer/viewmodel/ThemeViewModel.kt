package com.peng.markdownviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.AccentSeed
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.FontSize
import com.peng.markdownviewer.data.LineSpacing
import com.peng.markdownviewer.data.RenderMode
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.data.ThemePreferenceRepository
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

    val accentSeed = repository.accentSeed.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AccentSeed.BLUE
    )

    val pureBlackDark = repository.pureBlackDark.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val floatingGlass = repository.floatingGlass.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val fontSize = repository.fontSize.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FontSize.DEFAULT
    )

    val appFont = repository.appFont.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppFont.SANS_SERIF
    )

    val lineSpacing = repository.lineSpacing.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LineSpacing.NORMAL
    )

    val keepScreenOn = repository.keepScreenOn.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val renderMode = repository.renderMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RenderMode.AUTO
    )

    val mermaidEnabled = repository.mermaidEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAccentSeed(seed: AccentSeed) {
        viewModelScope.launch { repository.setAccentSeed(seed) }
    }

    fun setPureBlackDark(enabled: Boolean) {
        viewModelScope.launch { repository.setPureBlackDark(enabled) }
    }

    fun setFloatingGlass(enabled: Boolean) {
        viewModelScope.launch { repository.setFloatingGlass(enabled) }
    }

    fun setFontSize(size: FontSize) {
        viewModelScope.launch { repository.setFontSize(size) }
    }

    fun setAppFont(font: AppFont) {
        viewModelScope.launch { repository.setAppFont(font) }
    }

    fun setLineSpacing(spacing: LineSpacing) {
        viewModelScope.launch { repository.setLineSpacing(spacing) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { repository.setKeepScreenOn(enabled) }
    }

    fun setRenderMode(mode: RenderMode) {
        viewModelScope.launch { repository.setRenderMode(mode) }
    }

    fun setMermaidEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setMermaidEnabled(enabled) }
    }
}
