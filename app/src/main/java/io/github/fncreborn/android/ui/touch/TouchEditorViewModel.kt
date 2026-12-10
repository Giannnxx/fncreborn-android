package io.github.fncreborn.android.ui.touch

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import io.github.fncreborn.android.data.MacroStep
import io.github.fncreborn.android.data.TouchControlItem
import io.github.fncreborn.android.data.TouchControlType
import io.github.fncreborn.android.data.TouchControlsConfig
import io.github.fncreborn.android.data.TouchControlsRepository
import io.github.fncreborn.android.data.TouchMacro
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class TouchEditorUiState(
    val controls: List<TouchControlItem> = emptyList(),
    val macros: List<TouchMacro> = emptyList(),
    val selectedControlId: String? = null,
    val isTestMode: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val showSavedBanner: Boolean = false,
    val showAddControlDialog: Boolean = false,
    val showMacrosDialog: Boolean = false,
    val editingMacro: TouchMacro? = null
) {
    val selectedControl: TouchControlItem?
        get() = controls.firstOrNull { it.id == selectedControlId }
}

class TouchEditorViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(TouchEditorUiState())
    val uiState: StateFlow<TouchEditorUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val loaded = TouchControlsRepository.load(getApplication())
        _uiState.update {
            TouchEditorUiState(
                controls = loaded.controls,
                macros = loaded.macros,
                selectedControlId = loaded.controls.firstOrNull()?.id
            )
        }
    }

    fun selectControl(id: String?) {
        _uiState.update { it.copy(selectedControlId = id, showSavedBanner = false) }
    }

    fun moveControlBy(id: String, deltaXFraction: Float, deltaYFraction: Float) {
        _uiState.update { state ->
            val updated = state.controls.map { item ->
                if (item.id == id) {
                    item.copy(
                        xFraction = item.xFraction + deltaXFraction,
                        yFraction = item.yFraction + deltaYFraction
                    ).clamped()
                } else {
                    item
                }
            }
            state.copy(
                controls = updated,
                selectedControlId = id,
                hasUnsavedChanges = true,
                showSavedBanner = false
            )
        }
    }

    fun setSelectedScalePercent(percent: Int) {
        val targetId = _uiState.value.selectedControlId ?: return
        _uiState.update { state ->
            val updated = state.controls.map { item ->
                if (item.id == targetId) item.copy(scalePercent = percent).clamped() else item
            }
            state.copy(controls = updated, hasUnsavedChanges = true, showSavedBanner = false)
        }
    }

    fun setSelectedOpacityPercent(percent: Int) {
        val targetId = _uiState.value.selectedControlId ?: return
        _uiState.update { state ->
            val updated = state.controls.map { item ->
                if (item.id == targetId) item.copy(opacityPercent = percent).clamped() else item
            }
            state.copy(controls = updated, hasUnsavedChanges = true, showSavedBanner = false)
        }
    }

    fun removeSelectedControl() {
        val targetId = _uiState.value.selectedControlId ?: return
        _uiState.update { state ->
            val remaining = state.controls.filterNot { it.id == targetId }
            state.copy(
                controls = remaining,
                selectedControlId = remaining.firstOrNull()?.id,
                hasUnsavedChanges = true,
                showSavedBanner = false
            )
        }
    }

    fun addControl(type: TouchControlType, macro: TouchMacro? = null) {
        val newItem = TouchControlItem(
            id = UUID.randomUUID().toString(),
            label = macro?.name ?: type.defaultLabel,
            type = type,
            xFraction = 0.50f,
            yFraction = 0.50f,
            scalePercent = if (type.isStickOrPad) 110 else 100,
            macroId = macro?.id
        ).clamped()
        _uiState.update { state ->
            state.copy(
                controls = state.controls + newItem,
                selectedControlId = newItem.id,
                hasUnsavedChanges = true,
                showSavedBanner = false,
                showAddControlDialog = false
            )
        }
    }

    fun saveLayout() {
        val state = _uiState.value
        TouchControlsRepository.save(
            getApplication(),
            TouchControlsConfig(controls = state.controls, macros = state.macros)
        )
        _uiState.update { it.copy(hasUnsavedChanges = false, showSavedBanner = true) }
    }

    fun resetToDefault() {
        val defaults = TouchControlsRepository.defaultConfig()
        TouchControlsRepository.save(getApplication(), defaults)
        _uiState.update {
            it.copy(
                controls = defaults.controls,
                macros = defaults.macros,
                selectedControlId = defaults.controls.firstOrNull()?.id,
                hasUnsavedChanges = false,
                showSavedBanner = true
            )
        }
    }

    fun toggleTestMode() {
        _uiState.update { it.copy(isTestMode = !it.isTestMode) }
    }

    fun openAddControlDialog() {
        _uiState.update { it.copy(showAddControlDialog = true) }
    }

    fun dismissAddControlDialog() {
        _uiState.update { it.copy(showAddControlDialog = false) }
    }

    fun openMacrosDialog() {
        _uiState.update { it.copy(showMacrosDialog = true, editingMacro = null) }
    }

    fun dismissMacrosDialog() {
        _uiState.update { it.copy(showMacrosDialog = false, editingMacro = null) }
    }

    fun startEditingMacro(macro: TouchMacro?) {
        val target = macro ?: TouchMacro(
            id = "",
            name = "Custom Combo",
            repeatWhileHeld = false,
            steps = listOf(MacroStep(inputs = listOf("A"), holdMs = 120L, delayAfterMs = 60L))
        )
        _uiState.update { it.copy(editingMacro = target) }
    }

    fun cancelEditingMacro() {
        _uiState.update { it.copy(editingMacro = null) }
    }

    fun saveMacro(macro: TouchMacro, addToCanvasIfNew: Boolean) {
        val trimmedName = macro.name.trim().ifEmpty { "Macro" }
        val cleanSteps = macro.steps.filter { it.inputs.isNotEmpty() }
        if (cleanSteps.isEmpty()) return

        val isNew = macro.id.isEmpty()
        val finalMacro = macro.copy(
            id = if (isNew) UUID.randomUUID().toString() else macro.id,
            name = trimmedName,
            steps = cleanSteps
        )

        _uiState.update { state ->
            val updatedMacros = if (isNew) {
                state.macros + finalMacro
            } else {
                state.macros.map { if (it.id == finalMacro.id) finalMacro else it }
            }
            var updatedControls = state.controls.map { ctrl ->
                if (ctrl.macroId == finalMacro.id) ctrl.copy(label = finalMacro.name) else ctrl
            }
            var newSelected = state.selectedControlId
            if (addToCanvasIfNew && updatedControls.none { it.macroId == finalMacro.id }) {
                val added = TouchControlItem(
                    id = UUID.randomUUID().toString(),
                    label = finalMacro.name,
                    type = TouchControlType.MACRO,
                    xFraction = 0.50f,
                    yFraction = 0.50f,
                    scalePercent = 120,
                    macroId = finalMacro.id
                )
                updatedControls = updatedControls + added
                newSelected = added.id
            }
            val next = state.copy(
                macros = updatedMacros,
                controls = updatedControls,
                selectedControlId = newSelected,
                editingMacro = null,
                hasUnsavedChanges = true,
                showSavedBanner = false
            )
            TouchControlsRepository.save(
                getApplication(),
                TouchControlsConfig(controls = next.controls, macros = next.macros)
            )
            next.copy(hasUnsavedChanges = false, showSavedBanner = true)
        }
    }

    fun deleteMacro(macroId: String) {
        _uiState.update { state ->
            val updatedMacros = state.macros.filterNot { it.id == macroId }
            val updatedControls = state.controls.filterNot { it.macroId == macroId }
            val next = state.copy(
                macros = updatedMacros,
                controls = updatedControls,
                selectedControlId = updatedControls.firstOrNull()?.id,
                editingMacro = null,
                hasUnsavedChanges = true
            )
            TouchControlsRepository.save(
                getApplication(),
                TouchControlsConfig(controls = next.controls, macros = next.macros)
            )
            next.copy(hasUnsavedChanges = false, showSavedBanner = true)
        }
    }
}
