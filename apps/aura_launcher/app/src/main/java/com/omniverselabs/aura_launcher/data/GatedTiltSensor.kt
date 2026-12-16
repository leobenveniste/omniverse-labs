package com.omniverselabs.aura_launcher.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class TiltOffset(
    val xDeg: Float = 0f,
    val yDeg: Float = 0f
)

/**
 * Gated TYPE_ROTATION_VECTOR listener:
 * - Registers ONLY on touch-down (SENSOR_DELAY_GAME ~50Hz) and unregisters immediately on UP/CANCEL.
 * - Applies a lightweight low-pass filter (alpha = 0.18f) to eliminate walking bounce/tremors.
 * - Enforces a 12-degree angular dead-zone before committing displacement.
 */
class GatedTiltSensor(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val _tilt = MutableStateFlow(TiltOffset())
    val tilt: StateFlow<TiltOffset> = _tilt.asStateFlow()

    private var active = false
    private var basePitchDeg: Float? = null
    private var baseRollDeg: Float? = null
    private var filteredPitch = 0f
    private var filteredRoll = 0f

    fun onTouchDown() {
        if (active || rotationSensor == null) return
        active = true
        basePitchDeg = null
        baseRollDeg = null
        filteredPitch = 0f
        filteredRoll = 0f
        sensorManager?.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun onTouchRelease() {
        if (!active) return
        active = false
        sensorManager?.unregisterListener(this)
        _tilt.value = TiltOffset(0f, 0f)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!active || event?.sensor?.type != Sensor.TYPE_ROTATION_VECTOR) return
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
        SensorManager.getOrientation(rotMatrix, orientation)

        val pitchDeg = Math.toDegrees(orientation[1].toDouble()).toFloat()
        val rollDeg = Math.toDegrees(orientation[2].toDouble()).toFloat()

        if (basePitchDeg == null || baseRollDeg == null) {
            basePitchDeg = pitchDeg
            baseRollDeg = rollDeg
            return
        }

        val deltaPitch = pitchDeg - (basePitchDeg ?: 0f)
        val deltaRoll = rollDeg - (baseRollDeg ?: 0f)

        filteredPitch = lowPass(filteredPitch, deltaPitch)
        filteredRoll = lowPass(filteredRoll, deltaRoll)

        _tilt.value = TiltOffset(
            xDeg = applyDeadZone(filteredRoll, DEAD_ZONE_DEG),
            yDeg = applyDeadZone(filteredPitch, DEAD_ZONE_DEG)
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        const val ALPHA = 0.18f
        const val DEAD_ZONE_DEG = 12f

        fun lowPass(previous: Float, current: Float, alpha: Float = ALPHA): Float {
            return previous + alpha * (current - previous)
        }

        fun applyDeadZone(value: Float, deadZone: Float = DEAD_ZONE_DEG): Float {
            return if (abs(value) < deadZone) 0f
            else if (value > 0f) value - deadZone
            else value + deadZone
        }
    }
}
