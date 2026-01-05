package com.example.chess

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.animation.ValueAnimator
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.*

class ChessView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val chessBoard = ChessBoard()

    // Changed from 'val' to 'var' so we can update them
    private var lightSquareColor = Color.parseColor("#F0D9B5")
    private var darkSquareColor = Color.parseColor("#B58863")

    private val selectedColor = Color.parseColor("#6495ED")

    private var squareSize = 0f
    private var boardTop = 0f
    private var boardLeft = 0f

    // Sound manager
    private lateinit var soundManager: SoundManager
    private var soundEnabled = true

    // Animation properties
    private var currentAnimation: Animation? = null
    private var captureAnimation: Animation? = null
    private var capturedPieceForAnimation: ChessPiece? = null

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 300
        addUpdateListener {
            invalidate()
        }
    }

    // Selection animation
    private var selectionPulseProgress = 0f
    private val selectionAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        duration = 1000
        addUpdateListener {
            selectionPulseProgress = it.animatedValue as Float
            invalidate()
        }
    }

    // Animation speed
    private var animationSpeed = 1.0f

    // Piece bitmaps cache
    private val pieceBitmaps = mutableMapOf<Int, Bitmap>()

    // Suggested move highlight
    private var suggestedMove: String? = null

    var onMoveListener: (() -> Unit)? = null

    init {
        // Initialize sound manager after view is attached
        post {
            soundManager = SoundManager(context)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()

        // Calculate square size to fit the board
        squareSize = minOf(width, height) / 8f
        boardLeft = (width - squareSize * 8) / 2
        boardTop = (height - squareSize * 8) / 2

        // Draw chess board
        drawBoard(canvas)

        // Draw possible moves if piece is selected
        chessBoard.selectedPosition?.let { (row, col) ->
            drawSelectedSquare(canvas, row, col)
        }

        // Draw pieces
        drawPieces(canvas)

        // Draw game status
        drawStatus(canvas)

        // Draw computer thinking indicator
        if (chessBoard.vsComputer && chessBoard.computerThinking) {
            drawThinkingIndicator(canvas)
        }
    }

    private fun drawBoard(canvas: Canvas) {
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val color = if ((row + col) % 2 == 0) lightSquareColor else darkSquareColor
                val left = boardLeft + col * squareSize
                val top = boardTop + row * squareSize

                canvas.drawRect(left, top, left + squareSize, top + squareSize, Paint().apply {
                    this.color = color
                })

                // Draw suggested move highlight
                suggestedMove?.let { move ->
                    if (move.length >= 4) {
                        try {
                            val fromCol = move[0] - 'a'
                            val fromRow = 8 - (move[1] - '0')
                            val toCol = move[2] - 'a'
                            val toRow = 8 - (move[3] - '0')

                            if ((row == fromRow && col == fromCol) || (row == toRow && col == toCol)) {
                                // Draw highlight overlay
                                canvas.drawRect(left, top, left + squareSize, top + squareSize, Paint().apply {
                                    color = Color.argb(100, 255, 255, 0) // Yellow highlight
                                })
                            }
                        } catch (e: Exception) {
                            // Ignore invalid move format
                        }
                    }
                }
            }
        }
    }

    private fun drawSelectedSquare(canvas: Canvas, row: Int, col: Int) {
        val left = boardLeft + col * squareSize
        val top = boardTop + row * squareSize

        // Pulsing border width
        val pulseWidth = 4f + 2f * selectionPulseProgress

        val paint = Paint().apply {
            color = selectedColor
            style = Paint.Style.STROKE
            strokeWidth = pulseWidth
            alpha = (150 + 105 * selectionPulseProgress).toInt()
        }

        val padding = squareSize * 0.05f
        canvas.drawRect(
            left + padding,
            top + padding,
            left + squareSize - padding,
            top + squareSize - padding,
            paint
        )
    }

    private fun drawPieces(canvas: Canvas) {
        val currentTime = System.currentTimeMillis()

        // Draw capture animation first (behind everything)
        drawCaptureAnimation(canvas, currentTime)

        // Draw all pieces except the animated one
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val piece = chessBoard.getPieceAt(row, col)

                // Skip if this is the piece being animated
                if (currentAnimation != null &&
                    currentAnimation!!.piece === piece &&
                    !currentAnimation!!.isFinished(currentTime)) {
                    continue
                }

                if (piece != null) {
                    drawPieceAtPosition(canvas, piece, row, col)
                }
            }
        }

        // Draw the animated piece on top
        if (currentAnimation != null && !currentAnimation!!.isFinished(currentTime)) {
            drawAnimatedPiece(canvas, currentAnimation!!, currentTime)
        } else if (currentAnimation != null && currentAnimation!!.isFinished(currentTime)) {
            // Animation finished
            currentAnimation = null
        }
    }

    private fun drawPieceAtPosition(canvas: Canvas, piece: ChessPiece, row: Int, col: Int) {
        val bitmap = getPieceBitmap(piece)
        if (bitmap != null) {
            val left = boardLeft + col * squareSize
            val top = boardTop + row * squareSize

            // Calculate size with some padding
            val padding = squareSize * 0.1f
            val drawLeft = left + padding
            val drawTop = top + padding
            val drawSize = squareSize - padding * 2

            // Draw the piece bitmap
            val destRect = RectF(drawLeft, drawTop, drawLeft + drawSize, drawTop + drawSize)
            canvas.drawBitmap(bitmap, null, destRect, null)
        }
    }

    private fun drawAnimatedPiece(canvas: Canvas, animation: Animation, currentTime: Long) {
        val progress = animation.getProgress(currentTime)

        // Use smooth easing function
        val easedProgress = easeInOutCubic(progress)

        // Calculate positions
        val startX = boardLeft + animation.fromCol * squareSize + squareSize / 2
        val startY = boardTop + animation.fromRow * squareSize + squareSize / 2
        val endX = boardLeft + animation.toCol * squareSize + squareSize / 2
        val endY = boardTop + animation.toRow * squareSize + squareSize / 2

        // Interpolate position
        val currentX = startX + (endX - startX) * easedProgress
        val currentY = startY + (endY - startY) * easedProgress

        // Draw the animated piece
        val bitmap = getPieceBitmap(animation.piece)
        if (bitmap != null) {
            val size = squareSize * 0.8f
            val scale = 1.0f + 0.1f * sin(progress * Math.PI).toFloat()
            val scaledSize = size * scale

            val destRect = RectF(
                currentX - scaledSize / 2,
                currentY - scaledSize / 2,
                currentX + scaledSize / 2,
                currentY + scaledSize / 2
            )

            canvas.drawBitmap(bitmap, null, destRect, null)
        }
    }

    private fun drawCaptureAnimation(canvas: Canvas, currentTime: Long) {
        val animation = captureAnimation ?: return

        if (animation.isFinished(currentTime)) {
            captureAnimation = null
            capturedPieceForAnimation = null
            return
        }

        val progress = animation.getProgress(currentTime)
        val alpha = (255 * (1 - progress)).toInt()

        val left = boardLeft + animation.fromCol * squareSize
        val top = boardTop + animation.fromRow * squareSize

        val bitmap = getPieceBitmap(animation.piece)
        if (bitmap != null) {
            val paint = Paint().apply {
                this.alpha = alpha
            }

            val padding = squareSize * 0.1f
            val drawSize = squareSize - padding * 2

            // Fade out and shrink
            val scale = 1 - progress * 0.5f
            val scaledSize = drawSize * scale

            val centerX = left + squareSize / 2
            val centerY = top + squareSize / 2

            val destRect = RectF(
                centerX - scaledSize / 2,
                centerY - scaledSize / 2,
                centerX + scaledSize / 2,
                centerY + scaledSize / 2
            )

            canvas.drawBitmap(bitmap, null, destRect, paint)
        }
    }

    private fun drawThinkingIndicator(canvas: Canvas) {
        val thinkingPaint = Paint().apply {
            color = Color.argb(200, 0, 0, 0)
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText(
            "Computer thinking...",
            width / 2f,
            boardTop - 20f,
            thinkingPaint
        )
    }

    private fun drawStatus(canvas: Canvas) {
        val statusPaint = Paint().apply {
            color = Color.BLACK
            textSize = 40f
            textAlign = Paint.Align.LEFT
        }

        val status = if (chessBoard.gameOver) {
            val winner = if (chessBoard.currentPlayer == Player.WHITE)
                "Black wins!"
            else
                "White wins!"
            "Game Over! $winner"
        } else {
            "Current Player: ${chessBoard.currentPlayer}"
        }

        canvas.drawText(status, 20f, 40f, statusPaint)

        // Draw reset button
        val resetPaint = Paint().apply {
            color = Color.BLUE
            textSize = 30f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Reset Game", width.toFloat() - 20f, 40f, resetPaint)
    }

    private fun getPieceBitmap(piece: ChessPiece): Bitmap? {
        val resId = piece.getDrawableResId()

        // Return cached bitmap if available
        pieceBitmaps[resId]?.let { return it }

        // Create new bitmap
        try {
            val drawable = ContextCompat.getDrawable(context, resId)
            drawable?.let {
                val size = (squareSize * 0.8).toInt()
                val bitmap = it.toBitmap(size, size, null)
                pieceBitmaps[resId] = bitmap
                return bitmap
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return null
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val x = event.x
            val y = event.y

            // Check if reset button was clicked
            if (x > width - 200 && y < 50) {
                chessBoard.resetGame()
                invalidate()
                return true
            }

            // Check if touch is on the board
            if (x < boardLeft || x > boardLeft + squareSize * 8 ||
                y < boardTop || y > boardTop + squareSize * 8) {
                return false
            }

            val col = ((x - boardLeft) / squareSize).toInt()
            val row = ((y - boardTop) / squareSize).toInt()

            if (row in 0..7 && col in 0..7) {
                handleSquareClick(row, col)
            }
        }
        return true
    }

    private fun handleSquareClick(row: Int, col: Int) {
        if (chessBoard.gameOver) return

        val selectedPos = chessBoard.selectedPosition

        if (selectedPos == null) {
            // Select a piece
            val piece = chessBoard.getPieceAt(row, col)
            if (piece != null && piece.player == chessBoard.currentPlayer) {
                chessBoard.selectedPosition = Pair(row, col)
                chessBoard.selectedPiece = piece
                updateSelectionAnimation()
                invalidate()
            } else {
                playInvalidSound()
            }
        } else {
            // Get the piece that might be captured BEFORE moving
            val pieceToCapture = chessBoard.getPieceAt(row, col)

            // Try to move the selected piece
            val result = chessBoard.movePiece(selectedPos.first, selectedPos.second, row, col)

            when (result) {
                is ChessBoard.MoveResult.Success -> {
                    // Get the moved piece
                    val movedPiece = chessBoard.getPieceAt(row, col)
                    if (movedPiece != null) {
                        // Start movement animation
                        startAnimation(
                            movedPiece,
                            selectedPos.first,
                            selectedPos.second,
                            row,
                            col
                        )
                    }

                    // If it was a capture, start capture animation
                    if (result.captured && pieceToCapture != null) {
                        capturedPieceForAnimation = pieceToCapture
                        startCaptureAnimation(pieceToCapture, row, col)
                    }

                    // Play sound after a small delay so it syncs with animation
                    postDelayed({
                        when {
                            result.checkmate -> playCheckmateSound()
                            result.check -> playCheckSound()
                            result.captured -> playCaptureSound()
                            else -> playMoveSound()
                        }
                        onMoveListener?.invoke()
                    }, 50)
                }
                is ChessBoard.MoveResult.Invalid -> {
                    playInvalidSound()
                }
            }

            chessBoard.selectedPosition = null
            chessBoard.selectedPiece = null
            updateSelectionAnimation()
        }
    }

    // Animation data class
    private data class Animation(
        val piece: ChessPiece,
        val fromRow: Int,
        val fromCol: Int,
        val toRow: Int,
        val toCol: Int,
        val startTime: Long,
        val duration: Long = 300L
    ) {
        fun isFinished(currentTime: Long): Boolean {
            return currentTime - startTime >= duration
        }

        fun getProgress(currentTime: Long): Float {
            val elapsed = (currentTime - startTime).toFloat()
            return (elapsed / duration).coerceIn(0f, 1f)
        }
    }

    private fun startAnimation(piece: ChessPiece, fromRow: Int, fromCol: Int, toRow: Int, toCol: Int) {
        currentAnimation = Animation(
            piece = piece,
            fromRow = fromRow,
            fromCol = fromCol,
            toRow = toRow,
            toCol = toCol,
            startTime = System.currentTimeMillis(),
            duration = (300L / animationSpeed).toLong()
        )

        animator.duration = (300L / animationSpeed).toLong()
        animator.start()
    }

    private fun startCaptureAnimation(capturedPiece: ChessPiece, row: Int, col: Int) {
        captureAnimation = Animation(
            piece = capturedPiece,
            fromRow = row,
            fromCol = col,
            toRow = row,
            toCol = col,
            startTime = System.currentTimeMillis(),
            duration = 200L
        )
    }

    private fun updateSelectionAnimation() {
        if (chessBoard.selectedPosition != null) {
            if (!selectionAnimator.isStarted) {
                selectionAnimator.start()
            }
        } else {
            selectionAnimator.cancel()
            selectionPulseProgress = 0f
        }
    }

    // Easing function for smooth animation
    private fun easeInOutCubic(t: Float): Float {
        return if (t < 0.5f) 4 * t * t * t else 1 - (-2 * t + 2).pow(3) / 2
    }

    // Public methods
    fun resetGame() {
        chessBoard.resetGame()
        pieceBitmaps.clear()
        currentAnimation = null
        captureAnimation = null
        capturedPieceForAnimation = null
        suggestedMove = null
        invalidate()
    }

    fun getBoard(): ChessBoard {
        return chessBoard
    }

    fun setBoardColors(lightColor: Int, darkColor: Int) {
        lightSquareColor = lightColor
        darkSquareColor = darkColor
        invalidate()
    }

    fun setAnimationSpeed(speed: Float) {
        animationSpeed = speed.coerceIn(0.1f, 3.0f)
        animator.duration = (300L / animationSpeed).toLong()
        selectionAnimator.duration = (1000L / animationSpeed).toLong()
    }

    fun highlightSuggestedMove(move: String) {
        suggestedMove = move
        invalidate()

        // Clear highlight after 3 seconds
        postDelayed({
            suggestedMove = null
            invalidate()
        }, 3000)
    }

    // Sound control methods
    fun playMoveSound() {
        if (soundEnabled && ::soundManager.isInitialized) soundManager.playMoveSound()
    }

    fun playCaptureSound() {
        if (soundEnabled && ::soundManager.isInitialized) soundManager.playCaptureSound()
    }

    fun playCheckSound() {
        if (soundEnabled && ::soundManager.isInitialized) soundManager.playCheckSound()
    }

    fun playCheckmateSound() {
        if (soundEnabled && ::soundManager.isInitialized) soundManager.playCheckmateSound()
    }

    fun playInvalidSound() {
        if (soundEnabled && ::soundManager.isInitialized) soundManager.playInvalidSound()
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
        if (::soundManager.isInitialized) {
            soundManager.enabled = enabled
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        pieceBitmaps.clear()
        if (::soundManager.isInitialized) {
            soundManager.release()
        }
        animator.cancel()
        selectionAnimator.cancel()
    }
}