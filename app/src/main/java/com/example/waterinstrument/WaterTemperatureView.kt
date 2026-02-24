package com.example.waterinstrument

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import androidx.core.graphics.toColorInt

class WaterTemperatureView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(4f)
        color = "#55FFFFFF".toColorInt()
    }

    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        color = Color.WHITE
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = dp(20f)
        textAlign = Paint.Align.CENTER
    }

    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = "#3348B3FF".toColorInt()
    }

    private val wavePath = Path()
    private val circlePath = Path()
    private val rect = RectF()

    private var radius = 0f

    private var phase = 0f
    private var waveAnimator: ValueAnimator? = null

    private var maxTemperature = 100f
    private var temperature = 50f

    init {
        startWaveAnimation()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        waveAnimator?.cancel()
    }

    fun setTemperature(value: Float) {
        temperature = value.coerceIn(0f, maxTemperature)
        invalidate()
    }

    fun setMaxTemperature(value: Float) {
        maxTemperature = value.coerceAtLeast(1f)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        var newWidthSpec = widthMeasureSpec
        if (widthMode != MeasureSpec.EXACTLY) {
            val defaultSize = dp(200f).toInt()
            newWidthSpec = MeasureSpec.makeMeasureSpec(defaultSize, MeasureSpec.EXACTLY)
        }
        val width = MeasureSpec.getSize(newWidthSpec)
        val height = width
        super.onMeasure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val left = paddingLeft.toFloat()
        val top = paddingTop.toFloat()
        val right = (w - paddingRight).toFloat()
        val bottom = (h - paddingBottom).toFloat()
        rect.set(left, top, right, bottom)
        radius = min(rect.width(), rect.height()) / 2f
        circlePath.reset()
        circlePath.addCircle(
            rect.centerX(),
            rect.centerY(),
            radius - circlePaint.strokeWidth / 2f,
            Path.Direction.CW
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (radius <= 0f) return

        val cx = rect.centerX()
        val cy = rect.centerY()

        canvas.drawPath(circlePath, circlePaint)
        drawTicks(canvas, cx, cy)
        drawWave(canvas)
        drawCenterText(canvas, cx, cy)
    }

    private fun drawTicks(canvas: Canvas, cx: Float, cy: Float) {
        val outerR = radius - dp(4f)
        val innerLong = outerR - dp(12f)
        val innerShort = outerR - dp(8f)
        val total = 60
        for (i in 0 until total) {
            val angle = Math.toRadians((360.0 / total * i - 90))
            val isMajor = i % 5 == 0
            val inner = if (isMajor) innerLong else innerShort
            val sx = cx + inner * cos(angle).toFloat()
            val sy = cy + inner * sin(angle).toFloat()
            val ex = cx + outerR * cos(angle).toFloat()
            val ey = cy + outerR * sin(angle).toFloat()
            canvas.drawLine(sx, sy, ex, ey, tickPaint)
        }
    }

    private fun drawWave(canvas: Canvas) {
        val saveCount = canvas.save()
        canvas.clipPath(circlePath)
        val width = rect.width()
        val height = rect.height()
        val levelRatio = temperature / maxTemperature
        val baseY = rect.bottom - height * levelRatio

        val amplitude = height * 0.03f
        val waveLength = width / 1.5f

        wavePath.reset()
        wavePath.moveTo(rect.left, rect.bottom)
        var x = rect.left
        while (x <= rect.right) {
            val omega = 2 * Math.PI / waveLength
            val y = (baseY + amplitude * sin(omega * (x - rect.left) + phase)).toFloat()
            wavePath.lineTo(x, y)
            x += 4f
        }
        wavePath.lineTo(rect.right, rect.bottom)
        wavePath.close()
        canvas.drawPath(wavePath, wavePaint)
        canvas.restoreToCount(saveCount)
    }

    private fun drawCenterText(canvas: Canvas, cx: Float, cy: Float) {
        val text = "${temperature.toInt()}°C"
        val fm = textPaint.fontMetrics
        val baseline = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, cx, baseline, textPaint)
    }

    private fun startWaveAnimation() {
        if (waveAnimator != null) return
        waveAnimator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
            duration = 2000L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun dp(value: Float): Float {
        return value * resources.displayMetrics.density
    }
}

