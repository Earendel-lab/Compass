package com.earendel.compass

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.preference.PreferenceManager
import com.earendel.compass.model.AppNightMode
import com.earendel.compass.preference.PreferenceConstants
import com.earendel.compass.view.CustomToggleSwitch
import com.earendel.compass.view.TapbarSliderView

class SettingsFragment : Fragment() {

    private val themeModes = listOf(
        AppNightMode.FOLLOW_SYSTEM,
        AppNightMode.NO,
        AppNightMode.YES
    )

    private val themeRows = listOf(R.id.row_theme_auto, R.id.row_theme_light, R.id.row_theme_dark)
    private val themeRadios = listOf(R.id.radio_theme_auto, R.id.radio_theme_light, R.id.radio_theme_dark)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_settings_modern, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())

        setupThemeRows(view, prefs.getString(PreferenceConstants.NIGHT_MODE, PreferenceConstants.NIGHT_MODE_VALUE_FOLLOW_SYSTEM))
        setupToggle(view, R.id.switch_true_north, PreferenceConstants.TRUE_NORTH, false)
        setupToggle(view, R.id.switch_haptic, PreferenceConstants.HAPTIC_FEEDBACK, true)
        setupToggle(view, R.id.switch_rotation, PreferenceConstants.IS_ROTATION_ENABLED, true)
        setupToggle(view, R.id.switch_sensor_alert, PreferenceConstants.SENSOR_ALERT_AUTO, true)
        setupToggle(view, R.id.switch_hide_title, PreferenceConstants.HIDE_TITLE, false)
        setupToggle(view, R.id.switch_arrow_head, PreferenceConstants.HEADING_ARROW, true)
        setupRoundedBars(view, prefs)
        setupLanguage(view)

        view.findViewById<View>(R.id.third_party_link).setOnClickListener {
            findNavController().navigate(R.id.action_SettingsFragment_to_ThirdPartyLicensesFragment)
        }
        bindLink(view, R.id.author_link, "https://earendel.pages.dev")
        bindLink(view, R.id.source_code_link, "https://github.com/Earendel-lab/Compass")
        bindLink(view, R.id.license_link, "https://www.gnu.org/licenses/gpl-3.0.txt")

        view.findViewById<TextView>(R.id.version_text).text = BuildConfig.VERSION_NAME

        view.post { settleBackgrounds(view) }
    }

    private fun setupLanguage(view: View) {
        view.findViewById<TextView>(R.id.language_value).text =
            AppLanguages.name(requireContext(), AppLanguages.selected())
        view.findViewById<View>(R.id.row_language).setOnClickListener {
            findNavController().navigate(R.id.action_SettingsFragment_to_LanguageFragment)
        }
    }

    private fun settleBackgrounds(view: View) {
        view.background?.jumpToCurrentState()
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) settleBackgrounds(view.getChildAt(index))
        }
    }

    private fun setupRoundedBars(view: View, prefs: SharedPreferences) {
        val toggle = view.findViewById<CustomToggleSwitch>(R.id.switch_rounded_bars)
        val row = view.findViewById<View>(R.id.row_rounded_bars)
        val sliderCard = view.findViewById<View>(R.id.slider_card)
        val slider = view.findViewById<TapbarSliderView>(R.id.slider_roundness)
        val valueText = view.findViewById<TextView>(R.id.roundness_value)
        val container = view.findViewById<ViewGroup>(R.id.settings_content)

        fun render(rounded: Boolean, animate: Boolean) {
            if (animate) {
                TransitionManager.beginDelayedTransition(container, AutoTransition().setDuration(220))
            }
            sliderCard.visibility = if (rounded) View.VISIBLE else View.GONE
            row.setBackgroundResource(if (rounded) R.drawable.segment_middle else R.drawable.segment_bottom)
            row.background?.jumpToCurrentState()
        }

        val roundness = prefs.getInt(PreferenceConstants.BAR_ROUNDNESS, PreferenceConstants.BAR_ROUNDNESS_DEFAULT)
        slider.hapticsEnabled = prefs.getBoolean(PreferenceConstants.HAPTIC_FEEDBACK, true)
        slider.setValue(roundness)
        valueText.text = getString(R.string.percent_value, roundness)
        slider.setOnValueChangeListener {
            valueText.text = getString(R.string.percent_value, it)
            prefs.edit { putInt(PreferenceConstants.BAR_ROUNDNESS, it) }
        }
        slider.setOnValueChangeFinishedListener {
            if (slider.value == 0) {
                toggle.setChecked(false)
                prefs.edit { putBoolean(PreferenceConstants.ROUNDED_BARS, false) }
                render(false, true)
            }
        }

        val rounded = prefs.getBoolean(PreferenceConstants.ROUNDED_BARS, false)
        toggle.setChecked(rounded)
        render(rounded, false)
        toggle.setOnCheckedChangeListener { checked ->
            if (checked && slider.value == 0) {
                slider.setValue(PreferenceConstants.BAR_ROUNDNESS_DEFAULT)
                valueText.text = getString(R.string.percent_value, PreferenceConstants.BAR_ROUNDNESS_DEFAULT)
                prefs.edit { putInt(PreferenceConstants.BAR_ROUNDNESS, PreferenceConstants.BAR_ROUNDNESS_DEFAULT) }
            }
            prefs.edit { putBoolean(PreferenceConstants.ROUNDED_BARS, checked) }
            render(checked, true)
        }
    }

    private fun setupToggle(view: View, id: Int, key: String, default: Boolean) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        val toggle = view.findViewById<CustomToggleSwitch>(id)
        toggle.setChecked(prefs.getBoolean(key, default))
        toggle.setOnCheckedChangeListener { checked ->
            prefs.edit { putBoolean(key, checked) }
        }
    }

    private fun setupThemeRows(view: View, storedValue: String?) {
        val selected = themeModes.indexOf(
            storedValue?.let { AppNightMode.forPreferenceValue(it) } ?: AppNightMode.FOLLOW_SYSTEM
        )
        themeRows.forEachIndexed { index, rowId ->
            updateRadio(view.findViewById(themeRadios[index]), index == selected, false)
            view.findViewById<View>(rowId).setOnClickListener { selectTheme(view, index) }
        }
    }

    private fun selectTheme(view: View, index: Int) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        val mode = themeModes[index]
        if (prefs.getString(PreferenceConstants.NIGHT_MODE, null) == mode.preferenceValue) return
        themeRadios.forEachIndexed { position, radioId ->
            updateRadio(view.findViewById(radioId), position == index, true)
        }
        prefs.edit { putString(PreferenceConstants.NIGHT_MODE, mode.preferenceValue) }
        AppCompatDelegate.setDefaultNightMode(mode.systemValue)
    }

    private fun updateRadio(radio: ImageView, selected: Boolean, animate: Boolean) {
        radio.setImageResource(if (selected) R.drawable.ic_radio_selected else R.drawable.ic_radio_unselected)
        val scale = if (selected) 1.15f else 1f
        if (animate) {
            radio.animate()
                .scaleX(scale)
                .scaleY(scale)
                .setDuration(350)
                .setInterpolator(OvershootInterpolator(2f))
                .start()
        } else {
            radio.scaleX = scale
            radio.scaleY = scale
        }
    }

    private fun bindLink(view: View, id: Int, url: String) {
        view.findViewById<View>(id).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
}
