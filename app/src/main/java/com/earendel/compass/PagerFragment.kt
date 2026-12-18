package com.earendel.compass

import android.animation.ValueAnimator
import android.graphics.drawable.AnimationDrawable
import android.os.Build
import android.os.Bundle
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.SystemClock
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.widget.ImageViewCompat
import androidx.lifecycle.Observer
import androidx.preference.PreferenceManager
import com.earendel.compass.preference.PreferenceConstants
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import kotlin.math.abs
import android.view.ViewGroup
import androidx.appcompat.widget.TooltipCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.earendel.compass.databinding.FragmentPagerBinding
import com.earendel.compass.model.SensorAccuracy
import com.earendel.compass.view.CompassViewModel
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder

private const val SENSOR_ALERT_COOLDOWN_MS = 60_000L
private const val CALIBRATION_STILL_FRAME = 4

class PagerFragment : Fragment() {

    private val compassViewModel: CompassViewModel by activityViewModels()
    private val compassMenuProvider = CompassMenuProvider()

    private var sensorSheet: BottomSheetDialog? = null
    private var scrollState = ViewPager2.SCROLL_STATE_IDLE
    private var _binding: FragmentPagerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentPagerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = CompassPagerAdapter(this)
        binding.viewPager.adapter = adapter

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                compassViewModel.pagerPage = position
                updateDots(position)
            }

            override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
                super.onPageScrolled(position, positionOffset, positionOffsetPixels)
                applyScrollingTitle(position, positionOffset)
            }

            override fun onPageScrollStateChanged(state: Int) {
                super.onPageScrollStateChanged(state)
                scrollState = state
            }
        })

        compassViewModel.sensorAccuracy.observe(viewLifecycleOwner) { maybeAutoShowSensorSheet(it) }

        compassViewModel.levelFlat.observe(viewLifecycleOwner) {
            if (scrollState == ViewPager2.SCROLL_STATE_IDLE && binding.viewPager.currentItem == 1) {
                swapTitle(getString(compassViewModel.titleRes(1)))
            }
        }

        setupMenu()
    }

    private fun setupMenu() {
        requireActivity().addMenuProvider(compassMenuProvider, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun maybeAutoShowSensorSheet(accuracy: SensorAccuracy) {
        val bad = accuracy == SensorAccuracy.UNRELIABLE
        val wasBad = compassViewModel.sensorWasBad
        compassViewModel.sensorWasBad = bad
        if (!bad || wasBad) return
        val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        if (!prefs.getBoolean(PreferenceConstants.SENSOR_ALERT_AUTO, true)) return
        val now = SystemClock.elapsedRealtime()
        if (now - compassViewModel.lastSensorAlertAt < SENSOR_ALERT_COOLDOWN_MS) return
        compassViewModel.lastSensorAlertAt = now
        showSensorSheet()
    }

    private fun showSensorSheet() {
        if (sensorSheet?.isShowing == true) return
        val dialog = BottomSheetDialog(requireContext())
        val content = LayoutInflater.from(dialog.context).inflate(R.layout.sensor_alert_dialog_view, null)
        val observer = Observer<SensorAccuracy> { renderSensorSheet(content, it) }
        compassViewModel.sensorAccuracy.observe(viewLifecycleOwner, observer)
        content.findViewById<View>(R.id.sensor_sheet_button).setOnClickListener { dialog.dismiss() }
        val animation = content.findViewById<ImageView>(R.id.sensor_sheet_animation).drawable as? AnimationDrawable
        content.post { playCalibrationAnimation(animation) }
        dialog.setOnDismissListener {
            animation?.stop()
            compassViewModel.sensorAccuracy.removeObserver(observer)
            sensorSheet = null
        }
        dialog.setOnShowListener {
            dialog.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundResource(R.drawable.sheet_background)
            dialog.behavior.skipCollapsed = true
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
        dialog.setContentView(content)
        sensorSheet = dialog
        dialog.show()
    }

    private fun playCalibrationAnimation(animation: AnimationDrawable?) {
        animation ?: return
        val animationsEnabled = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()
        if (animationsEnabled) {
            animation.start()
        } else {
            // Respect "remove animations": show the frame with the phone held up instead of looping.
            animation.selectDrawable(CALIBRATION_STILL_FRAME)
        }
    }

    private fun renderSensorSheet(content: View, accuracy: SensorAccuracy) {
        val tint = MaterialColors.getColor(content.context, accuracy.iconTintAttributeResourceId, Color.GRAY)
        content.findViewById<ImageView>(R.id.sensor_sheet_icon).apply {
            setImageResource(accuracy.iconResourceId)
            ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(tint))
        }
        content.findViewById<TextView>(R.id.sensor_sheet_title).setText(accuracy.textResourceId)
        content.findViewById<TextView>(R.id.sensor_sheet_body).setText(
            when (accuracy) {
                SensorAccuracy.HIGH, SensorAccuracy.MEDIUM -> R.string.sensor_sheet_good
                SensorAccuracy.LOW -> R.string.sensor_sheet_low
                SensorAccuracy.UNRELIABLE, SensorAccuracy.NO_CONTACT -> R.string.sensor_sheet_bad
            }
        )
    }

    private fun titleView(): TextView = requireActivity().findViewById(R.id.toolbar_title)

    private fun applyScrollingTitle(position: Int, offset: Float) {
        val titleView = titleView()
        titleView.animate().cancel()
        val showNext = offset >= 0.5f
        val text = getString(compassViewModel.titleRes(if (showNext) position + 1 else position))
        if (titleView.text.toString() != text) titleView.text = text
        val distance = resources.getDimension(R.dimen.title_slide_distance)
        titleView.alpha = abs(1f - 2f * offset)
        titleView.translationY = 0f
        titleView.translationX = (if (showNext) 1f - offset else -offset) * distance
    }

    private fun swapTitle(text: String) {
        val titleView = titleView()
        if (titleView.text.toString() == text) return
        val distance = resources.getDimension(R.dimen.title_swap_distance)
        titleView.animate().cancel()
        titleView.animate()
            .alpha(0f)
            .translationY(-distance)
            .setDuration(120)
            .withEndAction {
                titleView.text = text
                titleView.translationY = distance
                titleView.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(180)
                    .start()
            }
            .start()
    }

    private fun updateDots(position: Int) {
        binding.dot1.setImageResource(if (position == 0) R.drawable.active_dot else R.drawable.inactive_dot)
        binding.dot2.setImageResource(if (position == 1) R.drawable.active_dot else R.drawable.inactive_dot)
    }

    override fun onDestroyView() {
        sensorSheet?.dismiss()
        sensorSheet = null
        super.onDestroyView()
        _binding = null
    }

    private inner class CompassPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {
        override fun getItemCount(): Int = 2
        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> CompassFragment()
                else -> InclinometerFragment()
            }
        }
    }

    private inner class CompassMenuProvider : MenuProvider {

        private var optionsMenu: Menu? = null

        override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
            menuInflater.inflate(R.menu.menu_compass, menu)
            optionsMenu = menu

            val sensorItem = menu.findItem(R.id.action_sensor_status)
            sensorItem.actionView?.apply {
                setOnClickListener { onMenuItemSelected(sensorItem) }
                TooltipCompat.setTooltipText(this, getString(R.string.sensor_status))
            }

            compassViewModel.sensorAccuracy.observe(viewLifecycleOwner) { updateSensorStatusIcon(it) }
        }

        private fun updateSensorStatusIcon(sensorAccuracy: SensorAccuracy) {
            val menuItem = optionsMenu?.findItem(R.id.action_sensor_status) ?: return

            val actionView = menuItem.actionView ?: return
            actionView.contentDescription = getString(sensorAccuracy.textResourceId)
            actionView.findViewById<ImageView>(R.id.sensor_indicator_icon)?.apply {
                setImageResource(sensorAccuracy.iconResourceId)
                val tint = MaterialColors.getColor(this, sensorAccuracy.iconTintAttributeResourceId)
                ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(tint))
            }
        }

        override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
            return when (menuItem.itemId) {
                R.id.action_sensor_status -> {
                    showSensorSheet()
                    true
                }

                R.id.action_settings -> {
                    showSettings()
                    true
                }

                else -> false
            }
        }

        private fun showSettings() {
            findNavController().navigate(R.id.action_PagerFragment_to_SettingsFragment)
        }
    }
}
