package io.github.controlbridge.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.controlbridge.WireTheme
import io.github.controlbridge.buildWireColors
import io.github.controlbridge.models.Mode
import io.github.controlbridge.ui.components.WireDivider
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.wireClickable

@Composable
fun ModeSwitchPanel(
    isVisible: Boolean,
    modes: List<Mode>,
    activeModeId: String,
    onModeSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = WireTheme.colors
    // Always pure OLED black over the landscape controller canvas, preserving user's neon accent
    val colors = buildWireColors(
        darkTheme = true,
        accentPreset = themeColors.accentPreset,
        fullNeon = themeColors.fullNeon,
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (isVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA000000))
                    .wireClickable { onDismiss() }
            )
        }

        AnimatedVisibility(
            visible = isVisible,
            enter = slideInHorizontally(tween(180), initialOffsetX = { it }),
            exit = slideOutHorizontally(tween(160), targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Column(
                modifier = Modifier
                    .width(240.dp)
                    .fillMaxHeight()
                    .background(Color(0xF5000000), WireShape)
                    .border(width = 1.dp, color = colors.accent, shape = WireShape)
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WireText(
                        text = "// MODES",
                        style = WireTheme.type.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                    )
                    WireText(
                        text = "✕",
                        style = WireTheme.type.mono,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .wireClickable { onDismiss() }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }

                Spacer(Modifier.height(10.dp))
                WireDivider(color = colors.line)
                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    modes.forEach { mode ->
                        val isActive = mode.id == activeModeId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isActive) colors.accentDim else Color.Transparent,
                                    WireShape,
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isActive) colors.accent else colors.line,
                                    shape = WireShape,
                                )
                                .wireClickable {
                                    onModeSelected(mode.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        if (isActive) colors.accent else Color.Transparent,
                                        WireShape,
                                    )
                                    .border(
                                        1.dp,
                                        if (isActive) colors.accent else colors.textMuted,
                                        WireShape,
                                    )
                            )
                            Spacer(Modifier.width(10.dp))
                            WireText(
                                text = mode.name.uppercase(),
                                color = if (isActive) colors.accent else colors.textPrimary,
                                style = WireTheme.type.label.copy(
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
