package com.example.chess

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import android.animation.ValueAnimator
import kotlin.math.*
import kotlin.math.sin



class ChessView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var animationSpeed = 1.0f // 1.0 = normal, 0.5 = slow, 2.0 = fast
    private data class Animation(
        val piece: ChessPiece,
        val fromRow: Int,
        val fromCol: Int,
        val toRow: Int,
        val toCol: Int,
        val startTime: Long,
        val duration: Long
    ) {
        fun isFinished(currentTime: Long): Boolean {
            return currentTime - startTime >= duration
        }

        fun getProgress(currentTime: Long): Float {
            val elapsed = (currentTime - startTime).toFloat()
            return (elapsed / duration).coerceIn(0f, 1f)
        }
    }

    private val chessBoard = ChessBoard()
    private var lightSquareColor = Color.parseColor("#F0D9B5")
    private var darkSquareColor = Color.parseColor("#B58863")
    private val selectedColor = Color.parseColor("#6495ED")

    private var capturedPieceForAnimation: ChessPiece? = null

    // Add this method to update colors
    fun setBoardColors(lightColor: Int, darkColor: Int) {
        lightSquareColor = lightColor
        darkSquareColor = darkColor
        invalidate() // Redraw with new colors
    }

    private lateinit var soundManager: SoundManager
    // Initialize in constructor or init block
    init {
        // Initialize sound manager after view is attached
        post {
            soundManager = SoundManager(context)
        }
    }

    private var squareSize = 0f
    private var boardTop = 0f
    private var boardLeft = 0f

    // Cache for piece bitmaps to avoid recreating them every draw
    private val pieceBitmaps = mutableMapOf<Int, Bitmap>()

    var onMoveListener: (() -> Unit)? = null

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
            }
        }
    }

    private fun drawPieces(canvas: Canvas) {
        val currentTime = System.currentTimeMillis()
        drawCaptureAnimation(canvas, currentTime)
        val animation = currentAnimation

        // Draw all pieces except the animated one
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val piece = chessBoard.getPieceAt(row, col)

                // Skip if this is the piece being animated
                if (animation != null &&
                    animation.piece === piece &&
                    !animation.isFinished(currentTime)) {
                    continue
                }

                if (piece != null) {
                    drawPieceAtPosition(canvas, piece, row, col)
                }
            }
        }

        // Draw the animated piece on top
        if (animation != null && !animation.isFinished(currentTime)) {
            drawAnimatedPiece(canvas, animation, currentTime)
        } else if (animation != null && animation.isFinished(currentTime)) {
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
            val left = currentX - size / 2
            val top = currentY - size / 2

            // Add a slight scale effect during animation
            val scale = 1.0f + 0.1f * sin(progress * Math.PI).toFloat()
            val scaledSize = size * scale

            val destRect = RectF(
                currentX - scaledSize / 2,
                currentY - scaledSize / 2,
                currentX + scaledSize / 2,
                currentY + scaledSize / 2
            )

            canvas.drawBitmap(bitmap, null, destRect, null)

            // Add a subtle shadow/glow effect
            if (progress > 0.3f && progress < 0.7f) {
                val paint = Paint().apply {
                    color = Color.argb((50 * (1 - abs(progress - 0.5f) * 2)).toInt(), 255, 255, 0)
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(currentX, currentY, scaledSize / 2 + 5, paint)
            }
        }
    }

    // Easing function for smooth animation
    private fun easeInOutCubic(t: Float): Float {
        return if (t < 0.5f) 4 * t * t * t else 1 - (-2 * t + 2).pow(3) / 2
    }

    private fun getPieceBitmap(piece: ChessPiece): Bitmap? {
        val resId = piece.getDrawableResId()

        // Return cached bitmap if available
        pieceBitmaps[resId]?.let { return it }

        // Create new bitmap
        try {
            val drawable = ContextCompat.getDrawable(context, resId)
            drawable?.let {
                val size = (squareSize * 0.8).toInt() // 80% of square size
                val bitmap = it.toBitmap(size, size, null)
                pieceBitmaps[resId] = bitmap
                return bitmap
            }
        } catch (e: Exception) {
            // Fallback to text if SVG fails
            e.printStackTrace()
        }

        return null
    }

    private fun drawStatus(canvas: Canvas) {
        val statusPaint = Paint().apply {
            color = Color.BLACK
            textSize = 40f
            textAlign = Paint.Align.LEFT
        }

        val status = if (chessBoard.gameOver) {
            val winner = if (chessBoard.currentPlayer == Player.WHITE)
                context.getString(R.string.black_wins)
            else
                context.getString(R.string.white_wins)
            "${context.getString(R.string.game_over)} $winner"
        } else {
            val playerName = if (chessBoard.currentPlayer == Player.WHITE)
                context.getString(R.string.white_wins).replace(" wins!", "")
            else
                context.getString(R.string.black_wins).replace(" wins!", "")
            context.getString(R.string.current_player, playerName)
        }


        canvas.drawText(status, 20f, 40f, statusPaint)

        // Draw reset button
        val resetPaint = Paint().apply {
            color = Color.BLUE
            textSize = 30f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(context.getString(R.string.reset_game), width.toFloat() - 20f, 40f, resetPaint)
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

    fun resetGame() {
        chessBoard.resetGame()
        pieceBitmaps.clear() // Clear bitmap cache
        invalidate()
    }

    fun getBoard(): ChessBoard {
        return chessBoard
    }

    // Clear bitmap cache when view is detached
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        pieceBitmaps.clear()
        if (::soundManager.isInitialized) {
            soundManager.release()
        }
        animator.cancel()
        selectionAnimator.cancel() // Add this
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
                soundManager.playInvalidSound()
            }
        } else {
            // Get the piece that might be captured BEFORE moving
            val pieceToCapture = chessBoard.getPieceAt(row, col) // Store before move

            // Try to move the selected piece
            val result = chessBoard.movePiece(selectedPos.first, selectedPos.second, row, col)

            when (result) {
                is ChessBoard.MoveResult.Success -> {
                    // Get the moved piece
                    val movedPiece = chessBoard.getPieceAt(row, col)!!

                    // Start movement animation
                    startAnimation(
                        movedPiece,
                        selectedPos.first,
                        selectedPos.second,
                        row,
                        col
                    )

                    // If it was a capture, start capture animation
                    if (result.captured && pieceToCapture != null) {
                        capturedPieceForAnimation = pieceToCapture
                        startCaptureAnimation(pieceToCapture, row, col)
                    }

                    // Play sound after a small delay so it syncs with animation
                    postDelayed({
                        when {
                            result.checkmate -> soundManager.playCheckmateSound()
                            result.check -> soundManager.playCheckSound()
                            result.captured -> soundManager.playCaptureSound()
                            else -> soundManager.playMoveSound()
                        }
                        onMoveListener?.invoke()
                    }, 50)
                }
                is ChessBoard.MoveResult.Invalid -> {
                    soundManager.playInvalidSound()
                }
            }

            chessBoard.selectedPosition = null
            chessBoard.selectedPiece = null
            updateSelectionAnimation()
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

    private var soundEnabled = true

    // Add setter for sound
    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
        if (::soundManager.isInitialized) {
            soundManager.enabled = enabled
        }
    }

    private var currentAnimation: Animation? = null
    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 300
        addUpdateListener {
            invalidate() // Redraw on every animation frame
        }
    }
    private var captureAnimation: Animation? = null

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

    private fun drawCaptureAnimation(canvas: Canvas, currentTime: Long) {
        val animation = captureAnimation ?: return

        if (animation.isFinished(currentTime)) {
            captureAnimation = null
            capturedPieceForAnimation = null
            return
        }

        val progress = animation.getProgress(currentTime)
        var alpha = (255 * (1 - progress)).toInt()

        val left = boardLeft + animation.fromCol * squareSize
        val top = boardTop + animation.fromRow * squareSize

        val bitmap = getPieceBitmap(animation.piece)
        if (bitmap != null) {
            val paint = Paint().apply {
                alpha = alpha
            }

            val padding = squareSize * 0.1f
            val drawLeft = left + padding
            val drawTop = top + padding
            val drawSize = squareSize - padding * 2

            // Fade out and shrink
            val scale = 1 - progress * 0.5f
            val scaledSize = drawSize * scale

            val centerX = drawLeft + drawSize / 2
            val centerY = drawTop + drawSize / 2

            val destRect = RectF(
                centerX - scaledSize / 2,
                centerY - scaledSize / 2,
                centerX + scaledSize / 2,
                centerY + scaledSize / 2
            )

            canvas.save()
            canvas.drawBitmap(bitmap, null, destRect, paint)
            canvas.restore()
        }
    }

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

    // Start/stop selection animation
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

    // Update drawSelectedSquare to use pulse effect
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

    fun setAnimationSpeed(speed: Float) {
        animationSpeed = speed.coerceIn(0.1f, 3.0f)
        animator.duration = (300 / animationSpeed).toLong()

        // Also update selection animation speed if you want
        selectionAnimator.duration = (1000 / animationSpeed).toLong()
    }
}