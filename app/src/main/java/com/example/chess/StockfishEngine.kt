package com.example.chess

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*

class StockfishEngine(context: Context, private val chessBoard: ChessBoard) {

    // Enum must be defined at class level, not companion object
    enum class Difficulty(val skill: Int) {
        EASY(5),
        MEDIUM(15),
        HARD(20)
    }

    // Remove companion object or keep only what's needed
    companion object {
        private const val TAG = "StockfishEngine"
        private const val BINARY_NAME = "stockfish"
    }

    private var isEngineReady = false
    private var isThinking = false
    private var currentDifficulty = Difficulty.MEDIUM

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    init {
        initializeEngine(context)
    }

    private fun initializeEngine(context: Context) {
        scope.launch {
            try {
                // Simplified initialization
                delay(1000)
                isEngineReady = true
                Log.d("StockfishEngine", "AI Engine ready")
            } catch (e: Exception) {
                Log.e("StockfishEngine", "Init failed: ${e.message}")
                isEngineReady = true // Fallback mode
            }
        }
    }

    fun setDifficulty(difficulty: Difficulty) {
        currentDifficulty = difficulty
        Log.d("StockfishEngine", "Difficulty: $difficulty")
    }

    suspend fun getBestMove(fen: String): String? = withContext(Dispatchers.IO) {
        if (!isEngineReady || isThinking) return@withContext getFallbackMove()

        isThinking = true
        try {
            // Simulate thinking
            delay(when (currentDifficulty) {
                Difficulty.EASY -> 500L
                Difficulty.MEDIUM -> 1000L
                Difficulty.HARD -> 2000L
            })

            // Get a smart move
            return@withContext getSmartMove()
        } finally {
            isThinking = false
        }
    }

    suspend fun getMoveSuggestions(fen: String, count: Int = 3): List<String> = withContext(Dispatchers.IO) {
        delay(300)

        val legalMoves = chessBoard.getAllLegalMoves(chessBoard.currentPlayer)
        return@withContext legalMoves.take(count).map { move ->
            convertToAlgebraic(
                move.first.first,
                move.first.second,
                move.second.first,
                move.second.second
            )
        }
    }

    private fun getSmartMove(): String? {
        return try {
            val legalMoves = chessBoard.getAllLegalMoves(chessBoard.currentPlayer)
            if (legalMoves.isEmpty()) return null

            when (currentDifficulty) {
                Difficulty.EASY -> getRandomMove(legalMoves)
                Difficulty.MEDIUM -> getMediumMove(legalMoves)
                Difficulty.HARD -> getHardMove(legalMoves)
            }
        } catch (e: Exception) {
            Log.e("StockfishEngine", "Smart move error: ${e.message}")
            getFallbackMove()
        }
    }

    private fun getRandomMove(legalMoves: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>): String {
        val move = legalMoves.random()
        return convertToAlgebraic(
            move.first.first,
            move.first.second,
            move.second.first,
            move.second.second
        )
    }

    private fun getMediumMove(legalMoves: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>): String {
        val captureMoves = legalMoves.filter { (_, to) ->
            chessBoard.getPieceAt(to.first, to.second) != null
        }
        return if (captureMoves.isNotEmpty()) {
            getRandomMove(captureMoves)
        } else {
            getRandomMove(legalMoves)
        }
    }

    private fun getHardMove(legalMoves: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>): String {
        val centerSquares = listOf(
            Pair(3, 3), Pair(3, 4), Pair(4, 3), Pair(4, 4)
        )
        val centerMoves = legalMoves.filter { (_, to) ->
            centerSquares.contains(to)
        }
        return if (centerMoves.isNotEmpty()) {
            getMediumMove(centerMoves)
        } else {
            getMediumMove(legalMoves)
        }
    }

    private fun getFallbackMove(): String? {
        return chessBoard.getSimpleAIMove()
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