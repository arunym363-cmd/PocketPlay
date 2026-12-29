package com.pocketplay.arcade.input

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Optional on-screen Virtual Joystick (left) + Action Buttons (right).
 * Hidden by default; toggled via a small corner icon during gameplay.
 * Touches outside the controls pass through to GameSurfaceView.
 */
class VirtualControlsOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface KeyListener {
        fun onKeyStateChanged(keyCode: Int, pressed: Boolean)
    }

    var keyListener: KeyListener? = null

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(90, 255, 255, 255)
        style = Paint.Style.FILL
    }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(170, 255, 255, 255)
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        textAlign = Paint.Align.CENTER
    }

    private var stickCenterX = 0f
    private var stickCenterY = 0f
    private var stickRadius = 110f
    private var knobX = 0f
    private var knobY = 0f
    private var stickPointerId = MotionEvent.INVALID_POINTER_ID

    private data class ActionBtn(
        val label: String,
        val keyCode: Int,
        var cx: Float = 0f,
        var cy: Float = 0f,
        var radius: Float = 62f,
        var pointerId: Int = MotionEvent.INVALID_POINTER_ID
    )

    private val buttons = listOf(
        ActionBtn("A", KeyEvent.KEYCODE_SPACE),
        ActionBtn("B", KeyEvent.KEYCODE_ENTER),
        ActionBtn("ESC", KeyEvent.KEYCODE_ESCAPE)
    )

    private val activeDirs = mutableSetOf<Int>()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        stickCenterX = w * 0.14f
        stickCenterY = h * 0.72f
        knobX = stickCenterX
        knobY = stickCenterY

        buttons[0].apply { cx = w * 0.88f; cy = h * 0.74f }
        buttons[1].apply { cx = w * 0.77f; cy = h * 0.82f }
        buttons[2].apply { cx = w * 0.90f; cy = h * 0.54f; radius = 48f }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawCircle(stickCenterX, stickCenterY, stickRadius, basePaint)
        canvas.drawCircle(knobX, knobY, stickRadius * 0.42f, knobPaint)

        for (btn in buttons) {
            val paint = if (btn.pointerId != MotionEvent.INVALID_POINTER_ID) knobPaint else basePaint
            canvas.drawCircle(btn.cx, btn.cy, btn.radius, paint)
            canvas.drawText(btn.label, btn.cx, btn.cy + 12f, textPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val idx = event.actionIndex
        val pid = event.getPointerId(idx)
        val x = event.getX(idx)
        val y = event.getY(idx)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (hypot(x - stickCenterX, y - stickCenterY) <= stickRadius * 1.3f) {
                    stickPointerId = pid
                    updateStick(x, y)
                    return true
                }
                for (btn in buttons) {
                    if (hypot(x - btn.cx, y - btn.cy) <= btn.radius * 1.2f) {
                        btn.pointerId = pid
                        keyListener?.onKeyStateChanged(btn.keyCode, true)
                        invalidate()
                        return true
                    }
                }
                return false // Let GameSurfaceView handle Direct Touch outside overlay controls
            }

            MotionEvent.ACTION_MOVE -> {
                val sIdx = event.findPointerIndex(stickPointerId)
                if (sIdx != -1) {
                    updateStick(event.getX(sIdx), event.getY(sIdx))
                    return true
                }
                return false
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                if (pid == stickPointerId) {
                    stickPointerId = MotionEvent.INVALID_POINTER_ID
                    knobX = stickCenterX
                    knobY = stickCenterY
                    releaseDirections()
                    invalidate()
                    return true
                }
                for (btn in buttons) {
                    if (btn.pointerId == pid) {
                        btn.pointerId = MotionEvent.INVALID_POINTER_ID
                        keyListener?.onKeyStateChanged(btn.keyCode, false)
                        invalidate()
                        return true
                    }
                }
                return false
            }
        }
        return false
    }

    private fun updateStick(x: Float, y: Float) {
        val dx = x - stickCenterX
        val dy = y - stickCenterY
        val dist = hypot(dx, dy)
        if (dist > stickRadius) {
            val angle = atan2(dy, dx)
            knobX = stickCenterX + cos(angle) * stickRadius
            knobY = stickCenterY + sin(angle) * stickRadius
        } else {
            knobX = x
            knobY = y
        }

        val threshold = stickRadius * 0.3f
        val wanted = mutableSetOf<Int>()
        if (dy < -threshold) wanted.add(KeyEvent.KEYCODE_W)
        if (dy > threshold) wanted.add(KeyEvent.KEYCODE_S)
        if (dx < -threshold) wanted.add(KeyEvent.KEYCODE_A)
        if (dx > threshold) wanted.add(KeyEvent.KEYCODE_D)

        for (code in activeDirs - wanted) keyListener?.onKeyStateChanged(code, false)
        for (code in wanted - activeDirs) keyListener?.onKeyStateChanged(code, true)
        activeDirs.clear()
        activeDirs.addAll(wanted)
        invalidate()
    }

    private fun releaseDirections() {
        for (code in activeDirs) keyListener?.onKeyStateChanged(code, false)
        activeDirs.clear()
    }
}
