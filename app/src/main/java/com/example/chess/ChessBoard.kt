package com.example.chess

import kotlin.random.Random

// MoveResult sealed class for detailed move feedback
sealed class MoveResult {
    object Invalid : MoveResult()
    data class Success(
        val captured: Boolean,
        val check: Boolean = false,
        val checkmate: Boolean = false
    ) : MoveResult()
}

class ChessBoard {
    val board = Array(8) { arrayOfNulls<ChessPiece>(8) }
    var currentPlayer = Player.WHITE
    var selectedPiece: ChessPiece? = null
    var selectedPosition: Pair<Int, Int>? = null
    var gameOver = false

    var vsComputer: Boolean = false
    var computerPlayer: Player = Player.BLACK  // Computer plays as black by default
    var computerThinking: Boolean = false

    init {
        setupBoard()
    }

    private fun setupBoard() {
        // Setup white pieces
        board[0][0] = ChessPiece(PieceType.ROOK, Player.WHITE, 0, 0)
        board[0][1] = ChessPiece(PieceType.KNIGHT, Player.WHITE, 0, 1)
        board[0][2] = ChessPiece(PieceType.BISHOP, Player.WHITE, 0, 2)
        board[0][3] = ChessPiece(PieceType.QUEEN, Player.WHITE, 0, 3)
        board[0][4] = ChessPiece(PieceType.KING, Player.WHITE, 0, 4)
        board[0][5] = ChessPiece(PieceType.BISHOP, Player.WHITE, 0, 5)
        board[0][6] = ChessPiece(PieceType.KNIGHT, Player.WHITE, 0, 6)
        board[0][7] = ChessPiece(PieceType.ROOK, Player.WHITE, 0, 7)

        // Setup white pawns
        for (i in 0 until 8) {
            board[1][i] = ChessPiece(PieceType.PAWN, Player.WHITE, 1, i)
        }

        // Setup black pieces
        board[7][0] = ChessPiece(PieceType.ROOK, Player.BLACK, 7, 0)
        board[7][1] = ChessPiece(PieceType.KNIGHT, Player.BLACK, 7, 1)
        board[7][2] = ChessPiece(PieceType.BISHOP, Player.BLACK, 7, 2)
        board[7][3] = ChessPiece(PieceType.QUEEN, Player.BLACK, 7, 3)
        board[7][4] = ChessPiece(PieceType.KING, Player.BLACK, 7, 4)
        board[7][5] = ChessPiece(PieceType.BISHOP, Player.BLACK, 7, 5)
        board[7][6] = ChessPiece(PieceType.KNIGHT, Player.BLACK, 7, 6)
        board[7][7] = ChessPiece(PieceType.ROOK, Player.BLACK, 7, 7)

        // Setup black pawns
        for (i in 0 until 8) {
            board[6][i] = ChessPiece(PieceType.PAWN, Player.BLACK, 6, i)
        }
    }

    fun getPieceAt(row: Int, col: Int): ChessPiece? {
        if (row in 0..7 && col in 0..7) {
            return board[row][col]
        }
        return null
    }

    // Main movePiece method that returns MoveResult
    fun movePiece(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int): MoveResult {
        val piece = getPieceAt(fromRow, fromCol)
        if (piece == null || piece.player != currentPlayer) {
            return MoveResult.Invalid
        }

        // Check if move is valid
        if (!isValidMove(piece, fromRow, fromCol, toRow, toCol)) {
            return MoveResult.Invalid
        }

        // Store the target piece (for capture detection)
        val targetPiece = getPieceAt(toRow, toCol)

        // Check if move would capture own piece
        if (targetPiece != null && targetPiece.player == currentPlayer) {
            return MoveResult.Invalid
        }

        // Check for king capture (checkmate)
        val captured = targetPiece != null
        val isCheckmate = captured && targetPiece?.type == PieceType.KING

        if (isCheckmate) {
            gameOver = true
        }

        // Actually make the move
        board[toRow][toCol] = piece
        board[fromRow][fromCol] = null
        piece.row = toRow
        piece.col = toCol

        // Switch player
        currentPlayer = if (currentPlayer == Player.WHITE) Player.BLACK else Player.WHITE

        return MoveResult.Success(
            captured = captured,
            check = false, // Simplified - no check detection for now
            checkmate = isCheckmate
        )
    }

    // Simple boolean version for compatibility
    fun movePieceSimple(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int): Boolean {
        return when (movePiece(fromRow, fromCol, toRow, toCol)) {
            is MoveResult.Success -> true
            is MoveResult.Invalid -> false
        }
    }

    // Make computer move from algebraic notation
    fun makeComputerMove(move: String): Boolean {
        return when (movePieceFromAlgebraic(move)) {
            is MoveResult.Success -> true
            is MoveResult.Invalid -> false
        }
    }

    // Move piece from algebraic notation
    fun movePieceFromAlgebraic(move: String): MoveResult {
        if (move.length < 4) return MoveResult.Invalid

        try {
            // Parse algebraic notation (e.g., "e2e4")
            val fromFile = move[0]
            val fromRank = move[1]
            val toFile = move[2]
            val toRank = move[3]

            val fromCol = fromFile - 'a'
            val fromRow = 8 - (fromRank - '0')
            val toCol = toFile - 'a'
            val toRow = 8 - (toRank - '0')

            return movePiece(fromRow, fromCol, toRow, toCol)
        } catch (e: Exception) {
            return MoveResult.Invalid
        }
    }

    private fun isValidMove(piece: ChessPiece, fromRow: Int, fromCol: Int, toRow: Int, toCol: Int): Boolean {
        // Simplified movement rules
        val rowDiff = toRow - fromRow
        val colDiff = toCol - fromCol

        return when (piece.type) {
            PieceType.PAWN -> {
                val direction = if (piece.player == Player.WHITE) 1 else -1
                when {
                    colDiff == 0 && rowDiff == direction -> getPieceAt(toRow, toCol) == null
                    colDiff == 0 && rowDiff == 2 * direction &&
                            ((fromRow == 1 && piece.player == Player.WHITE) ||
                                    (fromRow == 6 && piece.player == Player.BLACK)) ->
                        getPieceAt(toRow, toCol) == null && getPieceAt(fromRow + direction, fromCol) == null
                    Math.abs(colDiff) == 1 && rowDiff == direction ->
                        getPieceAt(toRow, toCol) != null && getPieceAt(toRow, toCol)?.player != piece.player
                    else -> false
                }
            }
            PieceType.ROOK -> (rowDiff == 0 || colDiff == 0) && isPathClear(fromRow, fromCol, toRow, toCol)
            PieceType.KNIGHT -> (Math.abs(rowDiff) == 2 && Math.abs(colDiff) == 1) ||
                    (Math.abs(rowDiff) == 1 && Math.abs(colDiff) == 2)
            PieceType.BISHOP -> Math.abs(rowDiff) == Math.abs(colDiff) && isPathClear(fromRow, fromCol, toRow, toCol)
            PieceType.QUEEN -> (rowDiff == 0 || colDiff == 0 || Math.abs(rowDiff) == Math.abs(colDiff)) &&
                    isPathClear(fromRow, fromCol, toRow, toCol)
            PieceType.KING -> Math.abs(rowDiff) <= 1 && Math.abs(colDiff) <= 1
        }
    }

    private fun isPathClear(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int): Boolean {
        val rowStep = (toRow - fromRow).compareTo(0)
        val colStep = (toCol - fromCol).compareTo(0)

        var currentRow = fromRow + rowStep
        var currentCol = fromCol + colStep

        while (currentRow != toRow || currentCol != toCol) {
            if (getPieceAt(currentRow, currentCol) != null) {
                return false
            }
            currentRow += rowStep
            currentCol += colStep
        }
        return true
    }

    // Get all legal moves for a player
    fun getAllLegalMoves(player: Player): List<Pair<Pair<Int, Int>, Pair<Int, Int>>> {
        val moves = mutableListOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()

        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val piece = getPieceAt(row, col)
                if (piece != null && piece.player == player) {
                    for (targetRow in 0 until 8) {
                        for (targetCol in 0 until 8) {
                            if (isValidMove(piece, row, col, targetRow, targetCol)) {
                                moves.add(Pair(Pair(row, col), Pair(targetRow, targetCol)))
                            }
                        }
                    }
                }
            }
        }
        return moves
    }

    // Get random legal move (for fallback AI)
    fun getRandomLegalMove(player: Player): String? {
        val moves = getAllLegalMoves(player)
        if (moves.isEmpty()) return null

        val randomMove = moves.random()
        return convertToAlgebraic(
            randomMove.first.first,
            randomMove.first.second,
            randomMove.second.first,
            randomMove.second.second
        )
    }

    // Simple AI that picks random legal moves
    fun getSimpleAIMove(): String? {
        return getRandomLegalMove(currentPlayer)
    }

    // Convert coordinates to algebraic notation
    private fun convertToAlgebraic(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int): String {
        val fromFile = ('a' + fromCol).toString()
        val fromRank = (8 - fromRow).toString()
        val toFile = ('a' + toCol).toString()
        val toRank = (8 - toRow).toString()

        return "$fromFile$fromRank$toFile$toRank"
    }

    // Get FEN representation (for Stockfish)
    fun getFEN(): String {
        val fenBuilder = StringBuilder()

        // Piece placement
        for (row in 7 downTo 0) {
            var emptyCount = 0
            for (col in 0 until 8) {
                val piece = getPieceAt(row, col)
                if (piece == null) {
                    emptyCount++
                } else {
                    if (emptyCount > 0) {
                        fenBuilder.append(emptyCount)
                        emptyCount = 0
                    }
                    fenBuilder.append(pieceToFEN(piece))
                }
            }
            if (emptyCount > 0) {
                fenBuilder.append(emptyCount)
            }
            if (row > 0) fenBuilder.append('/')
        }

        // Active color
        fenBuilder.append(" ${if (currentPlayer == Player.WHITE) "w" else "b"}")

        // Castling availability (simplified)
        fenBuilder.append(" KQkq")

        // En passant (simplified)
        fenBuilder.append(" -")

        // Halfmove clock
        fenBuilder.append(" 0")

        // Fullmove number
        fenBuilder.append(" 1")

        return fenBuilder.toString()
    }

    private fun pieceToFEN(piece: ChessPiece): Char {
        return when (piece.type) {
            PieceType.KING -> if (piece.player == Player.WHITE) 'K' else 'k'
            PieceType.QUEEN -> if (piece.player == Player.WHITE) 'Q' else 'q'
            PieceType.ROOK -> if (piece.player == Player.WHITE) 'R' else 'r'
            PieceType.BISHOP -> if (piece.player == Player.WHITE) 'B' else 'b'
            PieceType.KNIGHT -> if (piece.player == Player.WHITE) 'N' else 'n'
            PieceType.PAWN -> if (piece.player == Player.WHITE) 'P' else 'p'
        }
    }

    fun resetGame() {
        for (i in 0 until 8) {
            for (j in 0 until 8) {
                board[i][j] = null
            }
        }
        setupBoard()
        currentPlayer = Player.WHITE
        selectedPiece = null
        selectedPosition = null
        gameOver = false
        vsComputer = false
        computerThinking = false
    }
}