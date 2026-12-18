package com.earendel.compass.preference

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.preference.PreferenceManager
import com.earendel.compass.model.AppNightMode
import androidx.core.content.edit

private const val TAG = "PreferenceStore"

class PreferenceStore(context: Context, lifecycle: Lifecycle) {

    val trueNorth = MutableLiveData<Boolean>()
    val hapticFeedback = MutableLiveData<Boolean>()
    val isRotationEnabled = MutableLiveData<Boolean>()
    val roundedBars = MutableLiveData<Boolean>()
    val barRoundness = MutableLiveData<Int>()
    val headingArrow = MutableLiveData<Boolean>()
    val hideTitle = MutableLiveData<Boolean>()
    val nightMode = MutableLiveData<AppNightMode>()
    val accessLocationPermissionRequested = MutableLiveData<Boolean>()

    private val preferenceStoreLifecycleObserver = PreferenceStoreLifecycleObserver()

    private val sharedPreferenceChangeListener = SharedPreferenceChangeListener()

    private val trueNorthObserver = getTrueNorthObserver()
    private val hapticFeedbackObserver = getHapticFeedbackObserver()
    private val isRotationEnabledObserver = getIsRotationEnabledObserver()
    private val roundedBarsObserver = getRoundedBarsObserver()
    private val barRoundnessObserver = getBarRoundnessObserver()
    private val headingArrowObserver = getHeadingArrowObserver()
    private val hideTitleObserver = getHideTitleObserver()
    private val nightModeObserver = getNightModeObserver()
    private val accessLocationPermissionRequestedObserver = getAccessLocationPermissionRequestedObserver()

    private val sharedPreferences: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

    init {
        updateTrueNorth()
        updateHapticFeedback()
        updateIsRotationEnabled()
        updateRoundedBars()
        updateBarRoundness()
        updateHeadingArrow()
        updateHideTitle()
        updateNightMode()
        updateAccessLocationPermissionRequested()

        lifecycle.addObserver(preferenceStoreLifecycleObserver)
    }

    private inner class PreferenceStoreLifecycleObserver : DefaultLifecycleObserver {

        override fun onCreate(owner: LifecycleOwner) {
            trueNorth.observeForever(trueNorthObserver)
            hapticFeedback.observeForever(hapticFeedbackObserver)
            isRotationEnabled.observeForever(isRotationEnabledObserver)
            roundedBars.observeForever(roundedBarsObserver)
            barRoundness.observeForever(barRoundnessObserver)
            headingArrow.observeForever(headingArrowObserver)
            hideTitle.observeForever(hideTitleObserver)
            nightMode.observeForever(nightModeObserver)
            accessLocationPermissionRequested.observeForever(accessLocationPermissionRequestedObserver)

            sharedPreferences.registerOnSharedPreferenceChangeListener(sharedPreferenceChangeListener)
        }

        override fun onDestroy(owner: LifecycleOwner) {
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(sharedPreferenceChangeListener)

            trueNorth.removeObserver(trueNorthObserver)
            hapticFeedback.removeObserver(hapticFeedbackObserver)
            isRotationEnabled.removeObserver(isRotationEnabledObserver)
            roundedBars.removeObserver(roundedBarsObserver)
            barRoundness.removeObserver(barRoundnessObserver)
            headingArrow.removeObserver(headingArrowObserver)
            hideTitle.removeObserver(hideTitleObserver)
            nightMode.removeObserver(nightModeObserver)
            accessLocationPermissionRequested.removeObserver(accessLocationPermissionRequestedObserver)
        }
    }

    private inner class SharedPreferenceChangeListener : SharedPreferences.OnSharedPreferenceChangeListener {
        override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
            when (key) {
                PreferenceConstants.TRUE_NORTH -> updateTrueNorth()
                PreferenceConstants.HAPTIC_FEEDBACK -> updateHapticFeedback()
                PreferenceConstants.IS_ROTATION_ENABLED -> updateIsRotationEnabled()
                PreferenceConstants.ROUNDED_BARS -> updateRoundedBars()
                PreferenceConstants.BAR_ROUNDNESS -> updateBarRoundness()
                PreferenceConstants.HEADING_ARROW -> updateHeadingArrow()
                PreferenceConstants.HIDE_TITLE -> updateHideTitle()
                PreferenceConstants.NIGHT_MODE -> updateNightMode()
                PreferenceConstants.ACCESS_LOCATION_PERMISSION_REQUESTED -> {
                    updateAccessLocationPermissionRequested()
                }
            }
        }
    }

    private fun updateTrueNorth() {
        val storedValue = sharedPreferences.getBoolean(PreferenceConstants.TRUE_NORTH, false)
        if (trueNorth.value != storedValue) {
            trueNorth.value = storedValue
        }
    }

    private fun updateHapticFeedback() {
        val storedValue = sharedPreferences.getBoolean(PreferenceConstants.HAPTIC_FEEDBACK, true)
        if (hapticFeedback.value != storedValue) {
            hapticFeedback.value = storedValue
        }
    }

    private fun updateIsRotationEnabled() {
        val storedValue = sharedPreferences.getBoolean(PreferenceConstants.IS_ROTATION_ENABLED, true)
        if (isRotationEnabled.value != storedValue) {
            isRotationEnabled.value = storedValue
        }
    }


    private fun updateRoundedBars() {
        val storedValue = sharedPreferences.getBoolean(PreferenceConstants.ROUNDED_BARS, false)
        if (roundedBars.value != storedValue) {
            roundedBars.value = storedValue
        }
    }

    private fun updateBarRoundness() {
        val storedValue = sharedPreferences.getInt(PreferenceConstants.BAR_ROUNDNESS, PreferenceConstants.BAR_ROUNDNESS_DEFAULT)
        if (barRoundness.value != storedValue) {
            barRoundness.value = storedValue
        }
    }

    private fun updateHeadingArrow() {
        val storedValue = sharedPreferences.getBoolean(PreferenceConstants.HEADING_ARROW, true)
        if (headingArrow.value != storedValue) {
            headingArrow.value = storedValue
        }
    }

    private fun updateHideTitle() {
        val storedValue = sharedPreferences.getBoolean(PreferenceConstants.HIDE_TITLE, false)
        if (hideTitle.value != storedValue) {
            hideTitle.value = storedValue
        }
    }

    private fun updateNightMode() {
        val storedNightMode = sharedPreferences
            .getString(PreferenceConstants.NIGHT_MODE, AppNightMode.FOLLOW_SYSTEM.preferenceValue)
            ?.let { AppNightMode.forPreferenceValue(it) }
            ?: run { AppNightMode.FOLLOW_SYSTEM }

        if (nightMode.value != storedNightMode) {
            nightMode.value = storedNightMode
        }
    }

    private fun updateAccessLocationPermissionRequested() {
        val storedValue =
            sharedPreferences.getBoolean(PreferenceConstants.ACCESS_LOCATION_PERMISSION_REQUESTED, false)
        if (accessLocationPermissionRequested.value != storedValue) {
            accessLocationPermissionRequested.value = storedValue
        }
    }

    private fun getTrueNorthObserver(): (t: Boolean) -> Unit = {
        sharedPreferences.edit {
            putBoolean(PreferenceConstants.TRUE_NORTH, it)
        }
        Log.d(TAG, "Persisted trueNorth: $it")
    }

    private fun getHapticFeedbackObserver(): (t: Boolean) -> Unit = {
        sharedPreferences.edit {
            putBoolean(PreferenceConstants.HAPTIC_FEEDBACK, it)
        }
        Log.d(TAG, "Persisted hapticFeedback: $it")
    }

    private fun getIsRotationEnabledObserver(): (t: Boolean) -> Unit = {
        sharedPreferences.edit {
            putBoolean(PreferenceConstants.IS_ROTATION_ENABLED, it)
        }
        Log.d(TAG, "Persisted isRotationEnabled: $it")
    }


    private fun getRoundedBarsObserver(): (t: Boolean) -> Unit = {
        sharedPreferences.edit {
            putBoolean(PreferenceConstants.ROUNDED_BARS, it)
        }
        Log.d(TAG, "Persisted roundedBars: $it")
    }

    private fun getBarRoundnessObserver(): (t: Int) -> Unit = {
        sharedPreferences.edit {
            putInt(PreferenceConstants.BAR_ROUNDNESS, it)
        }
        Log.d(TAG, "Persisted barRoundness: $it")
    }

    private fun getHeadingArrowObserver(): (t: Boolean) -> Unit = {
        sharedPreferences.edit {
            putBoolean(PreferenceConstants.HEADING_ARROW, it)
        }
        Log.d(TAG, "Persisted headingArrow: $it")
    }

    private fun getHideTitleObserver(): (t: Boolean) -> Unit = {
        sharedPreferences.edit {
            putBoolean(PreferenceConstants.HIDE_TITLE, it)
        }
        Log.d(TAG, "Persisted hideTitle: $it")
    }

    private fun getNightModeObserver(): (t: AppNightMode) -> Unit = {
        sharedPreferences.edit {
            putString(PreferenceConstants.NIGHT_MODE, it.preferenceValue)
        }
        Log.d(TAG, "Persisted nightMode: $it")
    }

    private fun getAccessLocationPermissionRequestedObserver(): (t: Boolean) -> Unit = {
        sharedPreferences.edit {
            putBoolean(PreferenceConstants.ACCESS_LOCATION_PERMISSION_REQUESTED, it)
        }
        Log.d(TAG, "Persisted accessLocationPermissionRequested: $it")
    }
}
