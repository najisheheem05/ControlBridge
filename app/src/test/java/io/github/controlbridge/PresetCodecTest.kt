package io.github.controlbridge

import io.github.controlbridge.models.ButtonElement
import io.github.controlbridge.models.GamepadKey
import io.github.controlbridge.models.GestureType
import io.github.controlbridge.models.MAX_BUTTON_LABEL_LENGTH
import io.github.controlbridge.models.Macro
import io.github.controlbridge.models.MacroStep
import io.github.controlbridge.models.Mapping
import io.github.controlbridge.models.MappingAction
import io.github.controlbridge.models.Mode
import io.github.controlbridge.models.Profile
import io.github.controlbridge.profile.PresetCodec
import io.github.controlbridge.profile.ProfileStorage
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetCodecTest {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Test
    fun fileRoundTripPreservesProfile() {
        val base = ProfileStorage.createDefaultProfile("Shared")
        val mode = base.modes.first().copy(
            guideText = "A pass\nB dash",
            mappings = base.modes.first().mappings + Mapping(
                controlId = "btn_x",
                gesture = GestureType.SWIPE_RIGHT,
                action = MappingAction.MultiButton(listOf(GamepadKey.RT, GamepadKey.X))
            )
        )
        val original = base.copy(modes = listOf(mode), activeModeId = mode.id)

        val decoded = PresetCodec.decode(PresetCodec.encode(original)).getOrThrow()

        assertEquals(original.name, decoded.name)
        assertEquals(original.modes.size, decoded.modes.size)
        assertEquals(original.layout.elements.size, decoded.layout.elements.size)
        assertEquals(original.activeModeId, decoded.activeModeId)

        val originalShot = original.modes.first()
            .mappings.first { it.controlId == "btn_x" && it.gesture == GestureType.SWIPE_RIGHT }
        val decodedShot = decoded.modes.first()
            .mappings.first { it.controlId == "btn_x" && it.gesture == GestureType.SWIPE_RIGHT }

        assertEquals(originalShot.action, decodedShot.action)
        assertEquals("A pass\nB dash", decoded.modes.first().guideText)
    }

    @Test
    fun fileRoundTripPreservesCustomButtonLabel() {
        val original = ProfileStorage.createDefaultProfile("Label share")
        val layout = original.layout.copy(
            elements = original.layout.elements.map { element ->
                if (element is ButtonElement && element.id == "btn_a") {
                    element.copy(label = "Pass")
                } else {
                    element
                }
            }
        )

        val decoded = PresetCodec.decode(
            PresetCodec.encode(original.copy(layout = layout))
        ).getOrThrow()

        val decodedButton = decoded.layout.elements.first { it.id == "btn_a" } as ButtonElement
        assertEquals("Pass", decodedButton.label)
    }

    @Test
    fun sanitizesCustomButtonLabels() {
        val original = ProfileStorage.createDefaultProfile("Label sanitize")
        val rawLabel = "  Pass\nand move\t" + "x".repeat(40)
        val layout = original.layout.copy(
            elements = original.layout.elements.map { element ->
                if (element is ButtonElement && element.id == "btn_a") {
                    element.copy(label = rawLabel)
                } else {
                    element
                }
            }
        )

        val decoded = PresetCodec.decode(
            PresetCodec.encode(original.copy(layout = layout))
        ).getOrThrow()

        val label = (decoded.layout.elements.first { it.id == "btn_a" } as ButtonElement).label!!
        assertEquals(MAX_BUTTON_LABEL_LENGTH, label.length)
        assertTrue(label.none { it == '\n' || it == '\r' || it == '\t' })
        assertEquals(label.trim(), label)
    }

    @Test
    fun clampsAndPreservesRectangularButtonScale() {
        val original = ProfileStorage.createDefaultProfile("Rect share")
        val layout = original.layout.copy(
            elements = original.layout.elements.map { element ->
                if (element is ButtonElement && element.id == "btn_a") {
                    element.copy(
                        shape = io.github.controlbridge.models.ButtonShape.RECTANGLE,
                        widthScale = 9.0f,
                        heightScale = 0.05f,
                    )
                } else element
            }
        )
        val decoded = PresetCodec.decode(
            PresetCodec.encode(original.copy(layout = layout))
        ).getOrThrow()

        val btn = decoded.layout.elements.first { it.id == "btn_a" } as ButtonElement
        assertEquals(io.github.controlbridge.models.ButtonShape.RECTANGLE, btn.shape)
        assertEquals(io.github.controlbridge.models.MAX_BUTTON_AXIS_SCALE, btn.widthScale, 0.001f)
        assertEquals(io.github.controlbridge.models.MIN_BUTTON_AXIS_SCALE, btn.heightScale, 0.001f)
    }

    @Test
    fun linkRoundTripPreservesMacros() {
        val original = profileWithMacro()

        val decoded = PresetCodec.decodeLink(PresetCodec.encodeLink(original)).getOrThrow()

        assertEquals(original.name, decoded.name)
        assertEquals(1, decoded.modes.size)
        assertEquals(1, decoded.modes.first().macros.size)
        assertEquals("Combo", decoded.modes.first().macros.first().name)
        assertEquals(
            MappingAction.TriggerMacro(decoded.modes.first().macros.first().id),
            decoded.modes.first().mappings.first().action
        )
    }

    @Test
    fun importAssignsNewProfileId() {
        val original = ProfileStorage.createDefaultProfile("Stable")

        val decoded = PresetCodec.decode(PresetCodec.encode(original)).getOrThrow()

        assertNotEquals(original.id, decoded.id)
        assertEquals(original.modes.first().id, decoded.modes.first().id)
    }

    @Test
    fun rejectsInvalidJson() {
        assertTrue(PresetCodec.decode("not a preset").isFailure)
        assertTrue(PresetCodec.decodeLink("controlbridge://preset?d=%%%").isFailure)
    }

    @Test
    fun rejectsWrongFormat() {
        val text = json.encodeToString(
            PresetCodec.PresetPackage(
                format = "some-other-app",
                version = PresetCodec.CURRENT_VERSION,
                profile = ProfileStorage.createDefaultProfile("Wrong format")
            )
        )

        assertTrue(PresetCodec.decode(text).isFailure)
    }

    @Test
    fun rejectsNewerVersion() {
        val text = json.encodeToString(
            PresetCodec.PresetPackage(
                format = PresetCodec.FORMAT,
                version = PresetCodec.CURRENT_VERSION + 1,
                profile = ProfileStorage.createDefaultProfile("Future")
            )
        )

        assertTrue(PresetCodec.decode(text).isFailure)
    }

    @Test
    fun dropsBrokenMacroReference() {
        val base = ProfileStorage.createDefaultProfile("Broken macro")
        val mode = base.modes.first().copy(
            mappings = listOf(
                Mapping(
                    controlId = "btn_a",
                    gesture = GestureType.TAP,
                    action = MappingAction.TriggerMacro("missing-macro")
                )
            )
        )
        val profile = base.copy(modes = listOf(mode), activeModeId = mode.id)

        val decoded = PresetCodec.decode(PresetCodec.encode(profile)).getOrThrow()

        assertTrue(decoded.modes.first().mappings.isEmpty())
    }

    @Test
    fun dropsBrokenModeReference() {
        val base = ProfileStorage.createDefaultProfile("Broken mode")
        val mode = base.modes.first().copy(
            mappings = listOf(
                Mapping(
                    controlId = "btn_a",
                    gesture = GestureType.TAP,
                    action = MappingAction.SwitchMode("missing-mode")
                )
            )
        )
        val profile = base.copy(modes = listOf(mode), activeModeId = mode.id)

        val decoded = PresetCodec.decode(PresetCodec.encode(profile)).getOrThrow()

        assertTrue(decoded.modes.first().mappings.isEmpty())
    }

    @Test
    fun dropsMappingsForMissingControls() {
        val base = ProfileStorage.createDefaultProfile("Missing controls")
        val mode = base.modes.first().copy(
            mappings = listOf(
                Mapping(
                    controlId = "btn_a",
                    gesture = GestureType.TAP,
                    action = MappingAction.ButtonPress(GamepadKey.A)
                ),
                Mapping(
                    controlId = "btn_missing",
                    gesture = GestureType.TAP,
                    action = MappingAction.ButtonPress(GamepadKey.B)
                )
            )
        )
        val profile = base.copy(modes = listOf(mode), activeModeId = mode.id)

        val decoded = PresetCodec.decode(PresetCodec.encode(profile)).getOrThrow()

        assertEquals(listOf("btn_a"), decoded.modes.first().mappings.map { it.controlId })
    }

    @Test
    fun generatesUniqueNames() {
        assertEquals(
            "Profile (3)",
            ProfileStorage.generateUniqueName(
                "Profile",
                setOf("Profile", "Profile (2)")
            )
        )
    }

    private fun profileWithMacro(): Profile {
        val layout = ProfileStorage.createDefaultLayout("Macro preset")
        val macro = Macro(
            name = "Combo",
            steps = listOf(
                MacroStep.Press(GamepadKey.A),
                MacroStep.Delay(50),
                MacroStep.Release(GamepadKey.A)
            )
        )
        val mode = Mode(
            name = "Default",
            isDefault = true,
            macros = listOf(macro),
            mappings = listOf(
                Mapping(
                    controlId = "btn_a",
                    gesture = GestureType.TAP,
                    action = MappingAction.TriggerMacro(macro.id)
                )
            )
        )
        return Profile(
            name = "Macro preset",
            modes = listOf(mode),
            activeModeId = mode.id,
            layout = layout
        )
    }
}
