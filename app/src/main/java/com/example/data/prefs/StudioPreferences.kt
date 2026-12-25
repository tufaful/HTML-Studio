package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentPreset
import com.example.data.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "html_studio_prefs")

data class StudioSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.OCEAN_BLUE,
    val glassTransparency: Float = 0.78f, // 0.50f..0.96f
    val editorFontSize: Int = 14, // 10..26 sp
    val tabSize: Int = 2, // 2, 4, 8
    val useTabs: Boolean = false,
    val wordWrap: Boolean = true,
    val showLineNumbers: Boolean = true,
    val autoSave: Boolean = true,
    val autoFormatOnSave: Boolean = false,
    val livePreviewAutoRefresh: Boolean = true,
    val previewDebounceMs: Int = 450,
    val allowExternalCdn: Boolean = true
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val GLASS_TRANSPARENCY = floatPreferencesKey("glass_transparency")
        val EDITOR_FONT_SIZE = intPreferencesKey("editor_font_size")
        val TAB_SIZE = intPreferencesKey("tab_size")
        val USE_TABS = booleanPreferencesKey("use_tabs")
        val WORD_WRAP = booleanPreferencesKey("word_wrap")
        val SHOW_LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val AUTO_FORMAT = booleanPreferencesKey("auto_format")
        val LIVE_PREVIEW_AUTO = booleanPreferencesKey("live_preview_auto")
        val PREVIEW_DEBOUNCE_MS = intPreferencesKey("preview_debounce_ms")
        val ALLOW_EXTERNAL_CDN = booleanPreferencesKey("allow_external_cdn")
    }

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            themeMode = runCatching {
                AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.DARK.name)
            }.getOrDefault(AppThemeMode.DARK),
            accentPreset = runCatching {
                AccentPreset.valueOf(prefs[Keys.ACCENT_PRESET] ?: AccentPreset.OCEAN_BLUE.name)
            }.getOrDefault(AccentPreset.OCEAN_BLUE),
            glassTransparency = (prefs[Keys.GLASS_TRANSPARENCY] ?: 0.78f).coerceIn(0.50f, 0.96f),
            editorFontSize = (prefs[Keys.EDITOR_FONT_SIZE] ?: 14).coerceIn(10, 26),
            tabSize = (prefs[Keys.TAB_SIZE] ?: 2).coerceIn(2, 8),
            useTabs = prefs[Keys.USE_TABS] ?: false,
            wordWrap = prefs[Keys.WORD_WRAP] ?: true,
            showLineNumbers = prefs[Keys.SHOW_LINE_NUMBERS] ?: true,
            autoSave = prefs[Keys.AUTO_SAVE] ?: true,
            autoFormatOnSave = prefs[Keys.AUTO_FORMAT] ?: false,
            livePreviewAutoRefresh = prefs[Keys.LIVE_PREVIEW_AUTO] ?: true,
            previewDebounceMs = (prefs[Keys.PREVIEW_DEBOUNCE_MS] ?: 450).coerceIn(200, 2000),
            allowExternalCdn = prefs[Keys.ALLOW_EXTERNAL_CDN] ?: true
        )
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.studioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateAccent(preset: AccentPreset) {
        context.studioDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun updateGlassTransparency(value: Float) {
        context.studioDataStore.edit { it[Keys.GLASS_TRANSPARENCY] = value.coerceIn(0.50f, 0.96f) }
    }

    suspend fun updateEditorFontSize(size: Int) {
        context.studioDataStore.edit { it[Keys.EDITOR_FONT_SIZE] = size.coerceIn(10, 26) }
    }

    suspend fun updateTabSize(size: Int) {
        context.studioDataStore.edit { it[Keys.TAB_SIZE] = size.coerceIn(2, 8) }
    }

    suspend fun updateUseTabs(value: Boolean) {
        context.studioDataStore.edit { it[Keys.USE_TABS] = value }
    }

    suspend fun updateWordWrap(value: Boolean) {
        context.studioDataStore.edit { it[Keys.WORD_WRAP] = value }
    }

    suspend fun updateShowLineNumbers(value: Boolean) {
        context.studioDataStore.edit { it[Keys.SHOW_LINE_NUMBERS] = value }
    }

    suspend fun updateAutoSave(value: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_SAVE] = value }
    }

    suspend fun updateAutoFormatOnSave(value: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_FORMAT] = value }
    }

    suspend fun updateLivePreviewAutoRefresh(value: Boolean) {
        context.studioDataStore.edit { it[Keys.LIVE_PREVIEW_AUTO] = value }
    }

    suspend fun updatePreviewDebounce(ms: Int) {
        context.studioDataStore.edit { it[Keys.PREVIEW_DEBOUNCE_MS] = ms.coerceIn(200, 2000) }
    }

    suspend fun updateAllowExternalCdn(value: Boolean) {
        context.studioDataStore.edit { it[Keys.ALLOW_EXTERNAL_CDN] = value }
    }
}
