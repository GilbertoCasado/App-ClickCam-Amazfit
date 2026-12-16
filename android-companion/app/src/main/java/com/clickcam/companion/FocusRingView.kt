package com.clickcam.companion

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

class FocusRingView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F5B841")
        strokeWidth = resources.displayMetrics.density * 2f
        style = Paint.Style.STROKE
    }

    private var ringX = -1f
    private var ringY = -1f
    private val halfSizePx = resources.displayMetrics.density * 30f
    private val hideRunnable = Runnable {
        animate().alpha(0f).setDuration(250L).withEndAction {
            visibility = GONE
        }.start()
    }

    init {
        visibility = GONE
    }

    fun showAt(x: Float, y: Float) {
        removeCallbacks(hideRunnable)
        animate().cancel()
        ringX = x
        ringY = y
        alpha = 1f
        visibility = VISIBLE
        scaleX = 1.25f
        scaleY = 1.25f
        invalidate()
        animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
        postDelayed(hideRunnable, 1100L)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (ringX < 0f || ringY < 0f) return
        val r = resources.displayMetrics.density * 8f
        canvas.drawRoundRect(
            ringX - halfSizePx,
            ringY - halfSizePx,
            ringX + halfSizePx,
            ringY + halfSizePx,
            r,
            r,
            paint
        )
    }
}
