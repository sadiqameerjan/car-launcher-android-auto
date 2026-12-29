package com.example.carlauncher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Speedometer Gauge View matching the reference image:
 * - Max speed: 160 km/h
 * - "0" at bottom-left, "160" at bottom-right
 * - Clean tick dashes along the track (no intermediate numbers)
 * - Red warning zone on the right arc
 * - Centered digital speed readout with single zero ("0") when stopped and dynamic sizing for triple digits
 * - Shorter non-overlapping needle
 */
class SpeedometerView(context: Context, private val isDark: Boolean) : View(context) {

    private var displayedSpeed = 0f
    private var animator: ValueAnimator? = null
    private var hasGpsFix = true

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val redZonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#E74C3C")
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    init {
        bgPaint.color = Color.parseColor(if (isDark) "#171D27" else "#CBD5E8")
        trackPaint.color = Color.parseColor(if (isDark) "#2A3441" else "#B0C0D8")
        tickPaint.color = Color.parseColor(if (isDark) "#475569" else "#94A3B8")
    }

    fun setSpeed(speedKmh: Float) {
        val target = speedKmh.coerceIn(0f, 160f)
        animator?.cancel()
        animator = ValueAnimator.ofFloat(displayedSpeed, target).apply {
            duration = 1000L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                displayedSpeed = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun setGpsStatus(hasFix: Boolean) {
        hasGpsFix = hasFix
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 1. Background card
        val cornerRadius = 16f * resources.displayMetrics.density
        val rect = RectF(4f, 4f, w - 4f, h - 4f)
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)

        // 2. Centered Dial
        val cx = w / 2f
        val cy = h / 2f
        val radius = Math.min(w, h) * 0.40f

        val startAngle = 135f
        val sweepAngle = 270f
        val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

        val trackWidth = 10f * resources.displayMetrics.density
        trackPaint.strokeWidth = trackWidth
        redZonePaint.strokeWidth = trackWidth

        // Draw background track
        canvas.drawArc(arcRect, startAngle, sweepAngle, false, trackPaint)

        // Draw red zone on the right (last 25% of sweep)
        val redZoneStart = startAngle + sweepAngle * 0.75f
        val redZoneSweep = sweepAngle * 0.25f
        canvas.drawArc(arcRect, redZoneStart, redZoneSweep, false, redZonePaint)

        // Draw tick dashes along the track (every 10 km/h from 0 to 160)
        for (i in 0..16) {
            val v = i * 10f
            val fraction = v / 160f
            val angleDeg = startAngle + fraction * sweepAngle
            val rad = Math.toRadians(angleDeg.toDouble())

            val innerR = radius - trackWidth / 2f - 6f
            val outerR = radius - trackWidth / 2f - 2f
            val x1 = cx + (innerR * cos(rad)).toFloat()
            val y1 = cy + (innerR * sin(rad)).toFloat()
            val x2 = cx + (outerR * cos(rad)).toFloat()
            val y2 = cy + (outerR * sin(rad)).toFloat()

            tickPaint.strokeWidth = if (i % 2 == 0) 3f else 1.5f
            canvas.drawLine(x1, y1, x2, y2, tickPaint)
        }

        // Draw "0" at bottom-left and "160" at bottom-right
        labelPaint.textSize = 13f * resources.displayMetrics.scaledDensity
        labelPaint.color = Color.parseColor(if (isDark) "#94A3B8" else "#64748B")

        val labelRadius = radius + 14f * resources.displayMetrics.density

        // "0" position (at startAngle = 135°)
        val zeroRad = Math.toRadians(startAngle.toDouble())
        val zeroX = cx + (labelRadius * cos(zeroRad)).toFloat()
        val zeroY = cy + (labelRadius * sin(zeroRad)).toFloat() + 4f
        canvas.drawText("0", zeroX, zeroY, labelPaint)

        // "160" position (at startAngle + sweepAngle = 405°)
        val maxAngle = startAngle + sweepAngle
        val maxRad = Math.toRadians(maxAngle.toDouble())
        val maxX = cx + (labelRadius * cos(maxRad)).toFloat()
        val maxY = cy + (labelRadius * sin(maxRad)).toFloat() + 4f
        canvas.drawText("160", maxX, maxY, labelPaint)

        // 3. Shorter Needle pointing to current speed
        val speedFraction = displayedSpeed / 160f
        val needleDeg = startAngle + speedFraction * sweepAngle
        val needleRad = Math.toRadians(needleDeg.toDouble())

        val innerStartR = 36f * resources.displayMetrics.density
        val outerEndR = radius - trackWidth / 2f - 8f
        val startX = cx + (innerStartR * cos(needleRad)).toFloat()
        val startY = cy + (innerStartR * sin(needleRad)).toFloat()
        val endX = cx + (outerEndR * cos(needleRad)).toFloat()
        val endY = cy + (outerEndR * sin(needleRad)).toFloat()

        val needleLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor(if (isDark) "#E6ECF5" else "#101828")
        }
        canvas.drawLine(startX, startY, endX, endY, needleLinePaint)

        // 4. Digital Speed Readout in exact Center (single "0" when stopped, dynamic text sizing for triple digits)
        val speedInt = Math.round(displayedSpeed)
        val speedText = "$speedInt"
        val textSizeSp = if (speedInt >= 100) 36f else 42f

        textPaint.color = Color.parseColor(if (isDark) "#E6ECF5" else "#101828")
        textPaint.textSize = textSizeSp * resources.displayMetrics.scaledDensity
        canvas.drawText(speedText, cx, cy + 4f, textPaint)

        textPaint.textSize = 13f * resources.displayMetrics.scaledDensity
        textPaint.color = Color.parseColor(if (isDark) "#94A3B8" else "#64748B")
        canvas.drawText(if (hasGpsFix) "km/h" else "Searching...", cx, cy + 24f, textPaint)
    }
}
