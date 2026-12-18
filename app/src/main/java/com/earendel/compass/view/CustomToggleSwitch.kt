package com.earendel.compass.view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.google.android.material.color.MaterialColors
import com.earendel.compass.R

class CustomToggleSwitch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isChecked = false
    private var progress = 0f
    private var animator: ValueAnimator? = null
    private var onCheckedChangeListener: ((Boolean) -> Unit)? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = RectF()

    private val contentColor = MaterialColors.getColor(context, R.attr.settingsContent, Color.BLACK)
    private val cardColor = MaterialColors.getColor(context, R.attr.settingsCard, Color.WHITE)
    private val offColor = MaterialColors.getColor(context, R.attr.settingsSwitchOff, Color.GRAY)

    private val trackHeightDp = 32f
    private val trackWidthDp = 52f
    private val thumbRadiusMinDp = 11.4f
    private val thumbRadiusMaxDp = 12f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val trackColor = if (isChecked) contentColor else offColor

        val inset = 1f.dpToPx()
        bounds.set(inset, inset, width - inset, height - inset)
        val radius = bounds.height() / 2

        paint.style = Paint.Style.FILL
        paint.color = trackColor
        canvas.drawRoundRect(bounds, radius, radius, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f.dpToPx()
        paint.color = trackColor
        canvas.drawRoundRect(bounds, radius, radius, paint)

        val thumbRadius = (thumbRadiusMinDp + (thumbRadiusMaxDp - thumbRadiusMinDp) * progress).dpToPx()
        val start = height / 2f
        val thumbX = start + (width - start * 2) * progress

        paint.style = Paint.Style.FILL
        paint.color = if (isChecked) cardColor else contentColor
        canvas.drawCircle(thumbX, height / 2f, thumbRadius, paint)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = trackWidthDp.dpToPx().toInt()
        val desiredHeight = trackHeightDp.dpToPx().toInt()

        val width = when (MeasureSpec.getMode(widthMeasureSpec)) {
            MeasureSpec.EXACTLY -> MeasureSpec.getSize(widthMeasureSpec)
            MeasureSpec.AT_MOST -> minOf(MeasureSpec.getSize(widthMeasureSpec), desiredWidth)
            else -> desiredWidth
        }

        val height = when (MeasureSpec.getMode(heightMeasureSpec)) {
            MeasureSpec.EXACTLY -> MeasureSpec.getSize(heightMeasureSpec)
            MeasureSpec.AT_MOST -> minOf(MeasureSpec.getSize(heightMeasureSpec), desiredHeight)
            else -> desiredHeight
        }

        setMeasuredDimension(width, height)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_MOVE -> return true
            MotionEvent.ACTION_UP -> {
                performClick()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        toggle()
        return super.performClick()
    }

    fun toggle() {
        isChecked = !isChecked
        animateTo(if (isChecked) 1f else 0f)
        onCheckedChangeListener?.invoke(isChecked)
    }

    fun setChecked(checked: Boolean) {
        animator?.cancel()
        isChecked = checked
        progress = if (checked) 1f else 0f
        invalidate()
    }

    fun isChecked(): Boolean = isChecked

    fun setOnCheckedChangeListener(listener: (Boolean) -> Unit) {
        onCheckedChangeListener = listener
    }

    private fun animateTo(target: Float) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(progress, target).apply {
            duration = 300
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun Float.dpToPx(): Float = this * resources.displayMetrics.density
}
