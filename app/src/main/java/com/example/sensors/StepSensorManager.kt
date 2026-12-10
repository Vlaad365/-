package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StepSensorManager(context: Context) {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val prefs = appContext.getSharedPreferences("health_step_prefs", Context.MODE_PRIVATE)

    val isHardwareSensorAvailable: Boolean
        get() = stepSensor != null

    fun observeTodayHardwareSteps(): Flow<Long> = callbackFlow {
        val sensor = stepSensor
        if (sensor == null) {
            trySend(0L)
            close()
            return@callbackFlow
        }

        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val totalSinceBoot = event.values.firstOrNull()?.toLong() ?: return
                val storedDay = prefs.getString(KEY_DAY, null)
                var baseline = prefs.getLong(KEY_BASELINE, -1L)
                if (storedDay != todayKey || baseline < 0L || totalSinceBoot < baseline) {
                    baseline = totalSinceBoot
                    prefs.edit()
                        .putString(KEY_DAY, todayKey)
                        .putLong(KEY_BASELINE, baseline)
                        .apply()
                }
                trySend((totalSinceBoot - baseline).coerceAtLeast(0L))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        awaitClose { sensorManager.unregisterListener(listener) }
    }

    companion object {
        private const val KEY_DAY = "step_day"
        private const val KEY_BASELINE = "step_baseline"
    }
}
