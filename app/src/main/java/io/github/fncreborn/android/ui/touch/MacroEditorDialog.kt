package io.github.fncreborn.android.ui.touch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fncreborn.android.R
import io.github.fncreborn.android.data.MacroInputs
import io.github.fncreborn.android.data.MacroStep
import io.github.fncreborn.android.data.TouchControlType
import io.github.fncreborn.android.data.TouchMacro
import io.github.fncreborn.android.ui.theme.BeltGold
import io.github.fncreborn.android.ui.theme.GloveCrimson
import io.github.fncreborn.android.ui.theme.MutedStone
import io.github.fncreborn.android.ui.theme.RingBackground
import io.github.fncreborn.android.ui.theme.RingBorder
import io.github.fncreborn.android.ui.theme.RingSurface
import io.github.fncreborn.android.ui.theme.RingSurfaceElevated
import io.github.fncreborn.android.ui.theme.TapeCream
import java.util.UUID
import kotlin.math.roundToLong

@Composable
fun AddControlDialog(
    macros: List<TouchMacro>,
    onAddStandard: (TouchControlType) -> Unit,
    onAddMacro: (TouchMacro) -> Unit,
    onDismiss: () -> Unit
) {
    val standardTypes = remember {
        TouchControlType.entries.filter { it != TouchControlType.MACRO }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RingSurface,
        titleContentColor = TapeCream,
        title = { Text("Add Touch Control", style = MaterialTheme.typography.titleMedium) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                if (macros.isNotEmpty()) {
                    item {
                        Text(
                            text = "CUSTOM MACROS",
                            style = MaterialTheme.typography.titleSmall,
                            color = BeltGold
                        )
                    }
                    items(macros, key = { it.id }) { macro ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RingSurfaceElevated,
                            border = BorderStroke(1.dp, GloveCrimson.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAddMacro(macro) }
                                .testTag("add_macro_control_${macro.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = BeltGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(macro.name, color = TapeCream, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "${macro.steps.size} step(s)",
                                        color = MutedStone,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "XBOX 360 CONTROLS",
                        style = MaterialTheme.typography.titleSmall,
                        color = BeltGold
                    )
                }

                items(standardTypes, key = { it.name }) { type ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RingSurfaceElevated,
                        border = BorderStroke(1.dp, RingBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onAddStandard(type) }
                            .testTag("add_standard_control_${type.name}")
                    ) {
                        Text(
                            text = type.defaultLabel,
                            color = TapeCream,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MutedStone)
            }
        }
    )
}

@Composable
fun MacrosManagerDialog(
    macros: List<TouchMacro>,
    editingMacro: TouchMacro?,
    onStartEdit: (TouchMacro?) -> Unit,
    onCancelEdit: () -> Unit,
    onSaveMacro: (TouchMacro, Boolean) -> Unit,
    onDeleteMacro: (String) -> Unit,
    onPlaceMacroOnCanvas: (TouchMacro) -> Unit,
    onDismiss: () -> Unit
) {
    if (editingMacro != null) {
        MacroBuilderDialog(
            initial = editingMacro,
            onSave = onSaveMacro,
            onCancel = onCancelEdit
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RingSurface,
        titleContentColor = TapeCream,
        title = { Text("Custom Macros", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GloveCrimson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onStartEdit(null) }
                        .testTag("macro_create_new_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = TapeCream)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create New Macro", color = TapeCream, style = MaterialTheme.typography.labelLarge)
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    if (macros.isEmpty()) {
                        item {
                            Text(
                                text = "No custom macros yet. Create one to bind multi-button combos.",
                                color = MutedStone,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        items(macros, key = { it.id }) { macro ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RingSurfaceElevated,
                                border = BorderStroke(1.dp, RingBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(macro.name, color = BeltGold, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            macro.steps.joinToString(" -> ") {
                                                "${it.inputs.joinToString("+")} (${it.holdMs}ms)"
                                            },
                                            color = MutedStone,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    TextButton(
                                        onClick = { onPlaceMacroOnCanvas(macro) },
                                        modifier = Modifier.testTag("macro_add_to_layout_${macro.id}")
                                    ) {
                                        Text("Place", color = BeltGold)
                                    }
                                    IconButton(
                                        onClick = { onStartEdit(macro) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit), tint = TapeCream)
                                    }
                                    IconButton(
                                        onClick = { onDeleteMacro(macro.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = GloveCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done), color = BeltGold)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MacroBuilderDialog(
    initial: TouchMacro,
    onSave: (TouchMacro, Boolean) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var repeatWhileHeld by remember(initial) { mutableStateOf(initial.repeatWhileHeld) }
    var steps by remember(initial) { mutableStateOf(initial.steps) }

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
        onDismissRequest = onCancel,
        containerColor = RingSurface,
        titleContentColor = TapeCream,
        title = {
            Text(
                text = if (initial.id.isEmpty()) "New Custom Macro" else "Edit Macro",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Macro Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("macro_name_input")
                    )
                }
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { repeatWhileHeld = !repeatWhileHeld }
                    ) {
                        Checkbox(
                            checked = repeatWhileHeld,
                            onCheckedChange = { repeatWhileHeld = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = BeltGold,
                                checkmarkColor = RingBackground
                            )
                        )
                        Text("Repeat combo while held", color = TapeCream, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                itemsIndexed(steps, key = { _, step -> step.id }) { index, step ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RingSurfaceElevated,
                        border = BorderStroke(1.dp, RingBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Step ${index + 1}",
                                    color = BeltGold,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                if (steps.size > 1) {
                                    IconButton(
                                        onClick = {
                                            steps = steps.filterIndexed { i, _ -> i != index }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = GloveCrimson)
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MacroInputs.ALL.forEach { inputName ->
                                    val selected = inputName in step.inputs
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            val updatedInputs = if (selected) {
                                                step.inputs - inputName
                                            } else {
                                                step.inputs + inputName
                                            }
                                            steps = steps.mapIndexed { i, s ->
                                                if (i == index) s.copy(inputs = updatedInputs) else s
                                            }
                                        },
                                        label = { Text(inputName, style = MaterialTheme.typography.bodySmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BeltGold,
                                            selectedLabelColor = RingBackground,
                                            containerColor = RingBackground,
                                            labelColor = TapeCream
                                        )
                                    )
                                }
                            }

                            Text(
                                text = "Hold: ${step.holdMs} ms",
                                color = MutedStone,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Slider(
                                value = step.holdMs.toFloat(),
                                onValueChange = { v ->
                                    steps = steps.mapIndexed { i, s ->
                                        if (i == index) s.copy(holdMs = v.roundToLong()) else s
                                    }
                                },
                                valueRange = 40f..1000f,
                                colors = SliderDefaults.colors(
                                    thumbColor = BeltGold,
                                    activeTrackColor = BeltGold
                                )
                            )

                            Text(
                                text = "Delay after: ${step.delayAfterMs} ms",
                                color = MutedStone,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Slider(
                                value = step.delayAfterMs.toFloat(),
                                onValueChange = { v ->
                                    steps = steps.mapIndexed { i, s ->
                                        if (i == index) s.copy(delayAfterMs = v.roundToLong()) else s
                                    }
                                },
                                valueRange = 0f..1000f,
                                colors = SliderDefaults.colors(
                                    thumbColor = BeltGold,
                                    activeTrackColor = BeltGold
                                )
                            )
                        }
                    }
                }
                item {
                    TextButton(
                        onClick = {
                            steps = steps + MacroStep(
                                id = UUID.randomUUID().toString(),
                                inputs = listOf("A"),
                                holdMs = 120L,
                                delayAfterMs = 60L
                            )
                        },
                        modifier = Modifier.testTag("macro_add_step_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = BeltGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Step", color = BeltGold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = steps.any { it.inputs.isNotEmpty() },
                onClick = {
                    onSave(
                        initial.copy(
                            name = name,
                            repeatWhileHeld = repeatWhileHeld,
                            steps = steps
                        ),
                        true
                    )
                },
                modifier = Modifier.testTag("macro_save_button")
            ) {
                Text("Save & Place", color = BeltGold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.action_cancel), color = MutedStone)
            }
        }
    )
}
