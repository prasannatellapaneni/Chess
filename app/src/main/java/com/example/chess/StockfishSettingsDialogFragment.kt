package com.example.chess

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

class StockfishSettingsDialogFragment : DialogFragment() {

    private lateinit var switchVsComputer: SwitchCompat
    private lateinit var radioComputerSide: RadioGroup
    private lateinit var radioDifficulty: RadioGroup
    private lateinit var textEngineStatus: TextView

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())

        val inflater = LayoutInflater.from(requireContext())
        val view = inflater.inflate(R.layout.dialog_stockfish_settings, null)

        // Initialize views
        switchVsComputer = view.findViewById(R.id.switchVsComputer)
        radioComputerSide = view.findViewById(R.id.radioComputerSide)
        radioDifficulty = view.findViewById(R.id.radioDifficulty)
        textEngineStatus = view.findViewById(R.id.textEngineStatus)

        // Set current values
        val chessView = (requireActivity() as MainActivity).chessView
        val board = chessView.getBoard()

        switchVsComputer.isChecked = board.vsComputer
        if (board.computerPlayer == Player.WHITE) {
            radioComputerSide.check(R.id.radioComputerWhite)
        } else {
            radioComputerSide.check(R.id.radioComputerBlack)
        }

        // Set difficulty
        val currentDifficulty = (requireActivity() as MainActivity).stockfishEngine?.getCurrentDifficulty()
        when (currentDifficulty) {
            StockfishEngine.Difficulty.EASY -> radioDifficulty.check(R.id.radioDifficultyEasy)
            StockfishEngine.Difficulty.MEDIUM -> radioDifficulty.check(R.id.radioDifficultyMedium)
            StockfishEngine.Difficulty.HARD -> radioDifficulty.check(R.id.radioDifficultyHard)
            else -> radioDifficulty.check(R.id.radioDifficultyMedium)
        }

        // Update engine status
        val engineStatus = if ((requireActivity() as MainActivity).stockfishEngine?.isReady() == true) {
            "Engine Status: Ready"
        } else {
            "Engine Status: Not Available"
        }
        textEngineStatus.text = engineStatus

        // Enable/disable computer settings based on toggle
        updateComputerSettingsEnabled(switchVsComputer.isChecked)

        switchVsComputer.setOnCheckedChangeListener { _, isChecked ->
            updateComputerSettingsEnabled(isChecked)
        }

        builder.setView(view)
            .setTitle("Stockfish Engine")
            .setPositiveButton("Apply") { _, _ ->
                applySettings()
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Get Hint") { _, _ ->
                getMoveHint()
            }

        return builder.create()
    }

    private fun updateComputerSettingsEnabled(enabled: Boolean) {
        val alpha = if (enabled) 1.0f else 0.5f

        radioComputerSide.forEach { it.isEnabled = enabled; it.alpha = alpha }
        radioDifficulty.forEach { it.isEnabled = enabled; it.alpha = alpha }
    }

    private fun applySettings() {
        val chessView = (requireActivity() as MainActivity).chessView
        val board = chessView.getBoard()
        val stockfishEngine = (requireActivity() as MainActivity).stockfishEngine

        // Update vs computer toggle
        board.vsComputer = switchVsComputer.isChecked

        // Update computer side
        board.computerPlayer = when (radioComputerSide.checkedRadioButtonId) {
            R.id.radioComputerWhite -> Player.WHITE
            else -> Player.BLACK
        }

        // Update difficulty
        val difficulty = when (radioDifficulty.checkedRadioButtonId) {
            R.id.radioDifficultyEasy -> StockfishEngine.Difficulty.EASY
            R.id.radioDifficultyHard -> StockfishEngine.Difficulty.HARD
            else -> StockfishEngine.Difficulty.MEDIUM
        }

        stockfishEngine?.setDifficulty(difficulty)

        // If computer should move first
        if (board.vsComputer && board.currentPlayer == board.computerPlayer && !board.gameOver) {
            (requireActivity() as MainActivity).makeComputerMove()
        }

        // Show toast
        val message = if (board.vsComputer) {
            "Playing vs Computer (${difficulty})"
        } else {
            "Playing vs Human"
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    private fun getMoveHint() {
        val chessView = (requireActivity() as MainActivity).chessView
        val board = chessView.getBoard()
        val stockfishEngine = (requireActivity() as MainActivity).stockfishEngine

        if (stockfishEngine?.isReady() != true) {
            Toast.makeText(requireContext(), "Engine not ready", Toast.LENGTH_SHORT).show()
            return
        }

        // Get FEN position
        val fen = board.getFEN()

        // Get move suggestions
        val suggestions = stockfishEngine.getMoveSuggestions(fen, 3)

        if (suggestions.isNotEmpty()) {
            val suggestionText = suggestions.joinToString(", ") { it }
            Toast.makeText(
                requireContext(),
                "Top moves: $suggestionText",
                Toast.LENGTH_LONG
            ).show()

            // Highlight the best move on the board
            chessView.highlightSuggestedMove(suggestions[0])
        } else {
            Toast.makeText(requireContext(), "No suggestions available", Toast.LENGTH_SHORT).show()
        }
    }
}