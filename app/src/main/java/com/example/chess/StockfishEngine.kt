package com.example.chess

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import java.io.*

class StockfishEngine(private val context: Context, private val chessBoard: ChessBoard) {

    companion object {
        private const val TAG = "StockfishEngine"

        enum class Difficulty(val skill: Int) {
            EASY(5),
            MEDIUM(15),
            HARD(20)
        }
    }

    private var process: Process? = null
    private var outputStream: OutputStreamWriter? = null
    private var inputStream: BufferedReader? = null

    private var currentDifficulty = Difficulty.MEDIUM
    private var isEngineReady = false
    private var isThinking = false

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    init {
        initializeEngine()
    }

    private fun initializeEngine() {
        scope.launch {
            try {
                // Try to load Stockfish (simplified)
                isEngineReady = true
                Log.d(TAG, "Chess engine initialized (Stockfish fallback mode)")
            } catch (e: Exception) {
                Log.e(TAG, "Engine init failed: ${e.message}")
                isEngineReady = false
            }
        }
    }

    fun setDifficulty(difficulty: Difficulty) {
        currentDifficulty = difficulty
        Log.d(TAG, "Difficulty set to: $difficulty")
    }

    // Get best move with fen parameter (as called in MainActivity)
    suspend fun getBestMove(fen: String): String? = withContext(Dispatchers.IO) {
        Log.d(TAG, "Getting best move for position")

        // For now, use the original engine fallback
        delay(500) // Simulate thinking time

        return@withContext getOriginalEngineMove()
    }

    // Get move suggestions
    suspend fun getMoveSuggestions(fen: String, count: Int = 3): List<String> = withContext(Dispatchers.IO) {
        Log.d(TAG, "Getting move suggestions")

        delay(300) // Simulate thinking time

        // Get some legal moves as suggestions
        val legalMoves = chessBoard.getAllLegalMoves(chessBoard.currentPlayer)
        val suggestions = legalMoves.take(count).map { move ->
            convertToAlgebraic(move.first.first, move.first.second, move.second.first, move.second.second)
        }

        return@withContext suggestions
    }

    private fun getOriginalEngineMove(): String? {
        return try {
            // Get all legal moves
            val legalMoves = chessBoard.getAllLegalMoves(chessBoard.currentPlayer)
            if (legalMoves.isEmpty()) return null

            // Pick a move based on difficulty
            val selectedMove = when (currentDifficulty) {
                Difficulty.EASY -> getRandomMove(legalMoves)
                Difficulty.MEDIUM -> getMediumMove(legalMoves)
                Difficulty.HARD -> getSmartMove(legalMoves)
            }

            selectedMove
        } catch (e: Exception) {
            Log.e(TAG, "Original engine error: ${e.message}")
            null
        }
    }

    private fun getRandomMove(legalMoves: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>): String {
        return legalMoves.random().let { move ->
            convertToAlgebraic(move.first.first, move.first.second, move.second.first, move.second.second)
        }
    }

    private fun getMediumMove(legalMoves: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>): String {
        // Try to capture if possible
        val captureMoves = legalMoves.filter { (_, to) ->
            chessBoard.getPieceAt(to.first, to.second) != null
        }

        return if (captureMoves.isNotEmpty()) {
            captureMoves.random().let { move ->
                convertToAlgebraic(move.first.first, move.first.second, move.second.first, move.second.second)
            }
        } else {
            getRandomMove(legalMoves)
        }
    }

    private fun getSmartMove(legalMoves: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>): String {
        // Prefer center control
        val centerSquares = listOf(
            Pair(3, 3), Pair(3, 4), Pair(4, 3), Pair(4, 4)
        )

        val centerMoves = legalMoves.filter { (_, to) ->
            centerSquares.contains(to)
        }

        return if (centerMoves.isNotEmpty()) {
            centerMoves.random().let { move ->
                convertToAlgebraic(move.first.first, move.first.second, move.second.first, move.second.second)
            }
        } else {
            getMediumMove(legalMoves)
        }
    }

    private fun convertToAlgebraic(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int): String {
        val fromFile = ('a' + fromCol).toString()
        val fromRank = (8 - fromRow).toString()
        val toFile = ('a' + toCol).toString()
        val toRank = (8 - toRow).toString()

        return "$fromFile$fromRank$toFile$toRank"
    }

    fun isReady(): Boolean = isEngineReady

    fun getCurrentDifficulty(): Difficulty = currentDifficulty

    fun shutdown() {
        scope.cancel()
    }
}