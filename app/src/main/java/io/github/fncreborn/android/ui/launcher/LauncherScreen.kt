package io.github.fncreborn.android.ui.launcher

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.fncreborn.android.R
import io.github.fncreborn.android.ui.components.FncActionButton
import io.github.fncreborn.android.ui.components.FncHeroHeader
import io.github.fncreborn.android.ui.components.FncSectionHeader
import io.github.fncreborn.android.ui.components.FncSettingRow
import io.github.fncreborn.android.ui.theme.BeltGold
import io.github.fncreborn.android.ui.theme.GloveCrimson
import io.github.fncreborn.android.ui.theme.MutedStone
import io.github.fncreborn.android.ui.theme.ReadyGreen
import io.github.fncreborn.android.ui.theme.RingBackground
import io.github.fncreborn.android.ui.theme.RingBorder
import io.github.fncreborn.android.ui.theme.RingSurface
import io.github.fncreborn.android.ui.theme.TapeCream
import io.github.fncreborn.android.ui.theme.WarningAmber

@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    onOpenControls: () -> Unit,
    onOpenTouchEditor: () -> Unit,
    onOpenEnvVars: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.installIso(uri)
        }
    }

    val driverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.installGpuDriver(uri)
        }
    }

    val onRequestFileAccess = {
        try {
            context.startActivity(viewModel.requestAllFilesAccessIntent())
        } catch (_: RuntimeException) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    val onStartGame = {
        viewModel.prepareAndLaunchGame { intent ->
            context.startActivity(intent)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RingBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWide = maxWidth >= 700.dp
            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp)
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.weight(0.46f)
                    ) {
                        item {
                            FncHeroHeader(
                                title = stringResource(R.string.app_name),
                                subtitle = stringResource(R.string.app_subtitle)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        item {
                            StatusCard(state = state)
                        }
                        item {
                            PrimaryActionsBlock(
                                state = state,
                                onStartGame = onStartGame,
                                onRequestFileAccess = onRequestFileAccess,
                                onSelectIso = { isoPicker.launch(arrayOf("*/*")) },
                                onCancelInstall = { viewModel.cancelInstall() }
                            )
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.weight(0.54f)
                    ) {
                        item {
                            SettingsSectionsBlock(
                                state = state,
                                viewModel = viewModel,
                                onOpenControls = onOpenControls,
                                onOpenTouchEditor = onOpenTouchEditor,
                                onOpenEnvVars = onOpenEnvVars,
                                onPickDriver = { driverPicker.launch(arrayOf("*/*")) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                ) {
                    item {
                        FncHeroHeader(
                            title = stringResource(R.string.app_name),
                            subtitle = stringResource(R.string.app_subtitle)
                        )
                    }
                    item {
                        StatusCard(state = state)
                    }
                    item {
                        PrimaryActionsBlock(
                            state = state,
                            onStartGame = onStartGame,
                            onRequestFileAccess = onRequestFileAccess,
                            onSelectIso = { isoPicker.launch(arrayOf("*/*")) },
                            onCancelInstall = { viewModel.cancelInstall() }
                        )
                    }
                    item {
                        SettingsSectionsBlock(
                            state = state,
                            viewModel = viewModel,
                            onOpenControls = onOpenControls,
                            onOpenTouchEditor = onOpenTouchEditor,
                            onOpenEnvVars = onOpenEnvVars,
                            onPickDriver = { driverPicker.launch(arrayOf("*/*")) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(state: LauncherUiState) {
    val driverLabel = state.gpuDriverName ?: stringResource(R.string.gpu_system_driver)
    val badgeColor = when {
        state.isInstalling -> BeltGold
        state.isGameInstalled -> ReadyGreen
        else -> WarningAmber
    }
    val headline = when {
        state.isInstalling && state.installTotalMb > 0L -> stringResource(
            R.string.status_installing_progress,
            state.installDoneMb,
            state.installTotalMb
        )
        state.isInstalling -> stringResource(R.string.status_installing)
        state.isGameInstalled -> stringResource(R.string.status_ready)
        else -> stringResource(R.string.status_not_installed)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = RingSurface,
        border = BorderStroke(
            1.dp,
            if (state.errorMessage.isNotEmpty()) GloveCrimson else RingBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("status_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(badgeColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (state.isInstalling) "INSTALLING" else if (state.isGameInstalled) "READY" else "DISC REQUIRED",
                    style = MaterialTheme.typography.labelMedium,
                    color = badgeColor
                )
            }

            Text(
                text = headline,
                style = MaterialTheme.typography.bodyLarge,
                color = TapeCream
            )

            AnimatedVisibility(visible = state.isInstalling) {
                LinearProgressIndicator(
                    progress = { state.installProgress },
                    color = BeltGold,
                    trackColor = RingBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .testTag("install_progress")
                )
            }

            if (state.oldGamePath != null && !state.isInstalling) {
                Text(
                    text = if (state.isGameInstalled) {
                        stringResource(R.string.status_old_copy_unused, state.oldGamePath)
                    } else {
                        stringResource(R.string.status_old_copy_reinstall, state.oldGamePath)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningAmber
                )
            }

            if (!state.hasAllFilesAccess && !state.isInstalling) {
                Text(
                    text = stringResource(R.string.status_no_file_access),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStone
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = MutedStone,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.status_gpu_driver, driverLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStone
                )
            }

            if (state.errorMessage.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GloveCrimson.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, GloveCrimson.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = TapeCream,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                            .testTag("status_error_message")
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryActionsBlock(
    state: LauncherUiState,
    onStartGame: () -> Unit,
    onRequestFileAccess: () -> Unit,
    onSelectIso: () -> Unit,
    onCancelInstall: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FncActionButton(
            label = stringResource(R.string.action_start_game),
            onClick = onStartGame,
            testTag = "start_game_button",
            primary = true,
            enabled = state.isGameInstalled && !state.isInstalling,
            icon = Icons.Rounded.PlayArrow
        )

        if (!state.hasAllFilesAccess && !state.isInstalling) {
            FncActionButton(
                label = stringResource(R.string.action_allow_file_access),
                onClick = onRequestFileAccess,
                testTag = "allow_file_access_button",
                icon = Icons.Rounded.FolderOpen
            )
        }

        if (!state.isGameInstalled && !state.isInstalling) {
            FncActionButton(
                label = stringResource(R.string.action_select_iso),
                onClick = onSelectIso,
                testTag = "select_iso_button",
                icon = Icons.Rounded.Album
            )
        }

        if (state.isInstalling) {
            FncActionButton(
                label = stringResource(R.string.action_cancel),
                onClick = onCancelInstall,
                testTag = "cancel_install_button",
                icon = Icons.Rounded.Close
            )
        }
    }
}

@Composable
private fun SettingsSectionsBlock(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    onOpenControls: () -> Unit,
    onOpenTouchEditor: () -> Unit,
    onOpenEnvVars: () -> Unit,
    onPickDriver: () -> Unit
) {
    val rowsEnabled = !state.isInstalling
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FncSectionHeader(
            title = stringResource(R.string.section_graphics),
            icon = Icons.Rounded.HighQuality
        )
        FncSettingRow(
            label = stringResource(R.string.setting_frame_rate),
            value = "${state.frameRate} fps",
            note = if (state.frameRate == 30) {
                "The original, recommended"
            } else {
                "Above 30 can be buggy, and knockouts happen more often"
            },
            enabled = rowsEnabled,
            onClick = { viewModel.cycleFrameRate() },
            testTag = "setting_frame_rate"
        )
        FncSettingRow(
            label = stringResource(R.string.setting_resolution),
            value = "${1280 * state.resolutionScale} x ${720 * state.resolutionScale}",
            note = if (state.resolutionScale == 1) "The original" else null,
            enabled = rowsEnabled,
            onClick = { viewModel.cycleResolutionScale() },
            testTag = "setting_resolution"
        )
        FncSettingRow(
            label = stringResource(R.string.setting_upscaling),
            value = state.upscalerLabel,
            enabled = rowsEnabled,
            onClick = { viewModel.cycleUpscaler() },
            testTag = "setting_upscaling"
        )
        FncSettingRow(
            label = stringResource(R.string.setting_queued_frames),
            value = state.queuedFrames.toString(),
            note = when {
                state.queuedFrames <= 1 -> "Least input lag"
                state.queuedFrames == 2 -> "Default"
                else -> "Smoothest, most input lag"
            },
            enabled = rowsEnabled,
            onClick = { viewModel.cycleQueuedFrames() },
            testTag = "setting_queued_frames"
        )
        FncSettingRow(
            label = stringResource(R.string.setting_readback),
            value = state.readbackLabel,
            note = state.readbackNote,
            enabled = rowsEnabled,
            onClick = { viewModel.cycleReadback() },
            testTag = "setting_readback"
        )
        FncSettingRow(
            label = stringResource(R.string.setting_fps_counter),
            value = if (state.showFps) "On" else "Off",
            enabled = rowsEnabled,
            icon = Icons.Rounded.Speed,
            onClick = { viewModel.toggleFpsCounter() },
            testTag = "setting_fps_counter"
        )

        FncSectionHeader(
            title = stringResource(R.string.section_audio),
            icon = Icons.Rounded.GraphicEq
        )
        FncSettingRow(
            label = stringResource(R.string.setting_audio_output),
            value = if (state.audioDriver.isEmpty()) "AAudio" else "OpenSL ES",
            note = if (state.audioDriver.isEmpty()) "Default" else null,
            enabled = rowsEnabled,
            onClick = { viewModel.toggleAudioDriver() },
            testTag = "setting_audio_output"
        )
        FncSettingRow(
            label = stringResource(R.string.setting_audio_buffer),
            value = "${viewModel.audioBufferMillis(state.audioBufferFrames)} ms",
            note = when {
                state.audioBufferFrames == 2048 -> "Default"
                state.audioBufferFrames > 2048 -> "More delay"
                else -> "Least delay"
            },
            enabled = rowsEnabled,
            onClick = { viewModel.cycleAudioBuffer() },
            testTag = "setting_audio_buffer"
        )

        FncSectionHeader(
            title = stringResource(R.string.section_controls),
            icon = Icons.Rounded.SportsEsports
        )
        FncSettingRow(
            label = stringResource(R.string.setting_touch_overlay),
            value = if (state.touchOverlayEnabled) "On" else "Off",
            note = "Resizable up to 1000%, movable & custom macros",
            enabled = rowsEnabled,
            onClick = { viewModel.toggleTouchOverlay() },
            testTag = "setting_touch_overlay"
        )
        FncActionButton(
            label = stringResource(R.string.action_customize_touch),
            onClick = onOpenTouchEditor,
            enabled = rowsEnabled,
            icon = Icons.Rounded.TouchApp,
            testTag = "customize_touch_button"
        )
        FncActionButton(
            label = stringResource(R.string.action_remap_buttons),
            onClick = onOpenControls,
            enabled = rowsEnabled,
            icon = Icons.Rounded.Tune,
            testTag = "remap_buttons_button"
        )

        FncSectionHeader(
            title = stringResource(R.string.section_gpu_driver),
            icon = Icons.Rounded.Memory
        )
        if (!state.isInstalling) {
            FncActionButton(
                label = stringResource(R.string.action_install_driver),
                onClick = onPickDriver,
                testTag = "install_driver_button"
            )
            if (state.gpuDriverName != null) {
                FncActionButton(
                    label = stringResource(R.string.action_use_system_driver),
                    onClick = { viewModel.useSystemGpuDriver() },
                    testTag = "use_system_driver_button"
                )
            }
        }
        FncSettingRow(
            label = stringResource(R.string.setting_turnip_mode),
            value = state.turnipModeLabel,
            note = "Only for a Mesa Turnip driver",
            enabled = rowsEnabled,
            onClick = { viewModel.cycleTurnipMode() },
            testTag = "setting_turnip_mode"
        )

        FncSectionHeader(
            title = stringResource(R.string.section_diagnostics),
            icon = Icons.Rounded.BugReport
        )
        FncSettingRow(
            label = stringResource(R.string.setting_record_audio),
            value = if (state.audioDumpSeconds > 0) "First ${state.audioDumpSeconds} s" else "Off",
            note = if (state.audioDumpSeconds > 0) {
                "Saved as audio_dump.wav in the FNCReborn folder"
            } else {
                null
            },
            enabled = rowsEnabled,
            onClick = { viewModel.cycleAudioDump() },
            testTag = "setting_record_audio"
        )
        FncSettingRow(
            label = stringResource(R.string.setting_profiler),
            value = if (state.profilerEnabled) "On" else "Off",
            note = "Writes timings to FNCReborn.log",
            enabled = rowsEnabled,
            onClick = { viewModel.toggleProfiler() },
            testTag = "setting_profiler"
        )
        FncSettingRow(
            label = stringResource(R.string.action_env_vars),
            value = if (state.enabledEnvVarCount > 0) "${state.enabledEnvVarCount} active" else "None",
            note = "Inject custom environment variables at game launch",
            enabled = rowsEnabled,
            icon = Icons.Rounded.Terminal,
            onClick = onOpenEnvVars,
            testTag = "env_vars_button"
        )
    }
}
