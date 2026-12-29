/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge

import io.github.controlbridge.ui.main.ReceiverPlatform
import io.github.controlbridge.ui.main.SetupStepKind
import io.github.controlbridge.ui.main.VIGEM_RELEASES_URL
import io.github.controlbridge.ui.main.buildSetupSteps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupStepsTest {

    @Test
    fun windowsFlowIncludesViGEmAndExcludesLinuxSteps() {
        val steps = buildSetupSteps(ReceiverPlatform.WINDOWS)

        assertEquals(5, steps.size)
        assertEquals(SetupStepKind.PLATFORM_SELECT, steps.first().kind)
        assertEquals(SetupStepKind.CONNECT, steps.last().kind)
        assertTrue(steps.any { it.url == VIGEM_RELEASES_URL })
        assertTrue(steps.any { it.title.contains("Windows", ignoreCase = true) })
        assertFalse(steps.any { it.title.contains("uinput", ignoreCase = true) })
    }

    @Test
    fun linuxFlowIncludesUinputAndFirewallCommandsWithoutViGEm() {
        val steps = buildSetupSteps(ReceiverPlatform.LINUX)

        assertEquals(5, steps.size)
        assertEquals(SetupStepKind.PLATFORM_SELECT, steps.first().kind)
        assertEquals(SetupStepKind.CONNECT, steps.last().kind)
        assertFalse(steps.any { it.url == VIGEM_RELEASES_URL })
        assertTrue(steps.any { it.title.contains("Linux", ignoreCase = true) })
        assertTrue(steps.any { step -> step.commands.any { it.command.contains("modprobe uinput") } })
        assertTrue(steps.any { step -> step.commands.any { it.command.contains("ufw allow") } })
        assertTrue(steps.any { step -> step.commands.any { it.command.contains("firewall-cmd") } })
    }
}
