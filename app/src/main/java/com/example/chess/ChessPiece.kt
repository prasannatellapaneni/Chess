package com.example.chess

import android.content.Context

enum class PieceType {
    KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN
}

enum class Player {
    WHITE, BLACK
}

class ChessPiece(val type: PieceType, val player: Player, var row: Int, var col: Int) {

    // Get the drawable resource ID for this piece
    fun getDrawableResId(): Int {
        return when (player) {
            Player.WHITE -> {
                when (type) {
                    PieceType.KING -> R.drawable.wk
                    PieceType.QUEEN -> R.drawable.wq
                    PieceType.ROOK -> R.drawable.wr
                    PieceType.BISHOP -> R.drawable.wb
                    PieceType.KNIGHT -> R.drawable.wn
                    PieceType.PAWN -> R.drawable.wp
                }
            }
            Player.BLACK -> {
                when (type) {
                    PieceType.KING -> R.drawable.bk
                    PieceType.QUEEN -> R.drawable.bq
                    PieceType.ROOK -> R.drawable.br
                    PieceType.BISHOP -> R.drawable.bb
                    PieceType.KNIGHT -> R.drawable.bn
                    PieceType.PAWN -> R.drawable.bp
                }
            }
        }
    }

    // Keep the unicode method for now as fallback
    fun getUnicode(): String {
        return when (type) {
            PieceType.KING -> if (player == Player.WHITE) "♔" else "♚"
            PieceType.QUEEN -> if (player == Player.WHITE) "♕" else "♛"
            PieceType.ROOK -> if (player == Player.WHITE) "♖" else "♜"
            PieceType.BISHOP -> if (player == Player.WHITE) "♗" else "♝"
            PieceType.KNIGHT -> if (player == Player.WHITE) "♘" else "♞"
            PieceType.PAWN -> if (player == Player.WHITE) "♙" else "♟"
        }
    }
}