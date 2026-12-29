package com.example.carlauncher

import android.content.Context
import android.graphics.*
import android.view.View

/**
 * Custom Bluetooth Tile View drawing the exact asymmetric Bluetooth rune icon (< | >).
 */
class BluetoothTileView(context: Context, private val isDark: Boolean, private val tap: () -> Unit) : View(context) {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private var isBluetoothEnabled = false

    init {
        bgPaint.color = Color.parseColor(if (isDark) "#171D27" else "#CBD5E8")
        setOnClickListener { tap() }
    }

    fun setBluetoothEnabled(enabled: Boolean) {
        isBluetoothEnabled = enabled
        iconPaint.color = Color.parseColor(if (enabled) "#1E88E5" else if (isDark) "#94A3B8" else "#64748B")
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 1. Draw rounded card background matching app tiles
        val cornerRadius = 16f * resources.displayMetrics.density
        val rect = RectF(4f, 4f, w - 4f, h - 4f)
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)

        // 2. Draw Bluetooth rune icon centered (< | > structure)
        val strokeWidth = 3.5f * resources.displayMetrics.density
        iconPaint.strokeWidth = strokeWidth
        iconPaint.color = Color.parseColor(if (isBluetoothEnabled) "#1E88E5" else if (isDark) "#94A3B8" else "#64748B")

        val cx = w / 2f
        val cy = h / 2f
        val size = Math.min(w, h) * 0.32f

        val topY = cy - size
        val bottomY = cy + size
        val midY = cy
        val rightX = cx + size * 0.75f
        val leftX = cx - size * 0.75f
        val upperMidY = cy - size * 0.5f
        val lowerMidY = cy + size * 0.5f

        // Vertical stem line down the middle
        canvas.drawLine(cx, topY, cx, bottomY, iconPaint)

        // Top-right triangle
        canvas.drawLine(cx, topY, rightX, upperMidY, iconPaint)
        canvas.drawLine(rightX, upperMidY, cx, midY, iconPaint)

        // Bottom-right triangle
        canvas.drawLine(cx, midY, rightX, lowerMidY, iconPaint)
        canvas.drawLine(rightX, lowerMidY, cx, bottomY, iconPaint)

        // Left side '<' shape pointing to center
        canvas.drawLine(leftX, upperMidY, cx, midY, iconPaint)
        canvas.drawLine(cx, midY, leftX, lowerMidY, iconPaint)
    }
}
