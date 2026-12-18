package com.earendel.compass.view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import com.google.android.material.color.MaterialColors
import com.earendel.compass.R
import kotlin.math.abs
import kotlin.math.roundToInt

class TapbarSliderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var minValue = 0
    var maxValue = 100
    var stepInterval = 10
    var hapticsEnabled = true

    private var fraction = 0f
    private var thumbProgress = 0f
    private var thumbAnimator: ValueAnimator? = null
    private var onValueChange: ((Int) -> Unit)? = null
    private var onValueChangeFinished: (() -> Unit)? = null

    private var dragBase = 0f
    private var dragOriginX = 0f
    private var lastLandmark = Int.MIN_VALUE
    private var atBoundary = false

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    private val corners = FloatArray(8)

    private val thumbColor = MaterialColors.getColor(context, R.attr.settingsContent, Color.BLACK)
    private val activeColor = MaterialColors.getColor(context, R.attr.settingsContent, Color.BLACK)
    private val inactiveColor = MaterialColors.getColor(context, R.attr.settingsTrack, Color.LTGRAY)
    private val stopColor = MaterialColors.getColor(context, R.attr.settingsMuted, Color.GRAY)

    private val trackHeight = 16f * density
    private val thumbWidth = 4f * density
    private val thumbPressedWidth = 2f * density
    private val thumbHeight = 44f * density
    private val gap = 6f * density
    private val outerCorner = 8f * density
    private val innerCorner = 2f * density
    private val stopSize = 4f * density
    private val jumpThreshold = 28f * density

    val value: Int
        get() = (minValue + fraction * (maxValue - minValue)).roundToInt()

    fun setValue(newValue: Int) {
        fraction = toFraction(newValue)
        invalidate()
    }

    fun setOnValueChangeListener(listener: (Int) -> Unit) {
        onValueChange = listener
    }

    fun setOnValueChangeFinishedListener(listener: () -> Unit) {
        onValueChangeFinished = listener
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, thumbHeight.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val span = (width - thumbWidth).coerceAtLeast(1f)
        val currentThumbWidth = thumbWidth + (thumbPressedWidth - thumbWidth) * thumbProgress
        val centerX = thumbWidth / 2f + span * fraction
        val centerY = height / 2f
        val top = centerY - trackHeight / 2f
        val bottom = centerY + trackHeight / 2f

        val activeEnd = centerX - currentThumbWidth / 2f - gap
        if (activeEnd > 0f) {
            drawTrack(canvas, 0f, top, activeEnd, bottom, outerStart = true, color = activeColor)
        }

        val inactiveStart = centerX + currentThumbWidth / 2f + gap
        if (inactiveStart < width) {
            drawTrack(canvas, inactiveStart, top, width.toFloat(), bottom, outerStart = false, color = inactiveColor)
            val stopCenter = width - trackHeight / 2f
            if (stopCenter - stopSize / 2f > inactiveStart) {
                paint.style = Paint.Style.FILL
                paint.color = stopColor
                canvas.drawCircle(stopCenter, centerY, stopSize / 2f, paint)
            }
        }

        rect.set(centerX - currentThumbWidth / 2f, centerY - thumbHeight / 2f, centerX + currentThumbWidth / 2f, centerY + thumbHeight / 2f)
        paint.style = Paint.Style.FILL
        paint.color = thumbColor
        canvas.drawRoundRect(rect, currentThumbWidth / 2f, currentThumbWidth / 2f, paint)
    }

    private fun drawTrack(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, outerStart: Boolean, color: Int) {
        val startCorner = if (outerStart) outerCorner else innerCorner
        val endCorner = if (outerStart) innerCorner else outerCorner
        corners[0] = startCorner
        corners[1] = startCorner
        corners[2] = endCorner
        corners[3] = endCorner
        corners[4] = endCorner
        corners[5] = endCorner
        corners[6] = startCorner
        corners[7] = startCorner
        rect.set(left, top, right, bottom)
        path.reset()
        path.addRoundRect(rect, corners, Path.Direction.CW)
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawPath(path, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val span = (width - thumbWidth).coerceAtLeast(1f)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val center = thumbWidth / 2f + span * fraction
                dragBase = fraction
                dragOriginX = event.x
                if (abs(event.x - center) > jumpThreshold) {
                    dragBase = ((event.x - thumbWidth / 2f) / span).coerceIn(0f, 1f)
                    applyFraction(dragBase)
                }
                animateThumb(1f)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                applyFraction((dragBase + (event.x - dragOriginX) / span).coerceIn(0f, 1f))
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                animateThumb(0f)
                if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
                onValueChangeFinished?.invoke()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()

    private fun applyFraction(newFraction: Float) {
        val previous = value
        fraction = newFraction
        invalidate()
        val current = value
        if (current != previous) {
            performTick(current)
            onValueChange?.invoke(current)
        }
    }

    private fun performTick(current: Int) {
        if (!hapticsEnabled) return
        val atEdge = current <= minValue || current >= maxValue
        if (atEdge) {
            if (!atBoundary) {
                atBoundary = true
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            return
        }
        atBoundary = false
        val landmark = current / stepInterval
        if (landmark != lastLandmark) {
            lastLandmark = landmark
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    private fun animateThumb(target: Float) {
        thumbAnimator?.cancel()
        thumbAnimator = ValueAnimator.ofFloat(thumbProgress, target).apply {
            duration = 120
            addUpdateListener {
                thumbProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun toFraction(newValue: Int): Float {
        val range = (maxValue - minValue).coerceAtLeast(1)
        return ((newValue - minValue).toFloat() / range).coerceIn(0f, 1f)
    }
}
