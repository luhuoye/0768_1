package com.a0768_1.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferencesManager(private val context: Context) {

    companion object {
        val HISTORY_ENABLED = booleanPreferencesKey("history_enabled")
        val DEFAULT_EXPORT_DIR = stringPreferencesKey("default_export_dir")
        val PRIVATE_KEYWORD = stringPreferencesKey("private_keyword")
        val DEFAULT_RATIO_BOX = stringPreferencesKey("default_ratio_box") // JSON
        val CROP_GAP_PX = intPreferencesKey("crop_gap_px")
    }

    val historyEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[HISTORY_ENABLED] ?: true
    }

    val privateKeyword: Flow<String> = context.dataStore.data.map {
        it[PRIVATE_KEYWORD] ?: "搜索"
    }

    val defaultExportDir: Flow<String?> = context.dataStore.data.map {
        it[DEFAULT_EXPORT_DIR]
    }

    val defaultRatioBoxJson: Flow<String?> = context.dataStore.data.map {
        it[DEFAULT_RATIO_BOX]
    }

    val cropGapPx: Flow<Int> = context.dataStore.data.map {
        it[CROP_GAP_PX] ?: 0
    }

    suspend fun setHistoryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[HISTORY_ENABLED] = enabled }
    }

    suspend fun setPrivateKeyword(keyword: String) {
        context.dataStore.edit { it[PRIVATE_KEYWORD] = keyword.ifBlank { "搜索" } }
    }

    suspend fun setDefaultExportDir(path: String) {
        context.dataStore.edit { it[DEFAULT_EXPORT_DIR] = path }
    }

    suspend fun setDefaultRatioBox(json: String) {
        context.dataStore.edit { it[DEFAULT_RATIO_BOX] = json }
    }

    suspend fun setCropGapPx(gap: Int) {
        context.dataStore.edit { it[CROP_GAP_PX] = gap.coerceAtLeast(0) }
    }
}
