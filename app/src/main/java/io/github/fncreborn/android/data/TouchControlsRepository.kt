package io.github.fncreborn.android.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object TouchControlsRepository {
    private const val FILE_NAME = "touch_controls_config.json"
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun defaultConfig(): TouchControlsConfig = TouchControlsConfig(
        controls = defaultControls(),
        macros = defaultMacros()
    )

    fun defaultControls(): List<TouchControlItem> = listOf(
        TouchControlItem(
            id = "left_stick",
            label = "L-STICK",
            type = TouchControlType.LEFT_STICK,
            xFraction = 0.14f,
            yFraction = 0.64f,
            scalePercent = 110
        ),
        TouchControlItem(
            id = "dpad",
            label = "D-PAD",
            type = TouchControlType.DPAD,
            xFraction = 0.28f,
            yFraction = 0.80f,
            scalePercent = 95
        ),
        TouchControlItem(
            id = "right_stick",
            label = "R-STICK",
            type = TouchControlType.RIGHT_STICK,
            xFraction = 0.72f,
            yFraction = 0.78f,
            scalePercent = 110
        ),
        TouchControlItem(
            id = "btn_a",
            label = "A",
            type = TouchControlType.BUTTON_A,
            xFraction = 0.86f,
            yFraction = 0.68f,
            scalePercent = 100
        ),
        TouchControlItem(
            id = "btn_b",
            label = "B",
            type = TouchControlType.BUTTON_B,
            xFraction = 0.93f,
            yFraction = 0.56f,
            scalePercent = 100
        ),
        TouchControlItem(
            id = "btn_x",
            label = "X",
            type = TouchControlType.BUTTON_X,
            xFraction = 0.79f,
            yFraction = 0.56f,
            scalePercent = 100
        ),
        TouchControlItem(
            id = "btn_y",
            label = "Y",
            type = TouchControlType.BUTTON_Y,
            xFraction = 0.86f,
            yFraction = 0.44f,
            scalePercent = 100
        ),
        TouchControlItem(
            id = "btn_lb",
            label = "LB",
            type = TouchControlType.BUTTON_LB,
            xFraction = 0.12f,
            yFraction = 0.24f,
            scalePercent = 100
        ),
        TouchControlItem(
            id = "btn_lt",
            label = "LT",
            type = TouchControlType.BUTTON_LT,
            xFraction = 0.12f,
            yFraction = 0.11f,
            scalePercent = 100
        ),
        TouchControlItem(
            id = "btn_rb",
            label = "RB",
            type = TouchControlType.BUTTON_RB,
            xFraction = 0.88f,
            yFraction = 0.24f,
            scalePercent = 100
        ),
        TouchControlItem(
            id = "btn_rt",
            label = "RT",
            type = TouchControlType.BUTTON_RT,
            xFraction = 0.88f,
            yFraction = 0.11f,
            scalePercent = 100
        ),
        TouchControlItem(
            id = "btn_back",
            label = "BACK",
            type = TouchControlType.BUTTON_BACK,
            xFraction = 0.41f,
            yFraction = 0.11f,
            scalePercent = 90
        ),
        TouchControlItem(
            id = "btn_start",
            label = "START",
            type = TouchControlType.BUTTON_START,
            xFraction = 0.59f,
            yFraction = 0.11f,
            scalePercent = 90
        )
    )

    fun defaultMacros(): List<TouchMacro> = listOf(
        TouchMacro(
            id = "macro_12_combo",
            name = "1-2 Combo",
            repeatWhileHeld = false,
            steps = listOf(
                MacroStep(id = "step_1", inputs = listOf("RS-UP"), holdMs = 90L, delayAfterMs = 70L),
                MacroStep(id = "step_2", inputs = listOf("RS-RIGHT"), holdMs = 110L, delayAfterMs = 50L)
            )
        ),
        TouchMacro(
            id = "macro_power_body",
            name = "Power Hook",
            repeatWhileHeld = false,
            steps = listOf(
                MacroStep(id = "step_pb", inputs = listOf("RB", "RS-LEFT"), holdMs = 140L, delayAfterMs = 60L)
            )
        )
    )

    fun load(context: Context): TouchControlsConfig {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.isFile) return defaultConfig()
        return try {
            val loaded = json.decodeFromString<TouchControlsConfig>(file.readText())
            loaded.copy(controls = loaded.controls.map { it.clamped() })
        } catch (_: Exception) {
            defaultConfig()
        }
    }

    fun save(context: Context, config: TouchControlsConfig) {
        val clean = config.copy(controls = config.controls.map { it.clamped() })
        val file = File(context.filesDir, FILE_NAME)
        file.writeText(json.encodeToString(clean))
    }
}
