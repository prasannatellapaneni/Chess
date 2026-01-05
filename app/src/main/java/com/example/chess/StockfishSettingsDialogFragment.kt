package com.example.chess

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.DialogFragment

class StockfishSettingsDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())

        val inflater = LayoutInflater.from(requireContext())
        val view = inflater.inflate(R.layout.dialog_stockfish_settings, null)

        // Initialize views
        val switchVsComputer = view.findViewById<SwitchCompat>(R.id.switchVsComputer)
        val radioComputerSide = view.findViewById<RadioGroup>(R.id.radioComputerSide)
        val radioDifficulty = view.findViewById<RadioGroup>(R.id.radioDifficulty)
        val textEngineStatus = view.findViewById<TextView>(R.id.textEngineStatus)

        // Get activity
        val activity = requireActivity() as MainActivity

        // Set current values
        val board = activity.chessView.getBoard()
        val stockfishEngine = activity.stockfishEngine

        switchVsComputer.isChecked = board.vsComputer

        if (board.computerPlayer == Player.WHITE) {
            radioComputerSide.check(R.id.radioComputerWhite)
        } else {
            radioComputerSide.check(R.id.radioComputerBlack)
        }

        // Set difficulty - FIXED: Use StockfishEngine.Difficulty enum values
        val currentDifficulty = stockfishEngine?.getCurrentDifficulty()
        when (currentDifficulty) {
            StockfishEngine.Difficulty.EASY -> radioDifficulty.check(R.id.radioDifficultyEasy)
            StockfishEngine.Difficulty.MEDIUM -> radioDifficulty.check(R.id.radioDifficultyMedium)
            StockfishEngine.Difficulty.HARD -> radioDifficulty.check(R.id.radioDifficultyHard)
            else -> radioDifficulty.check(R.id.radioDifficultyMedium)
        }

        // Engine status
        textEngineStatus.text = if (stockfishEngine?.isReady() == true) {
            "Engine Status: Ready"
        } else {
            "Engine Status: Simple AI"
        }

        // Enable/disable settings
        updateComputerSettings(switchVsComputer.isChecked, radioComputerSide, radioDifficulty)

        switchVsComputer.setOnCheckedChangeListener { _, isChecked ->
            updateComputerSettings(isChecked, radioComputerSide, radioDifficulty)
        }

        builder.setView(view)
            .setTitle("Chess Engine Settings")
            .setPositiveButton("Apply") { _, _ ->
                applySettings(switchVsComputer, radioComputerSide, radioDifficulty, activity)
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Get Hint") { _, _ ->
                activity.getMoveHint()
            }

        return builder.create()
    }

    private fun updateComputerSettings(
        enabled: Boolean,
        radioComputerSide: RadioGroup,
        radioDifficulty: RadioGroup
    ) {
        val alpha = if (enabled) 1.0f else 0.5f

        // Update radio buttons
        for (i in 0 until radioComputerSide.childCount) {
            val child = radioComputerSide.getChildAt(i)
            child.isEnabled = enabled
            child.alpha = alpha
        }

        for (i in 0 until radioDifficulty.childCount) {
            val child = radioDifficulty.getChildAt(i)
            child.isEnabled = enabled
            child.alpha = alpha
        }
    }

    private fun applySettings(
        switchVsComputer: SwitchCompat,
        radioComputerSide: RadioGroup,
        radioDifficulty: RadioGroup,
        activity: MainActivity
    ) {
        val board = activity.chessView.getBoard()
        val stockfishEngine = activity.stockfishEngine

        // Update vs computer
        board.vsComputer = switchVsComputer.isChecked

        // Update computer side
        board.computerPlayer = when (radioComputerSide.checkedRadioButtonId) {
            R.id.radioComputerWhite -> Player.WHITE
            else -> Player.BLACK
        }

        // Update difficulty - FIXED: Direct enum reference
        val difficulty = when (radioDifficulty.checkedRadioButtonId) {
            R.id.radioDifficultyEasy -> StockfishEngine.Difficulty.EASY
            R.id.radioDifficultyHard -> StockfishEngine.Difficulty.HARD
            else -> StockfishEngine.Difficulty.MEDIUM
        }

        stockfishEngine?.setDifficulty(difficulty)

        // Show message
        val message = if (board.vsComputer) {
            "Playing vs Computer (${difficulty})"
        } else {
            "Playing vs Human"
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()

        // If computer should move first
        if (board.vsComputer && board.currentPlayer == board.computerPlayer && !board.gameOver) {
            activity.makeComputerMove()
        }
    }
}