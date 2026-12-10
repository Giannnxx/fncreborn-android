package io.github.fncreborn.android.ui.touch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.fncreborn.android.R
import io.github.fncreborn.android.data.TouchControlItem
import io.github.fncreborn.android.data.TouchControlType
import io.github.fncreborn.android.ui.theme.BeltGold
import io.github.fncreborn.android.ui.theme.GloveCrimson
import io.github.fncreborn.android.ui.theme.MutedStone
import io.github.fncreborn.android.ui.theme.ReadyGreen
import io.github.fncreborn.android.ui.theme.RingBackground
import io.github.fncreborn.android.ui.theme.RingBorder
import io.github.fncreborn.android.ui.theme.RingSurface
import io.github.fncreborn.android.ui.theme.RingSurfaceElevated
import io.github.fncreborn.android.ui.theme.TapeCream
import kotlin.math.roundToInt

@Composable
fun TouchEditorScreen(
    viewModel: TouchEditorViewModel,
    onDone: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.load()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RingBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Full-screen interactive canvas
        TouchOverlayCanvas(
            controls = state.controls,
            macros = state.macros,
            isEditMode = !state.isTestMode,
            selectedControlId = state.selectedControlId,
            showLiveInputHud = state.isTestMode,
            onSelectControl = { viewModel.selectControl(it) },
            onMoveControl = { id, dx, dy -> viewModel.moveControlBy(id, dx, dy) },
            modifier = Modifier.fillMaxSize()
        )

        // Top compact toolbar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RingSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, RingBorder),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = onDone,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("touch_editor_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TapeCream
                    )
                }

                Text(
                    text = stringResource(R.string.touch_editor_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TapeCream
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (state.hasUnsavedChanges) BeltGold.copy(alpha = 0.2f) else ReadyGreen.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, if (state.hasUnsavedChanges) BeltGold else ReadyGreen)
                ) {
                    Text(
                        text = if (state.hasUnsavedChanges) {
                            stringResource(R.string.touch_unsaved_badge)
                        } else {
                            stringResource(R.string.touch_saved_badge)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.hasUnsavedChanges) BeltGold else ReadyGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                ToolbarPillButton(
                    label = stringResource(R.string.touch_add_control),
                    icon = Icons.Rounded.Add,
                    onClick = { viewModel.openAddControlDialog() },
                    testTag = "touch_add_button"
                )
                ToolbarPillButton(
                    label = stringResource(R.string.touch_macros),
                    icon = Icons.Rounded.Bolt,
                    onClick = { viewModel.openMacrosDialog() },
                    testTag = "touch_macros_button"
                )
                ToolbarPillButton(
                    label = if (state.isTestMode) stringResource(R.string.touch_edit_mode) else stringResource(R.string.touch_test_mode),
                    icon = if (state.isTestMode) Icons.Rounded.Tune else Icons.Rounded.PlayArrow,
                    highlighted = state.isTestMode,
                    onClick = { viewModel.toggleTestMode() },
                    testTag = "touch_test_mode_button"
                )
                ToolbarPillButton(
                    label = stringResource(R.string.action_reset),
                    icon = Icons.Rounded.Refresh,
                    onClick = { viewModel.resetToDefault() },
                    testTag = "touch_reset_button"
                )
                ToolbarPillButton(
                    label = stringResource(R.string.action_save),
                    icon = Icons.Rounded.Save,
                    primary = true,
                    onClick = { viewModel.saveLayout() },
                    testTag = "touch_save_button"
                )
            }
        }

        // Bottom inspector bar when a control is selected in Edit Mode
        val selected = state.selectedControl
        if (!state.isTestMode && selected != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = RingSurface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, BeltGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("touch_inspector_bar")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${selected.label}  •  Size ${selected.scalePercent}%  •  Opacity ${selected.opacityPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = BeltGold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.removeSelectedControl() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("touch_remove_selected_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = GloveCrimson
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Size", color = MutedStone, style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = selected.scalePercent.toFloat(),
                            onValueChange = { viewModel.setSelectedScalePercent(it.roundToInt()) },
                            valueRange = TouchControlItem.MIN_SCALE_PERCENT.toFloat()..TouchControlItem.MAX_SCALE_PERCENT.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = BeltGold,
                                activeTrackColor = BeltGold,
                                inactiveTrackColor = RingSurfaceElevated
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("touch_scale_slider")
                        )
                        Text("Opacity", color = MutedStone, style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = selected.opacityPercent.toFloat(),
                            onValueChange = { viewModel.setSelectedOpacityPercent(it.roundToInt()) },
                            valueRange = 20f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = TapeCream,
                                activeTrackColor = TapeCream,
                                inactiveTrackColor = RingSurfaceElevated
                            ),
                            modifier = Modifier
                                .weight(0.65f)
                                .testTag("touch_opacity_slider")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(50, 100, 200, 400, 700, 1000).forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected.scalePercent == preset) BeltGold else RingSurfaceElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.setSelectedScalePercent(preset) }
                                    .testTag("touch_scale_preset_$preset")
                            ) {
                                Text(
                                    text = "$preset%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected.scalePercent == preset) RingBackground else TapeCream,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = { viewModel.setSelectedScalePercent(selected.scalePercent - 25) },
                            modifier = Modifier.testTag("touch_scale_minus")
                        ) {
                            Text("-25%", color = TapeCream)
                        }
                        TextButton(
                            onClick = { viewModel.setSelectedScalePercent(selected.scalePercent + 25) },
                            modifier = Modifier.testTag("touch_scale_plus")
                        ) {
                            Text("+25%", color = BeltGold)
                        }
                    }
                }
            }
        }
    }

    if (state.showAddControlDialog) {
        AddControlDialog(
            macros = state.macros,
            onAddStandard = { type -> viewModel.addControl(type) },
            onAddMacro = { macro -> viewModel.addControl(TouchControlType.MACRO, macro) },
            onDismiss = { viewModel.dismissAddControlDialog() }
        )
    }

    if (state.showMacrosDialog) {
        MacrosManagerDialog(
            macros = state.macros,
            editingMacro = state.editingMacro,
            onStartEdit = { viewModel.startEditingMacro(it) },
            onCancelEdit = { viewModel.cancelEditingMacro() },
            onSaveMacro = { macro, placeOnCanvas -> viewModel.saveMacro(macro, placeOnCanvas) },
            onDeleteMacro = { viewModel.deleteMacro(it) },
            onPlaceMacroOnCanvas = { macro ->
                viewModel.addControl(TouchControlType.MACRO, macro)
                viewModel.dismissMacrosDialog()
            },
            onDismiss = { viewModel.dismissMacrosDialog() }
        )
    }
}

@Composable
private fun ToolbarPillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    primary: Boolean = false,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            primary -> GloveCrimson
            highlighted -> BeltGold
            else -> RingSurfaceElevated
        },
        border = BorderStroke(1.dp, if (highlighted || primary) BeltGold else RingBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) RingBackground else TapeCream,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (highlighted) RingBackground else TapeCream
            )
        }
    }
}
