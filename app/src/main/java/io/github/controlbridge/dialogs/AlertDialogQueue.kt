/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge.dialogs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.github.controlbridge.WireTheme
import io.github.controlbridge.ui.components.WireButton
import io.github.controlbridge.ui.components.WireDialog
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTextButton
import io.github.controlbridge.ui.components.WireTextField

sealed interface AppDialog {
    data class Message(
        val title: String,
        val message: String,
        val confirmText: String = "OK",
        val dismissText: String = "Cancel",
        val dismissible: Boolean = true,
        val centered: Boolean = false,
        val onConfirm: () -> Unit = {}
    ) : AppDialog

    data class Input(
        val title: String,
        val placeholder: String? = null,
        val confirmText: String = "OK",
        val initialValue: String = "",
        val isValid: (String) -> Boolean = { true },
        val onConfirm: (String) -> Unit
    ) : AppDialog
}

object AlertDialogQueue {

    private val _queue = mutableStateListOf<AppDialog>()
    val queue: List<AppDialog> = _queue

    fun show(dialog: AppDialog) {
        _queue.add(dialog)
    }

    fun dismissCurrent() {
        if (_queue.isNotEmpty()) {
            _queue.removeAt(0)
        }
    }

    val current: AppDialog?
        get() = _queue.firstOrNull()
}

@Composable
fun AlertDialogHost() {
    val dialog = AlertDialogQueue.current ?: return
    val colors = WireTheme.colors

    when (dialog) {
        is AppDialog.Message -> {
            WireDialog(
                onDismissRequest = {
                    if (dialog.dismissible) {
                        AlertDialogQueue.dismissCurrent()
                    }
                },
                title = dialog.title,
                borderColor = if (!dialog.dismissible) colors.danger else colors.lineStrong,
                dismissOnBackPress = dialog.dismissible,
                dismissOnClickOutside = dialog.dismissible,
                content = {
                    WireText(
                        text = dialog.message,
                        style = WireTheme.type.body,
                        color = colors.textSecondary,
                        textAlign = if (dialog.centered) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                footer = {
                    if (dialog.dismissible) {
                        WireTextButton(
                            text = dialog.dismissText,
                            color = colors.textSecondary,
                            onClick = { AlertDialogQueue.dismissCurrent() },
                        )
                    }
                    WireButton(
                        text = dialog.confirmText,
                        accentColor = if (!dialog.dismissible) colors.danger else colors.accent,
                        onClick = {
                            dialog.onConfirm()
                            AlertDialogQueue.dismissCurrent()
                        },
                        modifier = if (dialog.centered) Modifier.fillMaxWidth() else Modifier,
                    )
                },
            )
        }

        is AppDialog.Input -> {
            var text by remember(dialog) { mutableStateOf(dialog.initialValue) }
            val valid = dialog.isValid(text)

            WireDialog(
                onDismissRequest = { AlertDialogQueue.dismissCurrent() },
                title = dialog.title,
                content = {
                    WireTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = dialog.placeholder,
                        singleLine = true,
                        isError = !valid,
                    )
                },
                footer = {
                    WireTextButton(
                        text = "Cancel",
                        color = colors.textSecondary,
                        onClick = { AlertDialogQueue.dismissCurrent() },
                    )
                    WireButton(
                        text = dialog.confirmText,
                        enabled = valid,
                        onClick = {
                            dialog.onConfirm(text)
                            AlertDialogQueue.dismissCurrent()
                        },
                    )
                },
            )
        }
    }
}
