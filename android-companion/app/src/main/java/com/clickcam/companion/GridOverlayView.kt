package com.clickcam.companion

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

class GridOverlayView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#55FFFFFF")
        strokeWidth = resources.displayMetrics.density * 1f
        style = Paint.Style.STROKE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val thirdW = w / 3f
        val thirdH = h / 3f

        canvas.drawLine(thirdW, 0f, thirdW, h, paint)
        canvas.drawLine(thirdW * 2f, 0f, thirdW * 2f, h, paint)
        canvas.drawLine(0f, thirdH, w, thirdH, paint)
        canvas.drawLine(0f, thirdH * 2f, w, thirdH * 2f, paint)
    }
}
