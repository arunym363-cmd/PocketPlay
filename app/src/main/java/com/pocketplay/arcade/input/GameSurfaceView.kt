package com.pocketplay.arcade.input

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * Full-screen auto-scaled display surface (800x600 internal -> device screen)
 * with default Direct Touch / Tap-to-Click and drag/pan mouse mapping.
 */
class GameSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    companion object {
        const val VIRTUAL_WIDTH = 800f
        const val VIRTUAL_HEIGHT = 600f
    }

    interface InputListener {
        fun onMouseMove(x: Float, y: Float)
        fun onMouseDown(button: Int, x: Float, y: Float)
        fun onMouseUp(button: Int, x: Float, y: Float)
    }

    var inputListener: InputListener? = null
    private var activePointerId = MotionEvent.INVALID_POINTER_ID

    private val bgPaint = Paint().apply { color = Color.BLACK }
    private val destRect = RectF()

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        drawInitialFrame()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        // Stretch 800x600 smoothly to fill the phone's screen
        destRect.set(0f, 0f, width.toFloat(), height.toFloat())
        drawInitialFrame()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) = Unit

    private fun drawInitialFrame() {
        val canvas: Canvas = holder.lockCanvas() ?: return
        try {
            canvas.drawRect(destRect, bgPaint)
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (width <= 0 || height <= 0) return false

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0)
                val (vx, vy) = mapToVirtual(event.x, event.y)
                inputListener?.onMouseMove(vx, vy)
                inputListener?.onMouseDown(1, vx, vy) // Left click down
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                // Two-finger tap triggers right-click
                if (event.pointerCount == 2) {
                    val idx = event.actionIndex
                    val (vx, vy) = mapToVirtual(event.getX(idx), event.getY(idx))
                    inputListener?.onMouseDown(3, vx, vy)
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val idx = event.findPointerIndex(activePointerId)
                if (idx != -1) {
                    val (vx, vy) = mapToVirtual(event.getX(idx), event.getY(idx))
                    inputListener?.onMouseMove(vx, vy) // Drag / pan
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (event.pointerCount == 2) {
                    val idx = event.actionIndex
                    val (vx, vy) = mapToVirtual(event.getX(idx), event.getY(idx))
                    inputListener?.onMouseUp(3, vx, vy)
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val idx = event.findPointerIndex(activePointerId).takeIf { it != -1 } ?: 0
                val (vx, vy) = mapToVirtual(event.getX(idx), event.getY(idx))
                inputListener?.onMouseUp(1, vx, vy) // Left click release
                activePointerId = MotionEvent.INVALID_POINTER_ID
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun mapToVirtual(rawX: Float, rawY: Float): Pair<Float, Float> {
        val vx = (rawX / width.toFloat()).coerceIn(0f, 1f) * VIRTUAL_WIDTH
        val vy = (rawY / height.toFloat()).coerceIn(0f, 1f) * VIRTUAL_HEIGHT
        return vx to vy
    }
}
