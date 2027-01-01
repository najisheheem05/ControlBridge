/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge.models

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val MIN_ELEMENT_SIZE_PERCENT = 5
const val MAX_ELEMENT_SIZE_PERCENT = 30
const val MIN_ELEMENT_OPACITY_PERCENT = 10
const val MAX_ELEMENT_OPACITY_PERCENT = 100
const val MIN_ELEMENT_SIZE = MIN_ELEMENT_SIZE_PERCENT / 100f
const val MAX_ELEMENT_SIZE = MAX_ELEMENT_SIZE_PERCENT / 100f
const val MIN_ELEMENT_OPACITY = MIN_ELEMENT_OPACITY_PERCENT / 100f
const val MAX_ELEMENT_OPACITY = MAX_ELEMENT_OPACITY_PERCENT / 100f

data class ElementExtents(
    val halfNormX: Float,
    val halfNormY: Float,
)

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun intersects(other: NormalizedRect): Boolean {
        return left <= other.right && right >= other.left &&
            top <= other.bottom && bottom >= other.top
    }

    companion object {
        fun fromPoints(x1: Float, y1: Float, x2: Float, y2: Float): NormalizedRect {
            return NormalizedRect(
                left = min(x1, x2),
                top = min(y1, y2),
                right = max(x1, x2),
                bottom = max(y1, y2),
            )
        }
    }
}

enum class ElementAlignment {
    LEFT,
    CENTER_X,
    RIGHT,
    TOP,
    CENTER_Y,
    BOTTOM,
}

fun elementHalfExtents(
    element: ControllerElement,
    screenWidthPx: Float,
    screenHeightPx: Float,
): ElementExtents {
    val isRect = element is ButtonElement && element.shape == ButtonShape.RECTANGLE
    val scaleX = if (isRect) {
        element.widthScale.coerceIn(MIN_BUTTON_AXIS_SCALE, MAX_BUTTON_AXIS_SCALE)
    } else 1f
    val scaleY = if (isRect) {
        element.heightScale.coerceIn(MIN_BUTTON_AXIS_SCALE, MAX_BUTTON_AXIS_SCALE)
    } else 1f

    val baseSizePx = screenWidthPx * element.size
    val widthPx = baseSizePx * scaleX
    val heightPx = baseSizePx * scaleY

    val halfNormX = if (screenWidthPx > 0f) (widthPx / 2f / screenWidthPx).coerceAtMost(0.5f) else 0f
    val halfNormY = if (screenHeightPx > 0f) (heightPx / 2f / screenHeightPx).coerceAtMost(0.5f) else 0f
    return ElementExtents(halfNormX, halfNormY)
}

fun elementNormalizedRect(
    element: ControllerElement,
    screenWidthPx: Float,
    screenHeightPx: Float,
): NormalizedRect {
    val ext = elementHalfExtents(element, screenWidthPx, screenHeightPx)
    val cx = element.x.coerceIn(ext.halfNormX, 1f - ext.halfNormX)
    val cy = element.y.coerceIn(ext.halfNormY, 1f - ext.halfNormY)
    return NormalizedRect(
        left = cx - ext.halfNormX,
        top = cy - ext.halfNormY,
        right = cx + ext.halfNormX,
        bottom = cy + ext.halfNormY,
    )
}

fun copyElementWithPosition(element: ControllerElement, x: Float, y: Float): ControllerElement {
    return when (element) {
        is ButtonElement -> element.copy(x = x, y = y)
        is AnalogStickElement -> element.copy(x = x, y = y)
        is DpadElement -> element.copy(x = x, y = y)
    }
}

fun copyElementCommon(
    element: ControllerElement,
    size: Float? = null,
    opacity: Float? = null,
    enabled: Boolean? = null,
): ControllerElement {
    return when (element) {
        is ButtonElement -> element.copy(
            size = size ?: element.size,
            opacity = opacity ?: element.opacity,
            enabled = enabled ?: element.enabled,
        )
        is AnalogStickElement -> element.copy(
            size = size ?: element.size,
            opacity = opacity ?: element.opacity,
            enabled = enabled ?: element.enabled,
        )
        is DpadElement -> element.copy(
            size = size ?: element.size,
            opacity = opacity ?: element.opacity,
            enabled = enabled ?: element.enabled,
        )
    }
}

/**
 * Clamps a requested normalized drag delta so the entire selected group stays within
 * the viewport while preserving relative spacing between elements.
 */
fun computeClampedGroupDelta(
    elements: List<ControllerElement>,
    targetIds: Set<String>,
    rawDx: Float,
    rawDy: Float,
    screenWidthPx: Float,
    screenHeightPx: Float,
): Pair<Float, Float> {
    val targets = elements.filter { it.id in targetIds }
    if (targets.isEmpty()) return 0f to 0f

    var minDx = Float.NEGATIVE_INFINITY
    var maxDx = Float.POSITIVE_INFINITY
    var minDy = Float.NEGATIVE_INFINITY
    var maxDy = Float.POSITIVE_INFINITY

    for (el in targets) {
        val ext = elementHalfExtents(el, screenWidthPx, screenHeightPx)
        val clampedX = el.x.coerceIn(ext.halfNormX, 1f - ext.halfNormX)
        val clampedY = el.y.coerceIn(ext.halfNormY, 1f - ext.halfNormY)

        minDx = max(minDx, ext.halfNormX - clampedX)
        maxDx = min(maxDx, (1f - ext.halfNormX) - clampedX)
        minDy = max(minDy, ext.halfNormY - clampedY)
        maxDy = min(maxDy, (1f - ext.halfNormY) - clampedY)
    }

    val dx = if (minDx <= maxDx) rawDx.coerceIn(minDx, maxDx) else 0f
    val dy = if (minDy <= maxDy) rawDy.coerceIn(minDy, maxDy) else 0f
    return dx to dy
}

fun moveElementsByDelta(
    elements: List<ControllerElement>,
    targetIds: Set<String>,
    rawDx: Float,
    rawDy: Float,
    screenWidthPx: Float,
    screenHeightPx: Float,
): List<ControllerElement> {
    if (targetIds.isEmpty()) return elements
    val (dx, dy) = computeClampedGroupDelta(
        elements = elements,
        targetIds = targetIds,
        rawDx = rawDx,
        rawDy = rawDy,
        screenWidthPx = screenWidthPx,
        screenHeightPx = screenHeightPx,
    )
    return elements.map { el ->
        if (el.id !in targetIds) {
            el
        } else {
            val ext = elementHalfExtents(el, screenWidthPx, screenHeightPx)
            val newX = (el.x + dx).coerceIn(ext.halfNormX, 1f - ext.halfNormX)
            val newY = (el.y + dy).coerceIn(ext.halfNormY, 1f - ext.halfNormY)
            copyElementWithPosition(el, newX, newY)
        }
    }
}

fun alignElements(
    elements: List<ControllerElement>,
    targetIds: Set<String>,
    alignment: ElementAlignment,
    screenWidthPx: Float,
    screenHeightPx: Float,
): List<ControllerElement> {
    val targets = elements.filter { it.id in targetIds }
    if (targets.size < 2) return elements

    val rects = targets.associate { el ->
        el.id to elementNormalizedRect(el, screenWidthPx, screenHeightPx)
    }

    val targetLeft = rects.values.minOf { it.left }
    val targetRight = rects.values.maxOf { it.right }
    val targetTop = rects.values.minOf { it.top }
    val targetBottom = rects.values.maxOf { it.bottom }
    val targetCenterX = (targetLeft + targetRight) / 2f
    val targetCenterY = (targetTop + targetBottom) / 2f

    return elements.map { el ->
        if (el.id !in targetIds) {
            el
        } else {
            val ext = elementHalfExtents(el, screenWidthPx, screenHeightPx)
            val newX = when (alignment) {
                ElementAlignment.LEFT -> targetLeft + ext.halfNormX
                ElementAlignment.CENTER_X -> targetCenterX
                ElementAlignment.RIGHT -> targetRight - ext.halfNormX
                ElementAlignment.TOP, ElementAlignment.CENTER_Y, ElementAlignment.BOTTOM -> el.x
            }.coerceIn(ext.halfNormX, 1f - ext.halfNormX)

            val newY = when (alignment) {
                ElementAlignment.TOP -> targetTop + ext.halfNormY
                ElementAlignment.CENTER_Y -> targetCenterY
                ElementAlignment.BOTTOM -> targetBottom - ext.halfNormY
                ElementAlignment.LEFT, ElementAlignment.CENTER_X, ElementAlignment.RIGHT -> el.y
            }.coerceIn(ext.halfNormY, 1f - ext.halfNormY)

            copyElementWithPosition(el, newX, newY)
        }
    }
}

fun selectElementsInRect(
    elements: List<ControllerElement>,
    rect: NormalizedRect,
    screenWidthPx: Float,
    screenHeightPx: Float,
): Set<String> {
    return elements
        .filter { elementNormalizedRect(it, screenWidthPx, screenHeightPx).intersects(rect) }
        .map { it.id }
        .toSet()
}

/**
 * Adjusts each targeted element's own size by [deltaPercent] percentage points,
 * preserving relative differences between elements and clamping within 5%..30%.
 */
fun adjustElementsSizeByPercent(
    elements: List<ControllerElement>,
    deltaPercent: Int,
    targetIds: Set<String>? = null,
): List<ControllerElement> {
    return elements.map { el ->
        if (targetIds != null && el.id !in targetIds) {
            el
        } else {
            val nextPercent = ((el.size * 100f).roundToInt() + deltaPercent)
                .coerceIn(MIN_ELEMENT_SIZE_PERCENT, MAX_ELEMENT_SIZE_PERCENT)
            copyElementCommon(el, size = nextPercent / 100f)
        }
    }
}

/**
 * Adjusts each targeted element's own opacity by [deltaPercent] percentage points,
 * preserving relative differences between elements and clamping within 10%..100%.
 */
fun adjustElementsOpacityByPercent(
    elements: List<ControllerElement>,
    deltaPercent: Int,
    targetIds: Set<String>? = null,
): List<ControllerElement> {
    return elements.map { el ->
        if (targetIds != null && el.id !in targetIds) {
            el
        } else {
            val nextPercent = ((el.opacity * 100f).roundToInt() + deltaPercent)
                .coerceIn(MIN_ELEMENT_OPACITY_PERCENT, MAX_ELEMENT_OPACITY_PERCENT)
            copyElementCommon(el, opacity = nextPercent / 100f)
        }
    }
}
