package com.example.chess

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {

    // Theme constants
    const val THEME_CLASSIC = "classic"
    const val THEME_GREEN = "green"
    const val THEME_BLUE = "blue"
    const val THEME_PURPLE = "purple"

    private const val PREF_NAME = "chess_preferences"
    private const val KEY_THEME = "selected_theme"

    // Default theme
    private const val DEFAULT_THEME = THEME_CLASSIC

    // Theme resources mapping
    private val themeResources = mapOf(
        THEME_CLASSIC to R.style.Theme_ChessApp,
        THEME_GREEN to R.style.Theme_ChessApp_Green,
        THEME_BLUE to R.style.Theme_ChessApp_Blue,
        THEME_PURPLE to R.style.Theme_ChessApp_Purple,

    )

    // Board colors mapping
    val boardColors = mapOf(
        THEME_CLASSIC to Pair(R.color.light_square_classic, R.color.dark_square_classic),
        THEME_GREEN to Pair(R.color.light_square_green, R.color.dark_square_green),
        THEME_BLUE to Pair(R.color.light_square_blue, R.color.dark_square_blue),
        THEME_PURPLE to Pair(R.color.light_square_purple, R.color.dark_square_purple),

    )

    // Theme names for display
    val themeNames = mapOf(
        THEME_CLASSIC to "Classic Brown",
        THEME_GREEN to "Green",
        THEME_BLUE to "Blue",
        THEME_PURPLE to "Purple",

    )

    // Save selected theme
    fun saveTheme(context: Context, theme: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME, theme).apply()
    }

    // Get saved theme
    fun getSavedTheme(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_THEME, DEFAULT_THEME) ?: DEFAULT_THEME
    }

    // Get theme resource ID
    fun getThemeResource(theme: String): Int {
        return themeResources[theme] ?: R.style.Theme_ChessApp
    }

    // Apply theme to activity
    fun applyTheme(context: Context) {
        val theme = getSavedTheme(context)
        val themeResId = getThemeResource(theme)
        context.setTheme(themeResId)
    }

    // Get all available themes
    fun getAvailableThemes(): List<String> {
        return listOf(THEME_CLASSIC, THEME_GREEN, THEME_BLUE, THEME_PURPLE)
    }
}