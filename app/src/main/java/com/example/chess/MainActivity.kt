package com.example.chess

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var chessView: ChessView
    private lateinit var resetButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply theme BEFORE setContentView
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        chessView = findViewById(R.id.chessView)
        resetButton = findViewById(R.id.resetButton)

        chessView.onMoveListener = {
            if (chessView.getBoard().gameOver) {
                Toast.makeText(
                    this,
                    "Game Over! ${if (chessView.getBoard().currentPlayer == Player.WHITE) "Black" else "White"} wins!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        resetButton.setOnClickListener {
            chessView.resetGame()
            Toast.makeText(this, "Game Reset! White's turn", Toast.LENGTH_SHORT).show()
        }

        // Update board colors based on theme
        updateBoardColors()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    private fun showThemeSelectionDialog() {
        val dialog = ThemeSelectionDialogFragment()
        dialog.show(supportFragmentManager, "ThemeSelectionDialog")
    }

    private fun updateBoardColors() {
        val currentTheme = ThemeManager.getSavedTheme(this)
        val colors = ThemeManager.boardColors[currentTheme]
        colors?.let { (lightColorRes, darkColorRes) ->
            chessView.setBoardColors(
                getColor(lightColorRes),
                getColor(darkColorRes)
            )
        }
    }

    fun restartWithTheme() {
        // Recreate activity to apply new theme
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    // Add menu item click handler for sound toggle
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_change_theme -> {
                showThemeSelectionDialog()
                true
            }
            R.id.action_sound_toggle -> {
                // Toggle sound
                val chessView = findViewById<ChessView>(R.id.chessView)
                // We need to expose sound manager from ChessView
                // For now, we'll handle this differently
                toggleSound(item)
                true
            }
            R.id.action_reset_game -> {
                chessView.resetGame()
                Toast.makeText(this, "Game Reset!", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_animation_fast -> {
                chessView.setAnimationSpeed(2.0f)
                Toast.makeText(this, "Fast Animation", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_animation_normal -> {
                chessView.setAnimationSpeed(1.0f)
                Toast.makeText(this, "Normal Animation", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_animation_slow -> {
                chessView.setAnimationSpeed(0.5f)
                Toast.makeText(this, "Slow Animation", Toast.LENGTH_SHORT).show()
                true
            }
            else -> super.onOptionsItemSelected(item)
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun toggleSound(menuItem: MenuItem) {
        // We'll implement this after adding sound manager access
        val isChecked = !menuItem.isChecked
        menuItem.isChecked = isChecked
        menuItem.title = if (isChecked) "Sound: On" else "Sound: Off"

        // Save sound preference
        val prefs = getSharedPreferences("chess_preferences", MODE_PRIVATE)
        prefs.edit().putBoolean("sound_enabled", isChecked).apply()

        // Apply to chess view
        chessView.setSoundEnabled(isChecked)
    }

}