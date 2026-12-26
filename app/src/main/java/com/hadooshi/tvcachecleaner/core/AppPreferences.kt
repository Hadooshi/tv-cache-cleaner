package com.hadooshi.tvcachecleaner.core

import android.content.Context
import java.util.Locale

object AppPreferences {
    private const val PREFS_NAME = "tv_cache_cleaner_prefs"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_ACCENT = "accent_theme"

    fun loadLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LANGUAGE, null)
        return if (saved != null) {
            AppLanguage.fromCode(saved)
        } else {
            AppLanguage.fromCode(Locale.getDefault().language)
        }
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.code)
            .apply()
    }

    fun loadAccentTheme(context: Context): AccentTheme {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_ACCENT, null)
        return AccentTheme.entries.firstOrNull { it.name == saved } ?: AccentTheme.CYAN
    }

    fun saveAccentTheme(context: Context, theme: AccentTheme) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACCENT, theme.name)
            .apply()
    }
}
