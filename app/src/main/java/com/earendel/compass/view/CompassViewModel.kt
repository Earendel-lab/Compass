package com.earendel.compass.view

import android.location.Location
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.earendel.compass.R
import com.earendel.compass.model.Azimuth
import com.earendel.compass.model.LocationStatus
import com.earendel.compass.model.SensorAccuracy

class CompassViewModel : ViewModel() {

    val azimuth = MutableLiveData<Azimuth>()
    val sensorAccuracy = MutableLiveData(SensorAccuracy.NO_CONTACT)
    val trueNorth = MutableLiveData(false)
    val hapticFeedback = MutableLiveData(true)
    val isRotationEnabled = MutableLiveData(true)
    val location = MutableLiveData<Location>()
    val locationStatus = MutableLiveData(LocationStatus.NOT_PRESENT)
    val levelFlat = MutableLiveData(true)
    var pagerPage = 0
    var sensorWasBad = false
    var lastSensorAlertAt = 0L

    fun titleRes(page: Int): Int = when {
        page <= 0 -> R.string.compass
        levelFlat.value == false -> R.string.angle_title
        else -> R.string.level_title
    }
}
