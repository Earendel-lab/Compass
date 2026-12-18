package com.earendel.compass.view

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.util.AttributeSet
import android.util.TypedValue
import android.util.TypedValue.COMPLEX_UNIT_PX
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import androidx.annotation.AnyRes
import androidx.annotation.IdRes
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.content.ContextCompat
import com.earendel.compass.R
import com.earendel.compass.databinding.CompassViewBinding
import com.earendel.compass.model.Azimuth
import com.earendel.compass.util.MathUtils
import com.google.android.material.color.MaterialColors
import com.earendel.compass.model.SensorAccuracy
import android.widget.TextView
import kotlin.math.abs

private const val HAPTIC_FEEDBACK_INTERVAL = 2.0f
private const val DEGREE_SIGN = "°"

class CompassView(context: Context, attributes: AttributeSet) : ConstraintLayout(context, attributes) {

    @IdRes
    private val center = R.id.compass_rose_image

    private var lastHapticFeedbackPoint: Azimuth? = null

    private var binding: CompassViewBinding

    private val roseDrawable = DialBarsDrawable(context, DialBarsDrawable.Kind.ROSE)
    private val headingDrawable = DialBarsDrawable(context, DialBarsDrawable.Kind.HEADING)

    init {
        val layoutInflater = LayoutInflater.from(context)
        binding = CompassViewBinding.inflate(layoutInflater, this, true)
        binding.compassRoseImage.setImageDrawable(roseDrawable)
        binding.deviceHeadingIndicator.setImageDrawable(headingDrawable)
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        visibility = INVISIBLE
        updateStatusDegreesTextSize(width * getFloat(R.dimen.status_degrees_text_size_factor))
        updateStatusCardinalDirectionTextSize(width * getFloat(R.dimen.status_cardinal_direction_text_size_factor))
        updateCardinalDirectionTextSize(width * getFloat(R.dimen.cardinal_direction_text_size_factor))
        updateDegreeTextSize(width * getFloat(R.dimen.degree_text_size_factor))
    }

    fun setBarStyle(rounded: Boolean, roundnessPercent: Int) {
        val roundness = if (rounded) roundnessPercent / 100f else 0f
        roseDrawable.roundness = roundness
        headingDrawable.roundness = roundness
    }

    fun setHeadingArrow(enabled: Boolean) {
        headingDrawable.arrowHead = enabled
    }

    private fun updateStatusDegreesTextSize(textSize: Float) {
        binding.statusDegreesText.setTextSize(COMPLEX_UNIT_PX, textSize)
    }

    private fun updateStatusCardinalDirectionTextSize(textSize: Float) {
        binding.statusCardinalDirectionText.setTextSize(COMPLEX_UNIT_PX, textSize)
    }

    private fun updateCardinalDirectionTextSize(textSize: Float) {
        binding.cardinalDirectionNorthText.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.cardinalDirectionEastText.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.cardinalDirectionSouthText.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.cardinalDirectionWestText.setTextSize(COMPLEX_UNIT_PX, textSize)
    }

    private fun updateDegreeTextSize(textSize: Float) {
        binding.degree0Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree30Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree60Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree90Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree120Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree150Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree180Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree210Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree240Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree270Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree300Text.setTextSize(COMPLEX_UNIT_PX, textSize)
        binding.degree330Text.setTextSize(COMPLEX_UNIT_PX, textSize)
    }


    fun setAzimuth(value: Float) {
        val azimuth = Azimuth(value)

        updateStatusDegreesText(azimuth)
        updateStatusDirectionText(azimuth)

        val rotation = azimuth.degrees.unaryMinus()
        rotateCompassRoseImage(rotation)
        rotateCompassRoseTexts(rotation)
        updateHeadingIndicatorColor(azimuth)
        highlightCardinalDirections(azimuth)
        handleHapticFeedback(azimuth)

        val textColorPrimary = contentColor()

        binding.degree0Text.setTextColor(textColorPrimary)

        if (azimuth.degrees >= 359f || azimuth.degrees <= 1f) {
            binding.cardinalDirectionNorthText.setTextColor(ContextCompat.getColor(context, R.color.pure_white))
            binding.deviceHeadingIndicator.colorFilter = PorterDuffColorFilter(ContextCompat.getColor(context, android.R.color.holo_red_dark), PorterDuff.Mode.SRC_IN)
        } else {
            binding.cardinalDirectionNorthText.setTextColor(textColorPrimary)
            binding.deviceHeadingIndicator.clearColorFilter()
        }

        visibility = VISIBLE
    }

    private fun updateStatusDegreesText(azimuth: Azimuth) {
        binding.statusDegreesText.text = context.getString(R.string.degrees, azimuth.roundedDegrees)
        val degreeSignWidth = binding.statusDegreesText.paint.measureText(DEGREE_SIGN).toInt()
        if (binding.statusDegreesText.paddingStart != degreeSignWidth) {
            binding.statusDegreesText.setPadding(degreeSignWidth, 0, 0, 0)
        }
    }

    private fun updateStatusDirectionText(azimuth: Azimuth) {
        binding.statusCardinalDirectionText.text = context.getString(azimuth.cardinalDirection.labelResourceId)
    }

    private fun rotateCompassRoseImage(rotation: Float) {
        binding.compassRoseImage.rotation = rotation
    }

    private fun rotateCompassRoseTexts(rotation: Float) {
        val constraintSet = ConstraintSet()
        constraintSet.clone(this)

        rotateCardinalDirectionTexts(constraintSet, rotation)
        rotateDegreeTexts(constraintSet, rotation)

        constraintSet.applyTo(this)
    }

    private fun rotateCardinalDirectionTexts(constraintSet: ConstraintSet, rotation: Float) {
        val radius = calculateTextRadius(getFloat(R.dimen.cardinal_direction_text_ratio))

        constraintSet.constrainCircle(R.id.cardinal_direction_north_text, center, radius, rotation)
        constraintSet.constrainCircle(R.id.cardinal_direction_east_text, center, radius, rotation + 90)
        constraintSet.constrainCircle(R.id.cardinal_direction_south_text, center, radius, rotation + 180)
        constraintSet.constrainCircle(R.id.cardinal_direction_west_text, center, radius, rotation + 270)
    }

    private fun rotateDegreeTexts(constraintSet: ConstraintSet, rotation: Float) {
        val radius = calculateTextRadius(getFloat(R.dimen.degree_text_ratio))

        constraintSet.constrainCircle(R.id.degree_0_text, center, radius, rotation)
        constraintSet.constrainCircle(R.id.degree_30_text, center, radius, rotation + 30)
        constraintSet.constrainCircle(R.id.degree_60_text, center, radius, rotation + 60)
        constraintSet.constrainCircle(R.id.degree_90_text, center, radius, rotation + 90)
        constraintSet.constrainCircle(R.id.degree_120_text, center, radius, rotation + 120)
        constraintSet.constrainCircle(R.id.degree_150_text, center, radius, rotation + 150)
        constraintSet.constrainCircle(R.id.degree_180_text, center, radius, rotation + 180)
        constraintSet.constrainCircle(R.id.degree_210_text, center, radius, rotation + 210)
        constraintSet.constrainCircle(R.id.degree_240_text, center, radius, rotation + 240)
        constraintSet.constrainCircle(R.id.degree_270_text, center, radius, rotation + 270)
        constraintSet.constrainCircle(R.id.degree_300_text, center, radius, rotation + 300)
        constraintSet.constrainCircle(R.id.degree_330_text, center, radius, rotation + 330)
    }

    private fun highlightCardinalDirections(azimuth: Azimuth) {
        val threshold = 1.0f
        
        updateCardinalHighlight(binding.cardinalDirectionNorthText, azimuth.degrees >= 359f || azimuth.degrees <= 1f, true)
        updateCardinalHighlight(binding.cardinalDirectionEastText, isAligned(azimuth.degrees, 90f, threshold), false)
        updateCardinalHighlight(binding.cardinalDirectionSouthText, isAligned(azimuth.degrees, 180f, threshold), false)
        updateCardinalHighlight(binding.cardinalDirectionWestText, isAligned(azimuth.degrees, 270f, threshold), false)
    }

    private fun isAligned(degrees: Float, target: Float, threshold: Float): Boolean {
        val diff = abs(degrees - target)
        return diff <= threshold || diff >= (360f - threshold)
    }

    private fun updateCardinalHighlight(textView: TextView, active: Boolean, isNorth: Boolean) {
        val pureWhite = ContextCompat.getColor(context, R.color.pure_white)

        if (active) {
            val bgColor = if (isNorth) {
                ContextCompat.getColor(textView.context, android.R.color.holo_red_dark)
            } else {
                contentColor()
            }

            val textColor = if (isNorth) pureWhite else inverseColor()
            
            textView.setBackgroundResource(R.drawable.circle_highlight)
            textView.background?.setTint(bgColor)
            textView.setTextColor(textColor)
            textView.bringToFront()
        } else {
            textView.background = null
            textView.setTextColor(contentColor())
        }
    }

    private fun updateHeadingIndicatorColor(azimuth: Azimuth) {
        val color = if (azimuth.degrees >= 359f || azimuth.degrees <= 1f) {
            ContextCompat.getColor(context, android.R.color.holo_red_dark)
        } else {
            contentColor()
        }
        binding.deviceHeadingIndicator.setColorFilter(color, PorterDuff.Mode.SRC_IN)
    }

    private fun contentColor(): Int =
        MaterialColors.getColor(context, R.attr.settingsContent, android.graphics.Color.BLACK)

    private fun inverseColor(): Int =
        MaterialColors.getColor(context, R.attr.settingsContentInverse, android.graphics.Color.WHITE)

    private fun getFloat(@AnyRes id: Int): Float {
        val tempValue = TypedValue()
        resources.getValue(id, tempValue, true)
        return tempValue.float
    }

    private fun calculateTextRadius(ratio: Float): Int {
        return width / 2 - (width * ratio).toInt()
    }

    private fun handleHapticFeedback(azimuth: Azimuth) {
        lastHapticFeedbackPoint
            ?.also { checkHapticFeedback(azimuth, it) }
            ?: run { updateLastHapticFeedbackPoint(azimuth) }
    }

    private fun checkHapticFeedback(azimuth: Azimuth, lastHapticFeedbackPoint: Azimuth) {
        val boundaryStart = lastHapticFeedbackPoint - HAPTIC_FEEDBACK_INTERVAL
        val boundaryEnd = lastHapticFeedbackPoint + HAPTIC_FEEDBACK_INTERVAL

        if (!MathUtils.isAzimuthBetweenTwoPoints(azimuth, boundaryStart, boundaryEnd)) {
            updateLastHapticFeedbackPoint(azimuth)
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    private fun updateLastHapticFeedbackPoint(azimuth: Azimuth) {
        val closestIntervalPoint = MathUtils.getClosestNumberFromInterval(azimuth.degrees, HAPTIC_FEEDBACK_INTERVAL)
        lastHapticFeedbackPoint = Azimuth(closestIntervalPoint)
    }
}
