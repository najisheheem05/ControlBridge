package io.github.controlbridge.models

import kotlinx.serialization.Serializable

@Serializable
enum class GyroTarget {
    LEFT_STICK,
    RIGHT_STICK,
}

@Serializable
enum class GyroAxisMode {
    TILT_STEERING,
    ANGULAR_VELOCITY,
}

@Serializable
data class GyroConfig(
    val enabled: Boolean = false,
    val target: GyroTarget = GyroTarget.LEFT_STICK,
    val axisMode: GyroAxisMode = GyroAxisMode.TILT_STEERING,
    val sensitivity: Float = 1.0f,
    val maxTiltDegrees: Float = 30f,
    val deadzone: Float = 0.06f,
    val invertX: Boolean = false,
    val invertY: Boolean = false,
    val lockY: Boolean = false,
)
