package io.github.controlbridge.models

enum class ButtonStyle(
    val id: String,
    val displayName: String,
) {
    XBOX("xbox", "Xbox"),
    PLAYSTATION("playstation", "PlayStation");

    companion object {
        fun fromId(id: String): ButtonStyle = entries.firstOrNull { it.id == id } ?: XBOX
    }
}

fun GamepadKey.displayLabel(style: ButtonStyle): String = when (style) {
    ButtonStyle.XBOX -> when (this) {
        GamepadKey.DPAD_UP -> "D-UP"
        GamepadKey.DPAD_DOWN -> "D-DN"
        GamepadKey.DPAD_LEFT -> "D-LT"
        GamepadKey.DPAD_RIGHT -> "D-RT"
        else -> name
    }

    ButtonStyle.PLAYSTATION -> when (this) {
        GamepadKey.A -> "✕"
        GamepadKey.B -> "○"
        GamepadKey.X -> "□"
        GamepadKey.Y -> "△"
        GamepadKey.LB -> "L1"
        GamepadKey.RB -> "R1"
        GamepadKey.LT -> "L2"
        GamepadKey.RT -> "R2"
        GamepadKey.L3 -> "L3"
        GamepadKey.R3 -> "R3"
        GamepadKey.START, GamepadKey.MENU -> "OPTIONS"
        GamepadKey.SELECT, GamepadKey.VIEW -> "SHARE"
        GamepadKey.DPAD_UP -> "D-UP"
        GamepadKey.DPAD_DOWN -> "D-DN"
        GamepadKey.DPAD_LEFT -> "D-LT"
        GamepadKey.DPAD_RIGHT -> "D-RT"
    }
}
