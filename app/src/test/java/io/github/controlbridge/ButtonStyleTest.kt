package io.github.controlbridge

import io.github.controlbridge.models.ButtonStyle
import io.github.controlbridge.models.GamepadKey
import io.github.controlbridge.models.displayLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class ButtonStyleTest {
    @Test
    fun defaultsToXboxAndFallsBackGracefully() {
        assertEquals(ButtonStyle.XBOX, ButtonStyle.fromId("xbox"))
        assertEquals(ButtonStyle.XBOX, ButtonStyle.fromId("unknown"))
        assertEquals(ButtonStyle.PLAYSTATION, ButtonStyle.fromId("playstation"))
    }

    @Test
    fun xboxLabelsMatchStandardController() {
        assertEquals("A", GamepadKey.A.displayLabel(ButtonStyle.XBOX))
        assertEquals("B", GamepadKey.B.displayLabel(ButtonStyle.XBOX))
        assertEquals("X", GamepadKey.X.displayLabel(ButtonStyle.XBOX))
        assertEquals("Y", GamepadKey.Y.displayLabel(ButtonStyle.XBOX))
        assertEquals("LB", GamepadKey.LB.displayLabel(ButtonStyle.XBOX))
        assertEquals("RB", GamepadKey.RB.displayLabel(ButtonStyle.XBOX))
        assertEquals("LT", GamepadKey.LT.displayLabel(ButtonStyle.XBOX))
        assertEquals("RT", GamepadKey.RT.displayLabel(ButtonStyle.XBOX))
    }

    @Test
    fun playStationLabelsMapCorrectly() {
        assertEquals("✕", GamepadKey.A.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("○", GamepadKey.B.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("□", GamepadKey.X.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("△", GamepadKey.Y.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("L1", GamepadKey.LB.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("R1", GamepadKey.RB.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("L2", GamepadKey.LT.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("R2", GamepadKey.RT.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("L3", GamepadKey.L3.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("R3", GamepadKey.R3.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("OPTIONS", GamepadKey.START.displayLabel(ButtonStyle.PLAYSTATION))
        assertEquals("SHARE", GamepadKey.SELECT.displayLabel(ButtonStyle.PLAYSTATION))
    }
}
