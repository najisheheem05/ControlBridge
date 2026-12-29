/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme

// Sharp architectural corner radius used across the wireframe design system.
val WireShape = RectangleShape
val WireSubtleShape = RoundedCornerShape(2.dp)

@Composable
fun WireText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = WireTheme.type.body,
    color: Color = WireTheme.colors.textPrimary,
    textAlign: TextAlign? = null,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
) {
    val merged = style.copy(
        color = color,
        textAlign = textAlign ?: style.textAlign,
        fontWeight = fontWeight ?: style.fontWeight,
    )
    BasicText(
        text = text,
        modifier = modifier,
        style = merged,
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap,
    )
}

@Composable
fun WireIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = WireTheme.colors.textPrimary,
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        colorFilter = ColorFilter.tint(tint),
    )
}

@Composable
fun WireDivider(
    modifier: Modifier = Modifier,
    color: Color = WireTheme.colors.line,
    thickness: Dp = 1.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color)
    )
}

@Composable
fun WireVerticalDivider(
    modifier: Modifier = Modifier,
    color: Color = WireTheme.colors.line,
    thickness: Dp = 1.dp,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(thickness)
            .background(color)
    )
}

/**
 * Draws crisp precision corner bracket ticks around a component.
 */
fun Modifier.cornerBrackets(
    color: Color,
    length: Dp = 8.dp,
    strokeWidth: Dp = 1.5.dp,
): Modifier = drawWithContent {
    drawContent()
    val len = length.toPx()
    val sw = strokeWidth.toPx()
    val half = sw / 2f
    val w = size.width
    val h = size.height

    // Top-left
    drawLine(color, Offset(0f, half), Offset(len, half), sw)
    drawLine(color, Offset(half, 0f), Offset(half, len), sw)
    // Top-right
    drawLine(color, Offset(w - len, half), Offset(w, half), sw)
    drawLine(color, Offset(w - half, 0f), Offset(w - half, len), sw)
    // Bottom-left
    drawLine(color, Offset(0f, h - half), Offset(len, h - half), sw)
    drawLine(color, Offset(half, h - len), Offset(half, h), sw)
    // Bottom-right
    drawLine(color, Offset(w - len, h - half), Offset(w, h - half), sw)
    drawLine(color, Offset(w - half, h - len), Offset(w - half, h), sw)
}

/**
 * Material-free clickable modifier with crisp instant press highlight (no ripple).
 */
@Composable
fun Modifier.wireClickable(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this.clickable(
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
fun WireTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = WireTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                WireIconButton(
                    onClick = onBack,
                    borderColor = colors.line,
                    modifier = Modifier.size(36.dp),
                ) {
                    WireIcon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_left),
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
            } else {
                Spacer(Modifier.width(4.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                WireText(
                    text = title.uppercase(),
                    style = WireTheme.type.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    WireText(
                        text = subtitle.uppercase(),
                        style = WireTheme.type.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions,
            )
        }
        WireDivider(color = colors.line)
    }
}

data class WireNavItem(
    val id: String,
    val label: String,
    val icon: Int,
)

@Composable
fun WireBottomBar(
    items: List<WireNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WireTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        WireDivider(color = colors.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = item.id == selectedId
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accent else colors.textSecondary,
                    animationSpec = tween(140),
                    label = "navColor",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (isSelected) colors.accentDim else Color.Transparent)
                        .wireClickable { onSelect(item.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    // Razor-sharp active top rule
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(colors.accent)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WireIcon(
                            painter = painterResource(item.icon),
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp),
                        )
                        WireText(
                            text = item.label.uppercase(),
                            style = WireTheme.type.label.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = contentColor,
                        )
                    }
                }
                if (index < items.lastIndex) {
                    WireVerticalDivider(
                        color = colors.lineSubtle,
                        modifier = Modifier.height(28.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun WireButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = WireTheme.colors.accent,
    contentColor: Color = WireTheme.colors.onAccent,
    leadingIcon: Int? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
) {
    val colors = WireTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val bg = when {
        !enabled -> Color.Transparent
        pressed -> colors.textPrimary
        else -> accentColor
    }
    val fg = when {
        !enabled -> colors.textMuted
        pressed -> colors.background
        else -> contentColor
    }
    val borderColor = when {
        !enabled -> colors.line
        pressed -> colors.textPrimary
        else -> accentColor
    }

    Box(
        modifier = modifier
            .heightIn(min = 42.dp)
            .background(bg, WireShape)
            .border(1.dp, borderColor, WireShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leadingIcon != null) {
                WireIcon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp),
                )
            }
            WireText(
                text = text.uppercase(),
                style = WireTheme.type.label.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun WireOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = WireTheme.colors.lineStrong,
    textColor: Color = WireTheme.colors.textPrimary,
    leadingIcon: Int? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
) {
    val colors = WireTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val bg = when {
        !enabled -> Color.Transparent
        pressed -> colors.accentDim
        else -> Color.Transparent
    }
    val bColor = when {
        !enabled -> colors.line
        pressed -> colors.accent
        else -> borderColor
    }
    val fg = when {
        !enabled -> colors.textMuted
        pressed -> colors.accent
        else -> textColor
    }

    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .background(bg, WireShape)
            .border(1.dp, bColor, WireShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                WireIcon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp),
                )
            }
            WireText(
                text = text.uppercase(),
                style = WireTheme.type.label.copy(fontWeight = FontWeight.Medium),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun WireTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = WireTheme.colors.accent,
) {
    val colors = WireTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val fg = when {
        !enabled -> colors.textMuted
        pressed -> colors.textPrimary
        else -> color
    }

    Box(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        WireText(
            text = text.uppercase(),
            style = WireTheme.type.label.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun WireIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = WireTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .size(38.dp)
            .background(if (pressed && enabled) colors.accentDim else Color.Transparent, WireShape)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(
                        1.dp,
                        when {
                            !enabled -> colors.lineSubtle
                            pressed -> colors.accent
                            else -> borderColor
                        },
                        WireShape,
                    )
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun WireSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = WireTheme.colors
    val trackWidth = 44.dp
    val trackHeight = 24.dp
    val thumbSize = 14.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbSize - 5.dp else 5.dp,
        animationSpec = tween(140),
        label = "switchOffset",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.lineSubtle
            checked -> colors.accent
            else -> colors.lineStrong.copy(alpha = 0.55f)
        },
        animationSpec = tween(140),
        label = "switchBorder",
    )
    val trackFill by animateColorAsState(
        targetValue = if (checked && enabled) colors.accentDim else Color.Transparent,
        animationSpec = tween(140),
        label = "switchTrack",
    )

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .background(trackFill, WireShape)
            .border(1.dp, borderColor, WireShape)
            .wireClickable(enabled = enabled) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .background(
                    when {
                        !enabled -> colors.textMuted
                        checked -> colors.accent
                        else -> Color.Transparent
                    },
                    WireShape,
                )
                .border(
                    width = 1.dp,
                    color = when {
                        !enabled -> colors.textMuted
                        checked -> colors.accent
                        else -> colors.textSecondary
                    },
                    shape = WireShape,
                )
        )
    }
}

@Composable
fun WireSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
    accentColor: Color = WireTheme.colors.accent,
) {
    val colors = WireTheme.colors
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val fraction = if (valueRange.endInclusive > valueRange.start) {
        ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    } else 0f

    fun updateFromX(x: Float) {
        val f = (x / trackWidthPx).coerceIn(0f, 1f)
        val newValue = valueRange.start + f * (valueRange.endInclusive - valueRange.start)
        onValueChange(newValue)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                detectTapGestures { offset -> updateFromX(offset.x) }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
        ) {
            val cy = size.height / 2f
            val w = size.width
            val activeX = w * fraction

            // End ticks
            drawLine(colors.lineStrong, Offset(0f, cy - 6.dp.toPx()), Offset(0f, cy + 6.dp.toPx()), 1.dp.toPx())
            drawLine(colors.lineStrong, Offset(w, cy - 6.dp.toPx()), Offset(w, cy + 6.dp.toPx()), 1.dp.toPx())
            // Mid tick
            drawLine(colors.line, Offset(w / 2f, cy - 3.dp.toPx()), Offset(w / 2f, cy + 3.dp.toPx()), 1.dp.toPx())
            // Full hairline track
            drawLine(colors.line, Offset(0f, cy), Offset(w, cy), 1.dp.toPx())
            // Active neon segment
            drawLine(accentColor, Offset(0f, cy), Offset(activeX, cy), 2.dp.toPx())
        }

        val thumbOffsetDp = with(density) { (trackWidthPx * fraction).toDp() } - 6.dp
        Box(
            modifier = Modifier
                .offset(x = thumbOffsetDp.coerceAtLeast(0.dp))
                .size(width = 12.dp, height = 16.dp)
                .background(accentColor, WireShape)
                .border(1.dp, colors.background, WireShape)
        )
    }
}

@Composable
fun WireTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    borderColor: Color = WireTheme.colors.line,
    focusedBorderColor: Color = WireTheme.colors.accent,
) {
    val colors = WireTheme.colors
    var focused by remember { mutableStateOf(false) }

    val activeBorder = when {
        isError -> colors.danger
        focused -> focusedBorderColor
        else -> borderColor
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (!label.isNullOrBlank()) {
            WireText(
                text = label.uppercase(),
                style = WireTheme.type.labelSmall,
                color = when {
                    isError -> colors.danger
                    focused -> focusedBorderColor
                    else -> colors.textSecondary
                },
                modifier = Modifier.padding(bottom = 5.dp),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background, WireShape)
                .border(1.dp, activeBorder, WireShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        ) {
            if (value.isEmpty() && !placeholder.isNullOrBlank()) {
                WireText(
                    text = placeholder,
                    style = WireTheme.type.mono,
                    color = colors.textMuted,
                    maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                minLines = minLines,
                keyboardOptions = keyboardOptions,
                textStyle = WireTheme.type.mono.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(if (isError) colors.danger else colors.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }

        if (!supportingText.isNullOrBlank()) {
            WireText(
                text = supportingText,
                style = WireTheme.type.monoSmall,
                color = if (isError) colors.danger else colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
fun WireSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WireTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.lineStrong.copy(alpha = 0.7f), WireShape),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .background(if (selected) colors.accent else Color.Transparent)
                    .wireClickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                WireText(
                    text = label.uppercase(),
                    style = WireTheme.type.label.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) colors.onAccent else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (index < options.lastIndex) {
                WireVerticalDivider(
                    color = colors.lineStrong.copy(alpha = 0.5f),
                    modifier = Modifier.height(38.dp),
                )
            }
        }
    }
}

@Composable
fun WireRadioIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier,
    color: Color = if (selected) WireTheme.colors.accent else WireTheme.colors.lineStrong.copy(alpha = 0.55f),
) {
    Box(
        modifier = modifier
            .size(16.dp)
            .border(1.dp, color, WireShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, WireShape)
            )
        }
    }
}

@Composable
fun WireSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    val colors = WireTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WireText(
            text = "// ${text.uppercase()}",
            style = WireTheme.type.label,
            color = if (accent) colors.accent else colors.textSecondary,
            maxLines = 1,
        )
        WireDivider(
            color = colors.lineSubtle,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun WireChip(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = WireTheme.colors.accent,
    filled: Boolean = false,
) {
    Box(
        modifier = modifier
            .background(if (filled) color.copy(alpha = 0.14f) else Color.Transparent, WireShape)
            .border(1.dp, color, WireShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        WireText(
            text = text.uppercase(),
            style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
fun WireDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    borderColor: Color = WireTheme.colors.lineStrong,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
    footer: @Composable RowScope.() -> Unit,
) {
    val colors = WireTheme.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .background(colors.background, WireShape)
                    .border(1.dp, borderColor, WireShape)
                    .cornerBrackets(color = colors.accent, length = 10.dp, strokeWidth = 2.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(colors.accent)
                    )
                    Spacer(Modifier.width(10.dp))
                    WireText(
                        text = title.uppercase(),
                        style = WireTheme.type.titleMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }

                WireDivider(color = colors.line)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    content = content,
                )

                WireDivider(color = colors.line)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = footer,
                )
            }
        }
    }
}

@Composable
fun WireBottomSheet(
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = WireTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .wireClickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .background(colors.background, WireShape)
                    .border(1.dp, colors.accent, WireShape)
                    .wireClickable { /* consume clicks inside sheet */ }
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        WireText(
                            text = title.uppercase(),
                            style = WireTheme.type.titleLarge,
                            color = colors.textPrimary,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            WireText(
                                text = subtitle.uppercase(),
                                style = WireTheme.type.labelSmall,
                                color = colors.accent,
                            )
                        }
                    }
                    WireIconButton(
                        onClick = onDismiss,
                        borderColor = colors.line,
                        modifier = Modifier.size(34.dp),
                    ) {
                        WireText(
                            text = "✕",
                            style = WireTheme.type.mono,
                            color = colors.textPrimary,
                        )
                    }
                }
                WireDivider(color = colors.line)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun WireDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val colors = WireTheme.colors
    val density = LocalDensity.current
    val marginPx = with(density) { 8.dp.roundToPx() }
    val gapPx = with(density) { 4.dp.roundToPx() }

    val positionProvider = remember(marginPx, gapPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                // Prefer right-aligned to the anchor when it fits; otherwise left-align to it.
                val rightAlignedX = anchorBounds.right - popupContentSize.width
                val leftAlignedX = anchorBounds.left
                val desiredX = if (rightAlignedX >= marginPx) rightAlignedX else leftAlignedX
                val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
                val clampedX = desiredX.coerceIn(marginPx, maxX)

                // Open below anchor when there's room; otherwise flip above it.
                val belowY = anchorBounds.bottom + gapPx
                val aboveY = anchorBounds.top - popupContentSize.height - gapPx
                val desiredY = if (belowY + popupContentSize.height <= windowSize.height - marginPx) {
                    belowY
                } else if (aboveY >= marginPx) {
                    aboveY
                } else {
                    belowY
                }
                val maxY = (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
                val clampedY = desiredY.coerceIn(marginPx, maxY)

                return IntOffset(clampedX, clampedY)
            }
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true, clippingEnabled = true),
    ) {
        Column(
            modifier = modifier
                .widthIn(min = 200.dp, max = 260.dp)
                .background(colors.background, WireShape)
                .border(1.dp, colors.lineStrong, WireShape)
                .cornerBrackets(color = colors.accent, length = 6.dp, strokeWidth = 1.5.dp)
                .padding(vertical = 4.dp),
            content = content,
        )
    }
}

@Composable
fun WireDropdownItem(
    text: String,
    onClick: () -> Unit,
    leadingIcon: Int? = null,
    selected: Boolean = false,
    destructive: Boolean = false,
) {
    val colors = WireTheme.colors
    val fg = when {
        destructive -> colors.danger
        selected -> colors.accent
        else -> colors.textPrimary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) colors.accentDim else Color.Transparent)
            .wireClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (leadingIcon != null) {
            WireIcon(
                painter = painterResource(leadingIcon),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
        }
        WireText(
            text = text.uppercase(),
            style = WireTheme.type.label.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fg,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            WireText(
                text = "●",
                style = WireTheme.type.labelSmall,
                color = colors.accent,
            )
        }
    }
}
