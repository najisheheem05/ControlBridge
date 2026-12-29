package io.github.controlbridge.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import io.github.controlbridge.models.GyroAxisMode
import io.github.controlbridge.models.GyroConfig
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sign

data class AxisOutput(val x: Float, val y: Float)

/**
 * Pure Kotlin processor converting raw gravity/accelerometer or gyroscope readings
 * into normalized controller axis values in [-1f, 1f], safe for unit testing.
 */
class GyroProcessor(private var config: GyroConfig) {
    private var neutralRollDeg: Float? = null
    private var neutralPitchDeg: Float? = null
    private var lastRawRollDeg: Float = 0f
    private var lastRawPitchDeg: Float = 0f

    private var smoothedX: Float = 0f
    private var smoothedY: Float = 0f
    private var filteredGravity = FloatArray(3)
    private var gravityInitialized = false

    fun updateConfig(newConfig: GyroConfig) {
        if (newConfig.axisMode != config.axisMode) {
            recenter()
            smoothedX = 0f
            smoothedY = 0f
        } else if (newConfig.lockY && !config.lockY) {
            smoothedY = 0f
        }
        config = newConfig
    }

    fun recenter() {
        neutralRollDeg = if (gravityInitialized) lastRawRollDeg else null
        neutralPitchDeg = if (gravityInitialized) lastRawPitchDeg else null
        smoothedX = 0f
        smoothedY = 0f
    }

    fun reset() {
        neutralRollDeg = null
        neutralPitchDeg = null
        gravityInitialized = false
        smoothedX = 0f
        smoothedY = 0f
        filteredGravity.fill(0f)
    }

    fun processGravityOrAccel(
        rawX: Float,
        rawY: Float,
        rawZ: Float,
        displayRotation: Int,
        lowPass: Boolean,
    ): AxisOutput {
        val gx: Float
        val gy: Float
        val gz: Float

        if (lowPass) {
            val alpha = 0.8f
            if (!gravityInitialized) {
                filteredGravity[0] = rawX
                filteredGravity[1] = rawY
                filteredGravity[2] = rawZ
            } else {
                filteredGravity[0] = alpha * filteredGravity[0] + (1f - alpha) * rawX
                filteredGravity[1] = alpha * filteredGravity[1] + (1f - alpha) * rawY
                filteredGravity[2] = alpha * filteredGravity[2] + (1f - alpha) * rawZ
            }
            gx = filteredGravity[0]
            gy = filteredGravity[1]
            gz = filteredGravity[2]
        } else {
            gx = rawX
            gy = rawY
            gz = rawZ
        }

        // Map device axes to current screen axes (X = right, Y = up, Z = out of screen)
        val (sx, sy, sz) = toScreenFrame(gx, gy, gz, displayRotation)

        val rollDeg = Math.toDegrees(atan2(sx.toDouble(), hypot(sy.toDouble(), sz.toDouble()))).toFloat()
        val pitchDeg = Math.toDegrees(atan2(sy.toDouble(), sz.toDouble())).toFloat()

        lastRawRollDeg = rollDeg
        lastRawPitchDeg = pitchDeg

        if (!gravityInitialized || neutralRollDeg == null || neutralPitchDeg == null) {
            gravityInitialized = true
            neutralRollDeg = rollDeg
            neutralPitchDeg = pitchDeg
            return AxisOutput(0f, 0f)
        }

        val maxTilt = config.maxTiltDegrees.coerceIn(5f, 80f)
        val deltaRoll = angleDeltaDeg(rollDeg, neutralRollDeg!!)
        val deltaPitch = angleDeltaDeg(pitchDeg, neutralPitchDeg!!)

        var normX = (deltaRoll / maxTilt) * config.sensitivity
        var normY = if (config.lockY) 0f else (deltaPitch / maxTilt) * config.sensitivity

        normX = applyDeadzone(normX, config.deadzone).coerceIn(-1f, 1f)
        normY = if (config.lockY) 0f else applyDeadzone(normY, config.deadzone).coerceIn(-1f, 1f)

        if (config.invertX) normX = -normX
        if (config.invertY) normY = -normY

        val smoothAlpha = 0.35f
        smoothedX += smoothAlpha * (normX - smoothedX)
        smoothedY += smoothAlpha * (normY - smoothedY)

        val outX = if (abs(smoothedX) < 0.002f && normX == 0f) 0f else smoothedX.coerceIn(-1f, 1f)
        val outY = if (config.lockY || (abs(smoothedY) < 0.002f && normY == 0f)) 0f else smoothedY.coerceIn(-1f, 1f)
        return AxisOutput(outX, outY)
    }

    fun processAngularVelocity(
        rawWx: Float,
        rawWy: Float,
        rawWz: Float,
        displayRotation: Int,
    ): AxisOutput {
        // Right-hand angular velocity mapped into screen frame
        val (swx, swy, _) = toScreenFrame(rawWx, rawWy, rawWz, displayRotation)

        // Turning phone right rotates negatively around screen +Y; tilting top up/away rotates negatively around screen +X
        val fullScaleRadPerSec = 3.0f
        var normX = (-swy / fullScaleRadPerSec) * config.sensitivity
        var normY = if (config.lockY) 0f else (-swx / fullScaleRadPerSec) * config.sensitivity

        normX = applyDeadzone(normX, config.deadzone).coerceIn(-1f, 1f)
        normY = if (config.lockY) 0f else applyDeadzone(normY, config.deadzone).coerceIn(-1f, 1f)

        if (config.invertX) normX = -normX
        if (config.invertY) normY = -normY

        val smoothAlpha = 0.45f
        smoothedX += smoothAlpha * (normX - smoothedX)
        smoothedY += smoothAlpha * (normY - smoothedY)

        val outX = if (abs(smoothedX) < 0.005f && normX == 0f) 0f else smoothedX.coerceIn(-1f, 1f)
        val outY = if (config.lockY || (abs(smoothedY) < 0.005f && normY == 0f)) 0f else smoothedY.coerceIn(-1f, 1f)
        return AxisOutput(outX, outY)
    }

    companion object {
        fun toScreenFrame(x: Float, y: Float, z: Float, displayRotation: Int): Triple<Float, Float, Float> {
            return when (displayRotation) {
                Surface.ROTATION_90 -> Triple(-y, x, z)
                Surface.ROTATION_180 -> Triple(-x, -y, z)
                Surface.ROTATION_270 -> Triple(y, -x, z)
                else -> Triple(x, y, z)
            }
        }

        fun angleDeltaDeg(current: Float, reference: Float): Float {
            var d = (current - reference) % 360f
            if (d > 180f) d -= 360f
            if (d < -180f) d += 360f
            return d
        }

        /**
         * Smoothly rescales values outside the deadzone from [deadzone..1] to [0..1]
         * so leaving the deadzone never produces a sudden jump.
         */
        fun applyDeadzone(value: Float, deadzone: Float): Float {
            val dz = deadzone.coerceIn(0f, 0.9f)
            val absVal = abs(value)
            if (absVal <= dz) return 0f
            val scaled = ((absVal - dz) / (1f - dz)).coerceIn(0f, 1f)
            return scaled * sign(value)
        }
    }
}

/**
 * Android SensorManager wrapper that feeds orientation/gyroscope events into [GyroProcessor].
 */
class GyroController(
    private val context: Context,
    initialConfig: GyroConfig,
    private val onAxisUpdate: (Float, Float) -> Unit,
) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val processor = GyroProcessor(initialConfig)
    private var config: GyroConfig = initialConfig
    private var activeSensor: Sensor? = null
    private var usingAccelerometerFallback = false
    private var running = false

    val isSensorAvailable: Boolean
        get() = resolveSensor(config.axisMode).first != null

    fun updateConfig(newConfig: GyroConfig) {
        val modeChanged = newConfig.axisMode != config.axisMode
        config = newConfig
        processor.updateConfig(newConfig)
        if (running && modeChanged) {
            stop()
            start()
        }
    }

    fun recenter() {
        processor.recenter()
        onAxisUpdate(0f, 0f)
    }

    fun start(): Boolean {
        if (running) return activeSensor != null
        val (sensor, fallbackAccel) = resolveSensor(config.axisMode)
        activeSensor = sensor
        usingAccelerometerFallback = fallbackAccel
        if (sensor == null) {
            running = false
            return false
        }
        processor.reset()
        running = sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        return running
    }

    fun stop() {
        if (running) {
            sensorManager.unregisterListener(this)
            running = false
        }
        activeSensor = null
        processor.reset()
        onAxisUpdate(0f, 0f)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (!running) return

        val rotation = currentDisplayRotation()
        val output = when (config.axisMode) {
            GyroAxisMode.TILT_STEERING -> processor.processGravityOrAccel(
                rawX = event.values[0],
                rawY = event.values[1],
                rawZ = event.values[2],
                displayRotation = rotation,
                lowPass = usingAccelerometerFallback,
            )
            GyroAxisMode.ANGULAR_VELOCITY -> processor.processAngularVelocity(
                rawWx = event.values[0],
                rawWy = event.values[1],
                rawWz = event.values[2],
                displayRotation = rotation,
            )
        }
        onAxisUpdate(output.x, output.y)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun resolveSensor(mode: GyroAxisMode): Pair<Sensor?, Boolean> {
        return when (mode) {
            GyroAxisMode.TILT_STEERING -> {
                val gravity = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
                if (gravity != null) {
                    gravity to false
                } else {
                    sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) to true
                }
            }
            GyroAxisMode.ANGULAR_VELOCITY -> {
                sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) to false
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun currentDisplayRotation(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display?.rotation ?: Surface.ROTATION_90
        } else {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            wm?.defaultDisplay?.rotation ?: Surface.ROTATION_90
        }
    }
}
