package io.github.fncreborn.android.ui.controls

import android.app.Application
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import io.github.fncreborn.android.data.GameSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.IOException
import java.util.LinkedHashMap

data class ControllerInputRow(
    val key: String,
    val label: String,
    val mappedPhysicalLabel: String,
    val isListening: Boolean
)

data class ControlsUiState(
    val rows: List<ControllerInputRow> = emptyList(),
    val listeningIndex: Int = -1,
    val listeningLabel: String? = null,
    val errorMessage: String = ""
)

class ControlsViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        val INPUTS = arrayOf(
            "a" to "A",
            "b" to "B",
            "x" to "X",
            "y" to "Y",
            "lb" to "LB",
            "rb" to "RB",
            "lt" to "LT",
            "rt" to "RT",
            "back" to "Back",
            "start" to "Start",
            "ls" to "Left stick click",
            "rs" to "Right stick click",
            "up" to "D-pad up",
            "down" to "D-pad down",
            "left" to "D-pad left",
            "right" to "D-pad right"
        )
        private const val NINTENDO_LAYOUT = "a=b,b=a,x=y,y=x"
    }

    private val map = LinkedHashMap<String, String>()
    private var axisHeld = false
    private var axisArmed = false

    private val _uiState = MutableStateFlow(ControlsUiState())
    val uiState: StateFlow<ControlsUiState> = _uiState.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        parse(GameSettings.getText(getApplication(), GameSettings.BUTTON_MAP))
        publishState(listeningIndex = -1, error = "")
    }

    fun applyXboxLayout() {
        map.clear()
        saveAndRefresh()
    }

    fun applyNintendoLayout() {
        parse(NINTENDO_LAYOUT)
        saveAndRefresh()
    }

    fun startListening(index: Int) {
        axisArmed = !axisHeld
        publishState(listeningIndex = index, error = "")
    }

    fun cancelListening(): Boolean {
        if (_uiState.value.listeningIndex < 0) return false
        publishState(listeningIndex = -1, error = "")
        return true
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val listening = _uiState.value.listeningIndex
        if (listening < 0) return false
        val name = nameForKey(event.keyCode) ?: return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            assign(listening, name)
        }
        return true
    }

    fun handleGenericMotionEvent(event: MotionEvent): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) == 0) return false
        val left = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE)
        )
        val right = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS)
        )
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val name = when {
            left > 0.5f -> "lt"
            right > 0.5f -> "rt"
            hatY < -0.5f -> "up"
            hatY > 0.5f -> "down"
            hatX < -0.5f -> "left"
            hatX > 0.5f -> "right"
            else -> null
        }
        axisHeld = name != null
        val listening = _uiState.value.listeningIndex
        if (listening < 0) return false
        if (name == null) {
            axisArmed = true
        } else if (axisArmed) {
            assign(listening, name)
        }
        return true
    }

    private fun assign(index: Int, physical: String) {
        map[INPUTS[index].first] = physical
        saveAndRefresh()
    }

    private fun saveAndRefresh() {
        val text = buildString {
            for ((k, v) in map) {
                if (k != v) {
                    if (isNotEmpty()) append(',')
                    append(k).append('=').append(v)
                }
            }
        }
        try {
            GameSettings.setText(getApplication(), GameSettings.BUTTON_MAP, text)
            publishState(listeningIndex = -1, error = "")
        } catch (e: IOException) {
            publishState(listeningIndex = -1, error = e.message ?: e.toString())
        }
    }

    private fun parse(text: String) {
        map.clear()
        for (pair in text.split(",")) {
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val k = pair.substring(0, eq)
                val v = pair.substring(eq + 1)
                if (label(k) != null && label(v) != null) {
                    map[k] = v
                }
            }
        }
    }

    private fun publishState(listeningIndex: Int, error: String) {
        val rows = INPUTS.mapIndexed { idx, (key, label) ->
            val physical = map[key] ?: key
            ControllerInputRow(
                key = key,
                label = label,
                mappedPhysicalLabel = label(physical) ?: physical,
                isListening = idx == listeningIndex
            )
        }
        _uiState.update {
            ControlsUiState(
                rows = rows,
                listeningIndex = listeningIndex,
                listeningLabel = if (listeningIndex in INPUTS.indices) INPUTS[listeningIndex].second else null,
                errorMessage = error
            )
        }
    }

    private fun label(name: String): String? =
        INPUTS.firstOrNull { it.first == name }?.second

    private fun nameForKey(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> "a"
        KeyEvent.KEYCODE_BUTTON_B -> "b"
        KeyEvent.KEYCODE_BUTTON_X -> "x"
        KeyEvent.KEYCODE_BUTTON_Y -> "y"
        KeyEvent.KEYCODE_BUTTON_L1 -> "lb"
        KeyEvent.KEYCODE_BUTTON_R1 -> "rb"
        KeyEvent.KEYCODE_BUTTON_L2 -> "lt"
        KeyEvent.KEYCODE_BUTTON_R2 -> "rt"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "back"
        KeyEvent.KEYCODE_BUTTON_START -> "start"
        KeyEvent.KEYCODE_BUTTON_THUMBL -> "ls"
        KeyEvent.KEYCODE_BUTTON_THUMBR -> "rs"
        KeyEvent.KEYCODE_DPAD_UP -> "up"
        KeyEvent.KEYCODE_DPAD_DOWN -> "down"
        KeyEvent.KEYCODE_DPAD_LEFT -> "left"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "right"
        else -> null
    }
}
