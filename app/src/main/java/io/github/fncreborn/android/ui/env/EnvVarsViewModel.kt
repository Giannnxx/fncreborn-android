package io.github.fncreborn.android.ui.env

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import io.github.fncreborn.android.data.EnvVarEntry
import io.github.fncreborn.android.data.EnvVarPreset
import io.github.fncreborn.android.data.EnvVarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class EnvVarsUiState(
    val entries: List<EnvVarEntry> = emptyList(),
    val presets: List<EnvVarPreset> = EnvVarRepository.PRESETS,
    val editingEntry: EnvVarEntry? = null,
    val isDialogOpen: Boolean = false,
    val validationError: String = ""
)

class EnvVarsViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(EnvVarsUiState())
    val uiState: StateFlow<EnvVarsUiState> = _uiState.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        val loaded = EnvVarRepository.load(getApplication())
        _uiState.update { it.copy(entries = loaded) }
    }

    fun openAddDialog(presetKey: String = "", presetValue: String = "") {
        _uiState.update {
            it.copy(
                editingEntry = if (presetKey.isNotEmpty()) {
                    EnvVarEntry(id = "", key = presetKey, value = presetValue, enabled = true)
                } else {
                    null
                },
                isDialogOpen = true,
                validationError = ""
            )
        }
    }

    fun openEditDialog(entry: EnvVarEntry) {
        _uiState.update {
            it.copy(
                editingEntry = entry,
                isDialogOpen = true,
                validationError = ""
            )
        }
    }

    fun dismissDialog() {
        _uiState.update {
            it.copy(isDialogOpen = false, editingEntry = null, validationError = "")
        }
    }

    fun saveEntry(rawKey: String, rawValue: String) {
        val key = rawKey.trim()
        if (key.isEmpty()) {
            _uiState.update { it.copy(validationError = "Variable name cannot be empty.") }
            return
        }
        if (key.contains('=') || key.any { it.isWhitespace() }) {
            _uiState.update { it.copy(validationError = "Variable name cannot contain spaces or '='.") }
            return
        }
        val current = _uiState.value.entries.toMutableList()
        val editing = _uiState.value.editingEntry
        if (editing != null && editing.id.isNotEmpty()) {
            val idx = current.indexOfFirst { it.id == editing.id }
            if (idx >= 0) {
                current[idx] = editing.copy(key = key, value = rawValue)
            }
        } else {
            val existingIdx = current.indexOfFirst { it.key == key }
            if (existingIdx >= 0) {
                current[existingIdx] = current[existingIdx].copy(value = rawValue, enabled = true)
            } else {
                current.add(
                    EnvVarEntry(
                        id = UUID.randomUUID().toString(),
                        key = key,
                        value = rawValue,
                        enabled = true
                    )
                )
            }
        }
        persist(current)
        _uiState.update {
            it.copy(
                entries = current,
                isDialogOpen = false,
                editingEntry = null,
                validationError = ""
            )
        }
    }

    fun toggleEnabled(id: String) {
        val updated = _uiState.value.entries.map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it
        }
        persist(updated)
        _uiState.update { it.copy(entries = updated) }
    }

    fun deleteEntry(id: String) {
        val updated = _uiState.value.entries.filterNot { it.id == id }
        persist(updated)
        _uiState.update { it.copy(entries = updated) }
    }

    private fun persist(entries: List<EnvVarEntry>) {
        EnvVarRepository.save(getApplication(), entries)
    }
}
