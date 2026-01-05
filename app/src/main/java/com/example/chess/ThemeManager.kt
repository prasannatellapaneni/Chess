package com.example.chess

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.ContextCompat

object ThemeManager {

    // Theme constants
    const val THEME_CLASSIC = "classic"
    const val THEME_GREEN = "green"
    const val THEME_BLUE = "blue"
    const val THEME_PURPLE = "purple"

    // Preference constants
    private const val PREF_NAME = "chess_preferences"
    private const val KEY_THEME = "selected_theme"
    private const val DEFAULT_THEME = THEME_CLASSIC

    // Save selected theme
    fun saveTheme(context: Context, theme: String) {
        getPreferences(context).edit().putString(KEY_THEME, theme).apply()
    }

    // Get saved theme
    fun getSavedTheme(context: Context): String {
        return getPreferences(context).getString(KEY_THEME, DEFAULT_THEME) ?: DEFAULT_THEME
    }

    // Get theme display name
    fun getThemeName(context: Context, theme: String): String {
        return when (theme) {
            THEME_CLASSIC -> context.getString(R.string.theme_classic)
            THEME_GREEN -> context.getString(R.string.theme_green)
            THEME_BLUE -> context.getString(R.string.theme_blue)
            THEME_PURPLE -> context.getString(R.string.theme_purple)
            else -> context.getString(R.string.theme_classic)
        }
    }

    // Get theme colors - returns actual Color integers
    fun getThemeColors(context: Context, theme: String): Pair<Int, Int> {
        val (lightColorRes, darkColorRes) = when (theme) {
            THEME_CLASSIC -> Pair(R.color.light_square_classic, R.color.dark_square_classic)
            THEME_GREEN -> Pair(R.color.light_square_green, R.color.dark_square_green)
            THEME_BLUE -> Pair(R.color.light_square_blue, R.color.dark_square_blue)
            THEME_PURPLE -> Pair(R.color.light_square_purple, R.color.dark_square_purple)
            else -> Pair(R.color.light_square_classic, R.color.dark_square_classic)
        }

        return Pair(
            ContextCompat.getColor(context, lightColorRes),
            ContextCompat.getColor(context, darkColorRes)
        )
    }

    // Get current theme colors
    fun getCurrentThemeColors(context: Context): Pair<Int, Int> {
        return getThemeColors(context, getSavedTheme(context))
    }

    // Get theme style resource
    fun getThemeStyle(theme: String): Int {
        return when (theme) {
            THEME_CLASSIC -> R.style.Theme_ChessApp
            THEME_GREEN -> R.style.Theme_ChessApp_Green
            THEME_BLUE -> R.style.Theme_ChessApp_Blue
            THEME_PURPLE -> R.style.Theme_ChessApp_Purple
            else -> R.style.Theme_ChessApp
        }
    }

    // Apply theme to activity
    fun applyTheme(context: Context) {
        val theme = getSavedTheme(context)
        context.setTheme(getThemeStyle(theme))
    }

    // Get all available themes
    fun getAvailableThemes(): List<String> {
        return listOf(THEME_CLASSIC, THEME_GREEN, THEME_BLUE, THEME_PURPLE)
    }

    // Get all themes with display names
    fun getThemesWithNames(context: Context): List<Pair<String, String>> {
        return getAvailableThemes().map { themeId ->
            Pair(themeId, getThemeName(context, themeId))
        }
    }

    // Get current theme name
    fun getCurrentThemeName(context: Context): String {
        return getThemeName(context, getSavedTheme(context))
    }

    // Private helper
    private fun getPreferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }
}