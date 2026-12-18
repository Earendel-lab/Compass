package com.earendel.compass.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

class DialBarsDrawable(context: Context, private val kind: Kind) : Drawable() {

    enum class Kind { ROSE, HEADING }

    private val density = context.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val primaryColor = resolveColor(context, android.R.attr.textColorPrimary)
    private val secondaryColor = resolveColor(context, android.R.attr.textColorSecondary)
    private val headingColor = resolveColor(context, androidx.appcompat.R.attr.colorPrimary)

    var arrowHead = true
        set(value) {
            if (field != value) {
                field = value
                invalidateSelf()
            }
        }

    var roundness = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidateSelf()
            }
        }

    override fun draw(canvas: Canvas) {
        val scale = bounds.width() / VIEWPORT
        canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(scale, scale)
        when (kind) {
            Kind.ROSE -> drawRose(canvas)
            Kind.HEADING -> drawHeading(canvas)
        }
        canvas.restore()
    }

    private fun drawRose(canvas: Canvas) {
        val widthFactor = 1f + WIDTH_GAIN * roundness
        for (index in 0 until TICK_COUNT) {
            val major = index % MAJOR_EVERY == 0
            val width = (if (major) MAJOR_WIDTH else MINOR_WIDTH) * widthFactor
            val top = if (major) MAJOR_TOP else MINOR_TOP
            rect.set(CENTER - width / 2f, top, CENTER + width / 2f, TICK_BOTTOM)
            val radius = roundness * width / 2f
            paint.color = if (major) primaryColor else secondaryColor
            canvas.save()
            canvas.rotate(index * TICK_STEP_DEGREES, CENTER, CENTER)
            canvas.drawRoundRect(rect, radius, radius, paint)
            canvas.restore()
        }
    }

    private fun drawHeading(canvas: Canvas) {
        val radius = roundness * HEADING_WIDTH / 2f
        paint.color = headingColor
        paint.style = Paint.Style.FILL
        val shaftTop = if (arrowHead) ARROW_TIP + 3f else HEADING_TOP
        rect.set(CENTER - HEADING_WIDTH / 2f, shaftTop, CENTER + HEADING_WIDTH / 2f, TICK_BOTTOM)
        canvas.drawRoundRect(rect, radius, radius, paint)
        if (!arrowHead) return
        for (angle in floatArrayOf(-ARROW_ANGLE, ARROW_ANGLE)) {
            rect.set(CENTER - HEADING_WIDTH / 2f, ARROW_TIP, CENTER + HEADING_WIDTH / 2f, ARROW_TIP + ARROW_ARM_LENGTH)
            canvas.save()
            canvas.rotate(angle, CENTER, ARROW_TIP + HEADING_WIDTH / 2f)
            canvas.drawRoundRect(rect, radius, radius, paint)
            canvas.restore()
        }
    }

    override fun getIntrinsicWidth(): Int = (VIEWPORT * density).toInt()

    override fun getIntrinsicHeight(): Int = (VIEWPORT * density).toInt()

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    override fun getColorFilter(): ColorFilter? = paint.colorFilter

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private fun resolveColor(context: Context, attr: Int): Int {
        val array = context.obtainStyledAttributes(intArrayOf(attr))
        try {
            return array.getColorStateList(0)?.defaultColor ?: Color.WHITE
        } finally {
            array.recycle()
        }
    }

    private companion object {
        const val VIEWPORT = 200f
        const val CENTER = 100f
        const val TICK_COUNT = 180
        const val MAJOR_EVERY = 15
        const val TICK_STEP_DEGREES = 2f
        const val MAJOR_TOP = 17f
        const val MINOR_TOP = 20f
        const val TICK_BOTTOM = 27f
        const val MAJOR_WIDTH = 2f
        const val MINOR_WIDTH = 1f
        const val WIDTH_GAIN = 0.5f
        const val HEADING_TOP = 2f
        const val HEADING_WIDTH = 4f
        const val ARROW_TIP = 3f
        const val ARROW_ARM_LENGTH = 13f
        const val ARROW_ANGLE = 45f
    }
}
