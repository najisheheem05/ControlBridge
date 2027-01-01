/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge

import io.github.controlbridge.models.AnalogStickElement
import io.github.controlbridge.models.ButtonElement
import io.github.controlbridge.models.ButtonShape
import io.github.controlbridge.models.DpadElement
import io.github.controlbridge.models.ElementAlignment
import io.github.controlbridge.models.GamepadKey
import io.github.controlbridge.models.NormalizedRect
import io.github.controlbridge.models.adjustElementsOpacityByPercent
import io.github.controlbridge.models.adjustElementsSizeByPercent
import io.github.controlbridge.models.alignElements
import io.github.controlbridge.models.copyElementCommon
import io.github.controlbridge.models.elementHalfExtents
import io.github.controlbridge.models.moveElementsByDelta
import io.github.controlbridge.models.selectElementsInRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutMultiEditTest {

    private val screenW = 1000f
    private val screenH = 500f

    private fun btn(
        id: String,
        x: Float,
        y: Float,
        size: Float = 0.1f,
        shape: ButtonShape = ButtonShape.CIRCLE,
        widthScale: Float = 1f,
        heightScale: Float = 1f,
        opacity: Float = 0.8f,
        enabled: Boolean = true,
    ) = ButtonElement(
        id = id,
        x = x,
        y = y,
        size = size,
        opacity = opacity,
        enabled = enabled,
        key = GamepadKey.A,
        shape = shape,
        widthScale = widthScale,
        heightScale = heightScale,
    )

    @Test
    fun groupMovePreservesSpacingAtLeftEdgeAndLeavesOthersAlone() {
        val a = btn("A", x = 0.10f, y = 0.50f, size = 0.10f) // halfNormX = 0.05
        val b = btn("B", x = 0.30f, y = 0.50f, size = 0.10f)
        val c = btn("C", x = 0.70f, y = 0.50f, size = 0.10f)

        val moved = moveElementsByDelta(
            elements = listOf(a, b, c),
            targetIds = setOf("A", "B"),
            rawDx = -0.20f, // would push A past 0.05
            rawDy = 0.10f,
            screenWidthPx = screenW,
            screenHeightPx = screenH,
        )

        val newA = moved[0]
        val newB = moved[1]
        val newC = moved[2]

        // A stops cleanly at left edge (0.05), so group moved by -0.05
        assertEquals(0.05f, newA.x, 1e-4f)
        assertEquals(0.25f, newB.x, 1e-4f)
        assertEquals(0.20f, newB.x - newA.x, 1e-4f)
        assertEquals(0.60f, newA.y, 1e-4f)
        assertEquals(0.60f, newB.y, 1e-4f)
        // Unselected element C is unchanged
        assertEquals(0.70f, newC.x, 1e-4f)
        assertEquals(0.50f, newC.y, 1e-4f)
    }

    @Test
    fun rectangularExtentsReflectAxisScales() {
        val rect = btn("RT", x = 0.5f, y = 0.5f, size = 0.10f, shape = ButtonShape.RECTANGLE, widthScale = 2.0f, heightScale = 0.5f)
        val ext = elementHalfExtents(rect, screenW, screenH)

        // width = 1000 * 0.10 * 2.0 = 200px -> halfNormX = 0.10
        // height = 1000 * 0.10 * 0.5 = 50px -> halfNormY = 25 / 500 = 0.05
        assertEquals(0.10f, ext.halfNormX, 1e-4f)
        assertEquals(0.05f, ext.halfNormY, 1e-4f)
    }

    @Test
    fun alignLeftAndTopAlignOuterEdges() {
        val a = btn("A", x = 0.25f, y = 0.40f, size = 0.10f) // left=0.20, top=0.30
        val b = btn("B", x = 0.50f, y = 0.60f, size = 0.20f) // left=0.40, top=0.40
        val c = btn("C", x = 0.85f, y = 0.80f, size = 0.10f)

        val alignedLeft = alignElements(
            elements = listOf(a, b, c),
            targetIds = setOf("A", "B"),
            alignment = ElementAlignment.LEFT,
            screenWidthPx = screenW,
            screenHeightPx = screenH,
        )
        // Left edge of both A and B should match 0.20
        assertEquals(0.25f, alignedLeft[0].x, 1e-4f) // 0.20 + 0.05
        assertEquals(0.30f, alignedLeft[1].x, 1e-4f) // 0.20 + 0.10
        assertEquals(0.85f, alignedLeft[2].x, 1e-4f) // untouched

        val alignedTop = alignElements(
            elements = alignedLeft,
            targetIds = setOf("A", "B"),
            alignment = ElementAlignment.TOP,
            screenWidthPx = screenW,
            screenHeightPx = screenH,
        )
        // Top edge of both A and B should match 0.30
        assertEquals(0.40f, alignedTop[0].y, 1e-4f) // 0.30 + 0.10
        assertEquals(0.50f, alignedTop[1].y, 1e-4f) // 0.30 + 0.20
    }

    @Test
    fun marqueeSelectionFindsIntersectingElements() {
        val a = btn("A", x = 0.20f, y = 0.30f, size = 0.10f)
        val stick = AnalogStickElement(id = "left_stick", x = 0.30f, y = 0.70f, size = 0.20f, opacity = 0.8f)
        val far = btn("B", x = 0.85f, y = 0.20f, size = 0.10f)

        val hits = selectElementsInRect(
            elements = listOf(a, stick, far),
            rect = NormalizedRect.fromPoints(0.10f, 0.15f, 0.40f, 0.80f),
            screenWidthPx = screenW,
            screenHeightPx = screenH,
        )

        assertEquals(setOf("A", "left_stick"), hits)
    }

    @Test
    fun copyElementCommonUpdatesOnlyRequestedProperties() {
        val b = copyElementCommon(btn("A", 0.5f, 0.5f, size = 0.10f, opacity = 0.7f, enabled = true), size = 0.18f)
        val s = copyElementCommon(AnalogStickElement("ls", 0.2f, 0.5f, size = 0.20f, opacity = 0.9f, enabled = true), opacity = 0.4f)
        val d = copyElementCommon(DpadElement("dpad", 0.2f, 0.7f, size = 0.20f, opacity = 0.8f, enabled = true), enabled = false)

        assertEquals(0.18f, b.size, 1e-4f)
        assertEquals(0.7f, b.opacity, 1e-4f)
        assertTrue(b.enabled)

        assertEquals(0.20f, s.size, 1e-4f)
        assertEquals(0.4f, s.opacity, 1e-4f)
        assertTrue(s.enabled)

        assertEquals(0.20f, d.size, 1e-4f)
        assertEquals(0.8f, d.opacity, 1e-4f)
        assertEquals(false, d.enabled)
    }

    @Test
    fun relativeSizeStepPreservesDifferencesAndCapsAt30() {
        val small = btn("A", 0.2f, 0.5f, size = 0.05f)
        val mid = btn("B", 0.5f, 0.5f, size = 0.14f)
        val large = btn("C", 0.8f, 0.5f, size = 0.30f)

        val increased = adjustElementsSizeByPercent(listOf(small, mid, large), deltaPercent = 1)
        assertEquals(0.06f, increased[0].size, 1e-4f)
        assertEquals(0.15f, increased[1].size, 1e-4f)
        assertEquals(0.30f, increased[2].size, 1e-4f) // capped at 30%

        val decreased = adjustElementsSizeByPercent(listOf(small, mid, large), deltaPercent = -1)
        assertEquals(0.05f, decreased[0].size, 1e-4f) // floored at 5%
        assertEquals(0.13f, decreased[1].size, 1e-4f)
        assertEquals(0.29f, decreased[2].size, 1e-4f)
    }

    @Test
    fun relativeOpacityStepPreservesDifferencesAndClamps() {
        val low = btn("A", 0.2f, 0.5f, opacity = 0.10f)
        val mid = btn("B", 0.5f, 0.5f, opacity = 0.65f)
        val full = btn("C", 0.8f, 0.5f, opacity = 1.00f)

        val increased = adjustElementsOpacityByPercent(listOf(low, mid, full), deltaPercent = 1)
        assertEquals(0.11f, increased[0].opacity, 1e-4f)
        assertEquals(0.66f, increased[1].opacity, 1e-4f)
        assertEquals(1.00f, increased[2].opacity, 1e-4f) // capped at 100%

        val decreased = adjustElementsOpacityByPercent(listOf(low, mid, full), deltaPercent = -1)
        assertEquals(0.10f, decreased[0].opacity, 1e-4f) // floored at 10%
        assertEquals(0.64f, decreased[1].opacity, 1e-4f)
        assertEquals(0.99f, decreased[2].opacity, 1e-4f)
    }
}
