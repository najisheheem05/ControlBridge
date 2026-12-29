package io.github.controlbridge

import android.view.Surface
import io.github.controlbridge.input.GyroProcessor
import io.github.controlbridge.models.AnalogStickElement
import io.github.controlbridge.models.GameTemplate
import io.github.controlbridge.models.GyroAxisMode
import io.github.controlbridge.models.GyroConfig
import io.github.controlbridge.models.GyroTarget
import io.github.controlbridge.models.Profile
import io.github.controlbridge.profile.ProfileStorage
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GyroControllerTest {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Test
    fun initialProfilesContainStandardAndGyroWithLeftStickDisabled() {
        val profiles = ProfileStorage.createInitialProfiles()
        assertEquals(2, profiles.size)

        val standard = profiles[0]
        assertEquals("Default", standard.name)
        assertFalse(standard.gyro.enabled)
        assertTrue(standard.layout.elements.filterIsInstance<AnalogStickElement>().first().enabled)

        val gyro = profiles[1]
        assertEquals("Gyro", gyro.name)
        assertTrue(gyro.gyro.enabled)
        assertEquals(GyroTarget.LEFT_STICK, gyro.gyro.target)
        assertFalse(gyro.layout.elements.filterIsInstance<AnalogStickElement>().first().enabled)
    }

    @Test
    fun createFromGyroTemplateDisablesLeftJoystick() {
        val profile = ProfileStorage.createFromTemplate(GameTemplate.GYRO, "Racing")
        assertEquals("Racing", profile.name)
        assertTrue(profile.gyro.enabled)
        assertFalse(profile.layout.elements.filterIsInstance<AnalogStickElement>().first().enabled)
    }

    @Test
    fun gyroConfigSerializationRoundTripAndDefault() {
        val original = ProfileStorage.createGyroProfile("Tilt").copy(
            gyro = GyroConfig(
                enabled = true,
                target = GyroTarget.RIGHT_STICK,
                axisMode = GyroAxisMode.ANGULAR_VELOCITY,
                sensitivity = 1.8f,
                maxTiltDegrees = 45f,
                deadzone = 0.1f,
                invertX = true,
                invertY = false,
                lockY = true,
            )
        )
        val decoded = json.decodeFromString<Profile>(json.encodeToString(original))
        assertEquals(original.gyro, decoded.gyro)

        // Ensure legacy profile JSON missing "gyro" still deserializes with gyro disabled
        val legacyJson = """{"name":"Legacy","layout":{"name":"Legacy","elements":[]}}"""
        val legacyDecoded = json.decodeFromString<Profile>(legacyJson)
        assertFalse(legacyDecoded.gyro.enabled)
    }

    @Test
    fun tiltSteeringRightAndLeftInRotation90() {
        val processor = GyroProcessor(
            GyroConfig(
                enabled = true,
                axisMode = GyroAxisMode.TILT_STEERING,
                maxTiltDegrees = 30f,
                deadzone = 0f,
                sensitivity = 1f,
            )
        )

        // Flat initial calibration reading
        val neutral = processor.processGravityOrAccel(0f, 0f, 9.81f, Surface.ROTATION_90, lowPass = false)
        assertEquals(0f, neutral.x, 0.001f)
        assertEquals(0f, neutral.y, 0.001f)

        // Steer RIGHT in ROTATION_90: earpiece rises, USB drops -> gy < 0 -> screen sx = -gy > 0
        val right = processor.processGravityOrAccel(0f, -4.9f, 8.5f, Surface.ROTATION_90, lowPass = false)
        assertTrue("Expected positive X when steering right, got ${right.x}", right.x > 0.1f)

        processor.recenter()
        processor.reset()
        processor.processGravityOrAccel(0f, 0f, 9.81f, Surface.ROTATION_90, lowPass = false)

        // Steer LEFT in ROTATION_90: USB rises, earpiece drops -> gy > 0 -> screen sx = -gy < 0
        val left = processor.processGravityOrAccel(0f, 4.9f, 8.5f, Surface.ROTATION_90, lowPass = false)
        assertTrue("Expected negative X when steering left, got ${left.x}", left.x < -0.1f)
    }

    @Test
    fun tiltSteeringRightInRotation270MatchesDirection() {
        val processor = GyroProcessor(
            GyroConfig(
                enabled = true,
                axisMode = GyroAxisMode.TILT_STEERING,
                maxTiltDegrees = 30f,
                deadzone = 0f,
                sensitivity = 1f,
            )
        )
        processor.processGravityOrAccel(0f, 0f, 9.81f, Surface.ROTATION_270, lowPass = false)
        // Steer RIGHT in ROTATION_270: USB (left side) rises, earpiece (right side) drops -> gy > 0 -> sx = +gy > 0
        val right = processor.processGravityOrAccel(0f, 4.9f, 8.5f, Surface.ROTATION_270, lowPass = false)
        assertTrue("Expected positive X when steering right in ROTATION_270, got ${right.x}", right.x > 0.1f)
    }

    @Test
    fun lockYAndInvertFlagsWork() {
        val processor = GyroProcessor(
            GyroConfig(
                enabled = true,
                axisMode = GyroAxisMode.TILT_STEERING,
                maxTiltDegrees = 30f,
                deadzone = 0f,
                invertX = true,
                lockY = true,
            )
        )
        processor.processGravityOrAccel(0f, 0f, 9.81f, Surface.ROTATION_90, lowPass = false)
        val out = processor.processGravityOrAccel(4.0f, -4.9f, 7.5f, Surface.ROTATION_90, lowPass = false)
        assertTrue("Expected negative X with invertX=true, got ${out.x}", out.x < 0f)
        assertEquals(0f, out.y, 0.0001f)
    }

    @Test
    fun deadzoneAndAngleWrapBehavior() {
        assertEquals(0f, GyroProcessor.applyDeadzone(0.05f, 0.1f), 0.0001f)
        assertEquals(0f, GyroProcessor.applyDeadzone(-0.1f, 0.1f), 0.0001f)
        assertEquals(0.5f, GyroProcessor.applyDeadzone(0.55f, 0.1f), 0.001f)
        assertEquals(-1f, GyroProcessor.applyDeadzone(-1f, 0.1f), 0.0001f)

        assertEquals(10f, GyroProcessor.angleDeltaDeg(-175f, 175f), 0.001f)
        assertEquals(-10f, GyroProcessor.angleDeltaDeg(175f, -175f), 0.001f)
    }

    @Test
    fun angularVelocityModeTurnsRightPositive() {
        val processor = GyroProcessor(
            GyroConfig(
                enabled = true,
                axisMode = GyroAxisMode.ANGULAR_VELOCITY,
                deadzone = 0f,
                sensitivity = 1f,
            )
        )
        // In ROTATION_90, turning right has negative angular velocity around screen +Y (phone +X) -> rawWx < 0
        val out = processor.processAngularVelocity(-2.0f, 0f, 0f, Surface.ROTATION_90)
        assertTrue("Expected positive X for turning right, got ${out.x}", out.x > 0.1f)
    }

    @Test
    fun switchingFromNormalToXOnlyClearsYAxis() {
        val processor = GyroProcessor(
            GyroConfig(
                enabled = true,
                axisMode = GyroAxisMode.TILT_STEERING,
                maxTiltDegrees = 30f,
                deadzone = 0f,
                lockY = false,
            )
        )
        processor.processGravityOrAccel(0f, 0f, 9.81f, Surface.ROTATION_90, lowPass = false)
        val normal = processor.processGravityOrAccel(4.9f, -4.9f, 7.0f, Surface.ROTATION_90, lowPass = false)
        assertTrue("Expected non-zero Y in normal mode, got ${normal.y}", normal.y != 0f)

        processor.updateConfig(
            GyroConfig(
                enabled = true,
                axisMode = GyroAxisMode.TILT_STEERING,
                maxTiltDegrees = 30f,
                deadzone = 0f,
                lockY = true,
            )
        )
        val xOnly = processor.processGravityOrAccel(4.9f, -4.9f, 7.0f, Surface.ROTATION_90, lowPass = false)
        assertTrue("Expected non-zero X in X-only mode, got ${xOnly.x}", xOnly.x > 0f)
        assertEquals(0f, xOnly.y, 0.0001f)
    }
}
