package io.github.fncreborn.android.ui.env

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.fncreborn.android.R
import io.github.fncreborn.android.data.EnvVarEntry
import io.github.fncreborn.android.ui.components.FncActionButton
import io.github.fncreborn.android.ui.components.FncHeroHeader
import io.github.fncreborn.android.ui.components.FncSectionHeader
import io.github.fncreborn.android.ui.theme.BeltGold
import io.github.fncreborn.android.ui.theme.GloveCrimson
import io.github.fncreborn.android.ui.theme.MutedStone
import io.github.fncreborn.android.ui.theme.RingBackground
import io.github.fncreborn.android.ui.theme.RingBorder
import io.github.fncreborn.android.ui.theme.RingSurface
import io.github.fncreborn.android.ui.theme.RingSurfaceElevated
import io.github.fncreborn.android.ui.theme.TapeCream

@Composable
fun EnvVarsScreen(
    viewModel: EnvVarsViewModel,
    onDone: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.reload()
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(RingBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onDone,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("env_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TapeCream
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.env_title).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TapeCream
                    )
                }
            }

            item {
                FncHeroHeader(
                    title = stringResource(R.string.env_title),
                    subtitle = stringResource(R.string.env_subtitle),
                    showHeroBackdrop = false
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                FncActionButton(
                    label = stringResource(R.string.env_add_variable),
                    onClick = { viewModel.openAddDialog() },
                    primary = true,
                    icon = Icons.Rounded.Add,
                    testTag = "env_add_button"
                )
            }

            item {
                FncSectionHeader(
                    title = stringResource(R.string.env_custom_list),
                    icon = Icons.Rounded.Terminal
                )
            }

            if (state.entries.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RingSurface,
                        border = BorderStroke(1.dp, RingBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.env_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedStone,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.entries, key = { it.id }) { entry ->
                    EnvVarRowCard(
                        entry = entry,
                        onToggle = { viewModel.toggleEnabled(entry.id) },
                        onEdit = { viewModel.openEditDialog(entry) },
                        onDelete = { viewModel.deleteEntry(entry.id) }
                    )
                }
            }

            item {
                FncSectionHeader(title = stringResource(R.string.env_presets))
            }

            items(state.presets, key = { it.key }) { preset ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RingSurface,
                    border = BorderStroke(1.dp, RingBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.openAddDialog(preset.key, preset.value) }
                        .testTag("env_preset_${preset.key}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${preset.key}=${preset.value}",
                                style = MaterialTheme.typography.labelMedium,
                                color = BeltGold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = preset.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedStone
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add),
                            tint = TapeCream,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                FncActionButton(
                    label = stringResource(R.string.action_done),
                    onClick = onDone,
                    testTag = "env_done_button"
                )
            }
        }
    }

    if (state.isDialogOpen) {
        EnvVarEditDialog(
            initialKey = state.editingEntry?.key.orEmpty(),
            initialValue = state.editingEntry?.value.orEmpty(),
            validationError = state.validationError,
            onDismiss = { viewModel.dismissDialog() },
            onSave = { k, v -> viewModel.saveEntry(k, v) }
        )
    }
}

@Composable
private fun EnvVarRowCard(
    entry: EnvVarEntry,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = RingSurface,
        border = BorderStroke(1.dp, if (entry.enabled) BeltGold.copy(alpha = 0.35f) else RingBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("env_row_${entry.key}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .alpha(if (entry.enabled) 1f else 0.55f)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.key,
                    style = MaterialTheme.typography.labelMedium,
                    color = BeltGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.value.ifEmpty { "(empty string)" },
                    style = MaterialTheme.typography.bodySmall,
                    color = TapeCream,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = entry.enabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = RingBackground,
                    checkedTrackColor = BeltGold,
                    uncheckedThumbColor = MutedStone,
                    uncheckedTrackColor = RingSurfaceElevated
                ),
                modifier = Modifier.testTag("env_toggle_${entry.key}")
            )
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("env_edit_${entry.key}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.cd_edit),
                    tint = TapeCream
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("env_delete_${entry.key}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = GloveCrimson
                )
            }
        }
    }
}

@Composable
private fun EnvVarEditDialog(
    initialKey: String,
    initialValue: String,
    validationError: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var keyText by remember(initialKey) { mutableStateOf(initialKey) }
    var valueText by remember(initialValue) { mutableStateOf(initialValue) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BeltGold,
        unfocusedBorderColor = RingBorder,
        focusedTextColor = TapeCream,
        unfocusedTextColor = TapeCream,
        focusedLabelColor = BeltGold,
        unfocusedLabelColor = MutedStone,
        cursorColor = BeltGold
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RingSurface,
        titleContentColor = TapeCream,
        textContentColor = TapeCream,
        title = {
            Text(
                text = if (initialKey.isEmpty()) "Add Variable" else "Edit Variable",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = keyText,
                    onValueChange = { keyText = it },
                    label = { Text(stringResource(R.string.env_key_label)) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("env_dialog_key_input")
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text(stringResource(R.string.env_value_label)) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("env_dialog_value_input")
                )
                if (validationError.isNotEmpty()) {
                    Text(
                        text = validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = GloveCrimson
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(keyText, valueText) },
                modifier = Modifier.testTag("env_dialog_save_button")
            ) {
                Text(stringResource(R.string.action_save), color = BeltGold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("env_dialog_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel), color = MutedStone)
            }
        }
    )
}
