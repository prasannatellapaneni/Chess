package com.example.chess

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {

    // Changed from private to internal for dialog access
    internal lateinit var chessView: ChessView
    private lateinit var resetButton: Button

    // Changed from private to internal
    internal var stockfishEngine: StockfishEngine? = null
    private val coroutineScope = CoroutineScope(Dispatchers.Main + Job())

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        chessView = findViewById(R.id.chessView)
        resetButton = findViewById(R.id.resetButton)

        // Initialize Stockfish engine
        stockfishEngine = StockfishEngine(this, chessView.getBoard())

        // Check engine status
        coroutineScope.launch {
            delay(2000)
            val status = if (stockfishEngine?.isReady() == true) {
                "Chess Engine Ready"
            } else {
                "Using Fallback Engine"
            }
            Log.d("ChessApp", status)
        }

        chessView.onMoveListener = {
            if (chessView.getBoard().gameOver) {
                val winner = if (chessView.getBoard().currentPlayer == Player.WHITE)
                    getString(R.string.black_wins)
                else
                    getString(R.string.white_wins)

                Toast.makeText(
                    this,
                    "${getString(R.string.game_over)} $winner",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                // Check if it's computer's turn
                if (chessView.getBoard().vsComputer &&
                    chessView.getBoard().currentPlayer == chessView.getBoard().computerPlayer &&
                    !chessView.getBoard().gameOver) {

                    coroutineScope.launch {
                        delay(500)
                        makeComputerMove()
                    }
                }
            }
        }

        resetButton.text = getString(R.string.reset_game)
        resetButton.setOnClickListener {
            chessView.resetGame()
            Toast.makeText(this, R.string.game_reset, Toast.LENGTH_SHORT).show()
        }

        updateBoardColors()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_change_theme -> {
                showThemeSelectionDialog()
                true
            }
            R.id.action_stockfish_settings -> {
                showStockfishSettingsDialog()
                true
            }
            R.id.action_get_hint -> {
                getMoveHint()
                true
            }
            R.id.action_sound_toggle -> {
                toggleSound(item)
                true
            }
            R.id.action_animation_fast -> {
                chessView.setAnimationSpeed(2.0f)
                Toast.makeText(this, R.string.animation_fast, Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_animation_normal -> {
                chessView.setAnimationSpeed(1.0f)
                Toast.makeText(this, R.string.animation_normal, Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_animation_slow -> {
                chessView.setAnimationSpeed(0.5f)
                Toast.makeText(this, R.string.animation_slow, Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_reset_game -> {
                chessView.resetGame()
                Toast.makeText(this, R.string.game_reset, Toast.LENGTH_SHORT).show()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    fun makeComputerMove() {
        val board = chessView.getBoard()

        if (!board.vsComputer || board.computerPlayer != board.currentPlayer || board.gameOver) {
            return
        }

        // Show thinking indicator
        board.computerThinking = true
        chessView.invalidate()

        coroutineScope.launch(Dispatchers.IO) {
            try {
                var computerMove: String? = null

                // Try Stockfish first
                if (stockfishEngine?.isReady() == true) {
                    val fen = board.getFEN()
                    computerMove = stockfishEngine?.getBestMove(fen)
                }

                // Fallback to simple AI
                if (computerMove == null) {
                    computerMove = board.getSimpleAIMove()
                }

                withContext(Dispatchers.Main) {
                    board.computerThinking = false

                    if (computerMove != null && board.makeComputerMove(computerMove)) {
                        chessView.onMoveListener?.invoke()
                        chessView.invalidate()
                        chessView.playMoveSound()
                    } else {
                        chessView.invalidate()
                        Toast.makeText(this@MainActivity, "Computer move failed", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    board.computerThinking = false
                    chessView.invalidate()
                    Toast.makeText(this@MainActivity, "Computer move error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showStockfishSettingsDialog() {
        val dialog = StockfishSettingsDialogFragment()
        dialog.show(supportFragmentManager, "StockfishSettingsDialog")
    }

    internal fun getMoveHint() {
        val board = chessView.getBoard()

        coroutineScope.launch(Dispatchers.IO) {
            try {
                val fen = board.getFEN()
                val suggestions = stockfishEngine?.getMoveSuggestions(fen, 3)

                withContext(Dispatchers.Main) {
                    if (suggestions != null && suggestions.isNotEmpty()) {
                        val suggestionText = suggestions.joinToString(", ") { it }
                        Toast.makeText(
                            this@MainActivity,
                            "Top moves: $suggestionText",
                            Toast.LENGTH_LONG
                        ).show()
                        chessView.highlightSuggestedMove(suggestions[0])
                    } else {
                        Toast.makeText(this@MainActivity, "No suggestions available", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Hint error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showThemeSelectionDialog() {
        val dialog = ThemeSelectionDialogFragment()
        dialog.show(supportFragmentManager, "ThemeSelectionDialog")
    }

    private fun updateBoardColors() {
        val (lightColor, darkColor) = ThemeManager.getCurrentThemeColors(this)
        chessView.setBoardColors(lightColor, darkColor)
    }

    private fun toggleSound(menuItem: MenuItem) {
        val isChecked = !menuItem.isChecked
        menuItem.isChecked = isChecked
        menuItem.title = if (isChecked)
            getString(R.string.menu_sound_on)
        else
            getString(R.string.menu_sound_off)

        val prefs = getSharedPreferences("chess_preferences", MODE_PRIVATE)
        prefs.edit().putBoolean("sound_enabled", isChecked).apply()
        chessView.setSoundEnabled(isChecked)
    }

    fun restartWithTheme() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        stockfishEngine?.shutdown()
        coroutineScope.cancel()
    }
}
