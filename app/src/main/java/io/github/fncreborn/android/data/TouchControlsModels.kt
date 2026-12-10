package io.github.fncreborn.android.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class TouchControlType(
    val defaultLabel: String,
    val isStickOrPad: Boolean = false
) {
    BUTTON_A("A"),
    BUTTON_B("B"),
    BUTTON_X("X"),
    BUTTON_Y("Y"),
    BUTTON_LB("LB"),
    BUTTON_RB("RB"),
    BUTTON_LT("LT"),
    BUTTON_RT("RT"),
    BUTTON_BACK("BACK"),
    BUTTON_START("START"),
    BUTTON_LS("LS"),
    BUTTON_RS("RS"),
    DPAD("D-PAD", isStickOrPad = true),
    LEFT_STICK("L-STICK", isStickOrPad = true),
    RIGHT_STICK("R-STICK", isStickOrPad = true),
    MACRO("MACRO")
}

@Serializable
data class TouchControlItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val type: TouchControlType,
    val xFraction: Float,
    val yFraction: Float,
    val scalePercent: Int = 100,
    val opacityPercent: Int = 80,
    val macroId: String? = null
) {
    fun clamped(): TouchControlItem = copy(
        xFraction = xFraction.coerceIn(0.03f, 0.97f),
        yFraction = yFraction.coerceIn(0.04f, 0.96f),
        scalePercent = scalePercent.coerceIn(MIN_SCALE_PERCENT, MAX_SCALE_PERCENT),
        opacityPercent = opacityPercent.coerceIn(20, 100)
    )

    companion object {
        const val MIN_SCALE_PERCENT = 50
        const val MAX_SCALE_PERCENT = 1000
    }
}

@Serializable
data class MacroStep(
    val id: String = UUID.randomUUID().toString(),
    val inputs: List<String>,
    val holdMs: Long = 120L,
    val delayAfterMs: Long = 60L
)

@Serializable
data class TouchMacro(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val repeatWhileHeld: Boolean = false,
    val steps: List<MacroStep> = emptyList()
)

@Serializable
data class TouchControlsConfig(
    val controls: List<TouchControlItem>,
    val macros: List<TouchMacro>
)

object MacroInputs {
    val ALL = listOf(
        "A", "B", "X", "Y",
        "LB", "RB", "LT", "RT",
        "BACK", "START", "LS", "RS",
        "D-UP", "D-DOWN", "D-LEFT", "D-RIGHT",
        "LS-UP", "LS-DOWN", "LS-LEFT", "LS-RIGHT",
        "RS-UP", "RS-DOWN", "RS-LEFT", "RS-RIGHT"
    )
}
