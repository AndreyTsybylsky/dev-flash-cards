package com.example.data.settings

import android.content.Context
import android.content.SharedPreferences

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("devdeck_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_TEMPERATURE = "temperature"
        private const val KEY_MAX_TOKENS = "max_tokens"
        private const val KEY_THEME = "ui_theme"
        private const val KEY_ACTIVE_DECK = "active_deck_name"
    }

    var geminiApiKey: String
        get() = prefs.getString(KEY_GEMINI_API_KEY, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_GEMINI_API_KEY, value).apply()
        }

    var geminiModel: String
        get() = prefs.getString(KEY_GEMINI_MODEL, "gemini-3.5-flash") ?: "gemini-3.5-flash"
        set(value) {
            prefs.edit().putString(KEY_GEMINI_MODEL, value).apply()
        }

    var temperature: Float
        get() = prefs.getFloat(KEY_TEMPERATURE, 0.7f)
        set(value) {
            prefs.edit().putFloat(KEY_TEMPERATURE, value).apply()
        }

    var maxTokens: Int
        get() = prefs.getInt(KEY_MAX_TOKENS, 1024)
        set(value) {
            prefs.edit().putInt(KEY_MAX_TOKENS, value).apply()
        }

    var uiTheme: String
        get() = prefs.getString(KEY_THEME, "DARK") ?: "DARK" // DARK by default (Nord)
        set(value) {
            prefs.edit().putString(KEY_THEME, value).apply()
        }

    var activeDeckName: String?
        get() = prefs.getString(KEY_ACTIVE_DECK, null)
        set(value) {
            prefs.edit().putString(KEY_ACTIVE_DECK, value).apply()
        }
}
