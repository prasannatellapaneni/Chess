package com.example.chess

class ChessBoard {
    val board = Array(8) { arrayOfNulls<ChessPiece>(8) }
    var currentPlayer = Player.WHITE
    var selectedPiece: ChessPiece? = null
    var selectedPosition: Pair<Int, Int>? = null
    var gameOver = false
    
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
    }

    fun isKingInCheck(player: Player): Boolean {
        val kingPosition = findKingPosition(player)
        return isSquareUnderAttack(kingPosition.first, kingPosition.second, if (player == Player.WHITE) Player.BLACK else Player.WHITE)
    }

    fun isCheckmate(player: Player): Boolean {
        if (!isKingInCheck(player)) return false

        // Try all possible moves for the player
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val piece = getPieceAt(row, col)
                if (piece != null && piece.player == player) {
                    // Try moving this piece to all squares
                    for (targetRow in 0 until 8) {
                        for (targetCol in 0 until 8) {
                            if (isValidMove(piece, row, col, targetRow, targetCol)) {
                                // Try the move
                                val targetPiece = getPieceAt(targetRow, targetCol)

                                // Move piece temporarily
                                board[targetRow][targetCol] = piece
                                board[row][col] = null
                                piece.row = targetRow
                                piece.col = targetCol

                                val stillInCheck = isKingInCheck(player)

                                // Undo move
                                board[row][col] = piece
                                board[targetRow][targetCol] = targetPiece
                                piece.row = row
                                piece.col = col

                                if (!stillInCheck) {
                                    return false // Found a legal move that gets out of check
                                }
                            }
                        }
                    }
                }
            }
        }

        return true // No legal moves found
    }

    private fun findKingPosition(player: Player): Pair<Int, Int> {
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val piece = getPieceAt(row, col)
                if (piece != null && piece.player == player && piece.type == PieceType.KING) {
                    return Pair(row, col)
                }
            }
        }
        return Pair(-1, -1) // Should never happen
    }

    private fun isSquareUnderAttack(row: Int, col: Int, attacker: Player): Boolean {
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                val piece = getPieceAt(r, c)
                if (piece != null && piece.player == attacker) {
                    if (isValidMove(piece, r, c, row, col)) {
                        return true
                    }
                }
            }
        }
        return false
    }

    // Update the movePiece method to return more information
    fun movePiece(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int): MoveResult {
        val piece = getPieceAt(fromRow, fromCol)
        if (piece == null || piece.player != currentPlayer) {
            return MoveResult.Invalid
        }

        if (!isValidMove(piece, fromRow, fromCol, toRow, toCol)) {
            return MoveResult.Invalid
        }

        // Check if move puts own king in check
        val targetPiece = getPieceAt(toRow, toCol)

        // Make temporary move
        board[toRow][toCol] = piece
        board[fromRow][fromCol] = null
        val oldRow = piece.row
        val oldCol = piece.col
        piece.row = toRow
        piece.col = toCol

        val putsOwnKingInCheck = isKingInCheck(currentPlayer)

        // Undo temporary move
        board[fromRow][fromCol] = piece
        board[toRow][toCol] = targetPiece
        piece.row = oldRow
        piece.col = oldCol

        if (putsOwnKingInCheck) {
            return MoveResult.Invalid
        }

        // Actually make the move
        val capturedPiece = getPieceAt(toRow, toCol)
        board[toRow][toCol] = piece
        board[fromRow][fromCol] = null
        piece.row = toRow
        piece.col = toCol

        // Check for check/checkmate
        val opponent = if (currentPlayer == Player.WHITE) Player.BLACK else Player.WHITE
        val isCheck = isKingInCheck(opponent)
        val isCheckmate = isCheckmate(opponent)

        if (isCheckmate) {
            gameOver = true
        }

        // Switch player
        currentPlayer = if (currentPlayer == Player.WHITE) Player.BLACK else Player.WHITE

        return MoveResult.Success(capturedPiece != null, isCheck, isCheckmate)
    }

    // Add MoveResult sealed class
    sealed class MoveResult {
        object Invalid : MoveResult()
        data class Success(
            val captured: Boolean,
            val check: Boolean,
            val checkmate: Boolean
        ) : MoveResult()
    }
}