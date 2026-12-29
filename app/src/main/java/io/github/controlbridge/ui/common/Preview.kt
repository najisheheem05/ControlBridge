/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.controlbridge.ControlBridgeTheme
import io.github.controlbridge.WireTheme

@Composable
fun ComposePreview(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    ControlBridgeTheme {
        Box(modifier = modifier.background(WireTheme.colors.background)) {
            content()
        }
    }
}
