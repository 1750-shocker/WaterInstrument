package com.example.waterinstrument

import android.animation.Animator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.RectF
import android.icu.text.DecimalFormat
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.core.graphics.toColorInt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class MyWaterInstrumentView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var temperature = 50f
    private var centerPosition = Point()
    private var radius = 0f
    private var mSmallRadius = 0f
    private var smallRadius = 0f
    private var mStartAngle = 120f //圆弧起始角度
    private var mSweepAngle = 300f //圆弧划过的角度
    private var targetAngle = 0f //刻度的角度
    private var totalAngle = 0f

    //刻度圆环
    private var mDegreeCirPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        color = Color.WHITE
        strokeCap = Paint.Cap.ROUND
    }
    private var mDegreeLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeWidth = dp(2f)
    } //刻度线
    private var mCurPercent = 0f //总进度
    private var mCurTemperature = "0.0"
    private var mDecimalFormat = DecimalFormat("0.0")

    private var mWaveUpValue = 0

    private var waveShift = 0f
    private var waveAnimator: ValueAnimator? = null

    private val mSmallCirclePaint = Paint()
    private val mSmallCircleBorderPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1f)
        color = Color.WHITE
        alpha = 65
    }
    private var mSmallOval = RectF()

    private var mFirstWaterLine: FloatArray? = null
    private var mSecondWaterLine: FloatArray? = null

    private val mRectF = RectF()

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

    private var angleAnimator: ValueAnimator? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startWaveAnimation()
    }

    override fun onDetachedFromWindow() {
        waveAnimator?.cancel()
        waveAnimator = null
        angleAnimator?.cancel()
        angleAnimator = null
        super.onDetachedFromWindow()
    }

    private fun startWaveAnimation() {
        waveAnimator?.cancel()
        waveAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                waveShift = animator.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        var newWidthMeasureSpec = widthMeasureSpec

        if (widthMode != MeasureSpec.EXACTLY) {
            newWidthMeasureSpec = MeasureSpec.makeMeasureSpec(
                dp(200f).toInt(),
                MeasureSpec.EXACTLY
            )
        }
        val width: Int = MeasureSpec.getSize(newWidthMeasureSpec) - paddingLeft - paddingRight
        val height = width
        centerPosition.x = width / 2
        centerPosition.y = height / 2
        radius = width / 2f
        mSmallRadius = radius - 95f
        mRectF.set(0f, 0f, width.toFloat(), height.toFloat())
        mSmallOval = RectF(
            mRectF.left + 95f,
            mRectF.top + 95f,
            mRectF.right - 95f,
            mRectF.bottom - 95f
        )
        mFirstWaterLine = FloatArray(width)
        mSecondWaterLine = FloatArray(width)

        super.onMeasure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
        )
    }



    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        //画圆环
        canvas.drawArc(
            mRectF.left + 2f, mRectF.top + 2f, mRectF.right - 2f, mRectF.bottom - 2f,
            mStartAngle, mSweepAngle, false, mDegreeCirPaint
        )
        //画刻度线
        drawDegreeLine(canvas)
        //文字背景的小圆
        val evaluateColor = evaluateColor(mCurPercent, Color.GREEN, Color.RED)
        drawSmallCircle(canvas, evaluateColor)
        drawWaterWave(canvas, evaluateColor)
        drawTemperatureText(canvas)

    }

    private fun drawWaterWave(canvas: Canvas, color: Int) {
        val len = mRectF.width().toInt()
        val mCycleFactorW = (2 * PI / len).toFloat()

        if (mFirstWaterLine == null || mFirstWaterLine?.size != len) {
            mFirstWaterLine = FloatArray(len)
        }
        if (mSecondWaterLine == null || mSecondWaterLine?.size != len) {
            mSecondWaterLine = FloatArray(len)
        }

        val phase = waveShift * 2 * PI.toFloat()

        for (i in 0 until len) {
            mFirstWaterLine!![i] = (10 * sin(mCycleFactorW * i + phase) - mWaveUpValue).toFloat()
            mSecondWaterLine!![i] = (15 * sin(mCycleFactorW * i + phase + 10f) - mWaveUpValue).toFloat()
        }

        canvas.save()
        val path = Path()
        path.addCircle(len / 2f, len / 2f, mSmallRadius, Path.Direction.CCW)
        canvas.clipPath(path)
        path.reset()

        canvas.translate(0f, centerPosition.y + mSmallRadius)

        mSmallCirclePaint.color = color
        // In Java version, it doesn't set alpha explicitly here, so it's opaque (alpha 255)
        // But drawSmallCircle sets it to 65. If we want it to be visible as water, maybe 65 is too low?
        // Java code: mSmallCirclePaint.setColor(color) -> resets alpha to 255 (if color is opaque).
        // So we keep it opaque.

        for (i in 0 until len) {
            canvas.drawLine(i.toFloat(), mFirstWaterLine!![i], i.toFloat(), len.toFloat(), mSmallCirclePaint)
        }
        for (i in 0 until len) {
            canvas.drawLine(i.toFloat(), mSecondWaterLine!![i], i.toFloat(), len.toFloat(), mSmallCirclePaint)
        }

        canvas.restore()
    }

    private fun drawSmallCircle(canvas: Canvas, color: Int) {
        mSmallCirclePaint.setColor(color)
        mSmallCirclePaint.alpha = 65
        canvas.drawCircle(
            centerPosition.x.toFloat(),
            centerPosition.y.toFloat(),
            mSmallRadius,
            mSmallCirclePaint
        )
        //画小圆边框
        canvas.drawArc(mSmallOval, 0f, 360f, false, mSmallCircleBorderPaint)
    }

    private fun drawTemperatureText(canvas: Canvas) {
        textPaint.textSize = mSmallRadius / 6f
        canvas.drawText(
            "当前温度",
            centerPosition.x.toFloat(),
            centerPosition.y - mSmallRadius / 2f,
            textPaint
        )
        textPaint.textSize = mSmallRadius / 2f
        canvas.drawText(
            mCurTemperature,
            centerPosition.x.toFloat(),
            centerPosition.y + mSmallRadius / 4f,
            textPaint
        )
        textPaint.textSize = mSmallRadius / 6f
        canvas.drawText(
            "℃",
            centerPosition.x.toFloat() + (mSmallRadius / 1.5f),
            centerPosition.y.toFloat(),
            textPaint
        )
    }

    private fun drawDegreeLine(canvas: Canvas) {
        canvas.save()
        //移动画布
        canvas.translate(radius, radius)
        //旋转坐标系，需要确定旋转角度
        canvas.rotate(30f)
        //每次旋转的角度
        val rotateAngle = mSweepAngle / 50
        //累计叠加的角度
        var currentAngle = 0f
        for (i in 0..50) {
            if (currentAngle <= targetAngle && targetAngle != 0f) {
                //计算累计划过的刻度百分比
                val percent = currentAngle / mSweepAngle
                //动态设置颜色
                val evaluateColor = evaluateColor(percent, Color.GREEN, Color.RED)
                mDegreeLinePaint.setColor(evaluateColor)
                canvas.drawLine(0f, radius - 4f, 0f, radius - 36f, mDegreeLinePaint)
                //画过的角度进行叠加
                currentAngle += rotateAngle
            } else {
                mDegreeLinePaint.setColor(Color.WHITE)
                canvas.drawLine(0f, radius - 4f, 0f, radius - 36f, mDegreeLinePaint)
            }
            //画完一个刻度就要旋转一下
            canvas.rotate(rotateAngle)
        }
        //用完归还
        canvas.restore()
    }

    private fun dp(value: Float): Float {
        return value * resources.displayMetrics.density
    }

    fun setTemperature(value: Float) {
        val clamped = value.coerceIn(0f, 100f)
        temperature = clamped
        angleAnimator?.cancel()
        val startAngle = targetAngle.coerceIn(0f, mSweepAngle)
        totalAngle = (clamped / 100f) * mSweepAngle
        if (startAngle == totalAngle) {
            return
        }
        angleAnimator = ValueAnimator.ofFloat(startAngle, totalAngle).apply {
            duration = 1500L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                val angle = animator.animatedValue as Float
                targetAngle = angle
                val percent = if (mSweepAngle == 0f) 0f else angle / mSweepAngle
                mCurPercent = percent
                mCurTemperature =
                    mDecimalFormat.format(percent * 100) ?: (percent * 100).toString()
                mWaveUpValue = (percent * (mSmallRadius * 2f)).toInt()
                invalidate()
            }
            start()
        }
    }

    /*fun setTemperature(value: Float) {
        temperature = value.coerceIn(0f, 100f)
        invalidate()
    }*/

    //百分比计算颜色
    private fun evaluateColor(fraction: Float, startValue: Int, endValue: Int): Int {
        val startA = (startValue shr 24) and 0xff
        val startR = (startValue shr 16) and 0xff
        val startG = (startValue shr 8) and 0xff
        val startB = startValue and 0xff

        val endA = (endValue shr 24) and 0xff
        val endR = (endValue shr 16) and 0xff
        val endG = (endValue shr 8) and 0xff
        val endB = endValue and 0xff

        return ((startA + (fraction * (endA - startA)).toInt()) shl 24) or
                ((startR + (fraction * (endR - startR)).toInt()) shl 16) or
                ((startG + (fraction * (endG - startG)).toInt()) shl 8) or
                ((startB + (fraction * (endB - startB)).toInt()))
    }
}
