package io.github.fncreborn.android

import android.os.Bundle
import android.system.ErrnoException
import android.system.Os
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fncreborn.android.data.EnvVarEntry
import io.github.fncreborn.android.data.EnvVarRepository
import io.github.fncreborn.android.data.GameSettings
import io.github.fncreborn.android.data.GpuDriver
import io.github.fncreborn.android.data.LauncherPreferences
import io.github.fncreborn.android.data.Storage
import io.github.fncreborn.android.data.TouchControlsConfig
import io.github.fncreborn.android.data.TouchControlsRepository
import io.github.fncreborn.android.ui.components.FncActionButton
import io.github.fncreborn.android.ui.components.FncHeroHeader
import io.github.fncreborn.android.ui.theme.BeltGold
import io.github.fncreborn.android.ui.theme.FncRebornTheme
import io.github.fncreborn.android.ui.theme.MutedStone
import io.github.fncreborn.android.ui.theme.RingBackground
import io.github.fncreborn.android.ui.theme.RingBorder
import io.github.fncreborn.android.ui.theme.RingSurface
import io.github.fncreborn.android.ui.theme.TapeCream
import io.github.fncreborn.android.ui.touch.TouchOverlayCanvas
import java.io.File

/**
 * Configures the native ReXGlue runtime environment variables (FNC_HOME, FNC_GAME,
 * Vulkan driver hooks, SDL audio driver, TU_DEBUG, and user-defined custom variables)
 * and hosts the game launch with customizable touch controls & macro overlay.
 *
 * TODO: When building with prebuilt ReXGlue C++ libraries (librexruntime.so, libmain.so)
 * and SDL3 Android Java sources via scripts/build-android.sh, extend SDLActivity and
 * invoke nativeSwapCount() for the live frame rate overlay.
 */
class GameActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val homePath = Storage.home(this).absolutePath
        val gamePath = Storage.gameFolder(this).absolutePath
        val customDriver = GpuDriver.library(this)
        val audioDriver = LauncherPreferences.audioDriver(this)
        val turnipMode = GpuDriver.turnipMode(this)
        val showFps = LauncherPreferences.showFps(this)
        val customEnvVars = EnvVarRepository.load(this).filter { it.enabled && it.key.isNotBlank() }
        val touchOverlayEnabled = LauncherPreferences.isTouchOverlayEnabled(this)
        val touchConfig = TouchControlsRepository.load(this)

        try {
            Os.setenv("FNC_HOME", homePath, true)
            Os.setenv("FNC_GAME", gamePath, true)
            if (customDriver != null) {
                Os.setenv("REX_VULKAN_DRIVER_DIR", "${customDriver.parent}/", true)
                Os.setenv("REX_VULKAN_DRIVER_NAME", customDriver.name, true)
                Os.setenv("REX_VULKAN_DRIVER_HOOK_DIR", "${applicationInfo.nativeLibraryDir}/", true)
                Os.setenv("REX_VULKAN_DRIVER_TMP_DIR", "${codeCacheDir.absolutePath}/", true)
            }
            if (audioDriver.isEmpty()) {
                Os.unsetenv("SDL_AUDIO_DRIVER")
            } else {
                Os.setenv("SDL_AUDIO_DRIVER", audioDriver, true)
            }
            if (turnipMode.isNotEmpty()) {
                Os.setenv("TU_DEBUG", turnipMode, true)
            }
            customEnvVars.forEach { entry ->
                Os.setenv(entry.key, entry.value, true)
            }
        } catch (e: ErrnoException) {
            Log.e("FNCReborn", "Could not pass settings to the game", e)
        }

        val nativeDir = applicationInfo.nativeLibraryDir
        val hasNativeRuntime = File(nativeDir, "librexruntime.so").isFile &&
            File(nativeDir, "libmain.so").isFile

        val fpsCap = GameSettings.get(this, GameSettings.FRAME_RATE, 30)
        val resScale = GameSettings.get(this, GameSettings.RESOLUTION_SCALE, 1)
        val upscaler = GameSettings.getText(this, GameSettings.PRESENT_EFFECT).ifEmpty { "bilinear" }
        val driverName = GpuDriver.displayName(this) ?: getString(R.string.gpu_system_driver)

        setContent {
            FncRebornTheme {
                GameHostScreen(
                    showFps = showFps,
                    hasNativeRuntime = hasNativeRuntime,
                    homePath = homePath,
                    gamePath = gamePath,
                    fpsCap = fpsCap,
                    resolution = "${1280 * resScale} x ${720 * resScale}",
                    upscaler = upscaler.uppercase(),
                    audioDriver = if (audioDriver.isEmpty()) "AAudio" else "OpenSL ES",
                    driverName = driverName,
                    customEnvVars = customEnvVars,
                    touchOverlayEnabled = touchOverlayEnabled,
                    touchConfig = touchConfig,
                    onReturn = { finish() }
                )
            }
        }
    }
}

@Composable
private fun GameHostScreen(
    showFps: Boolean,
    hasNativeRuntime: Boolean,
    homePath: String,
    gamePath: String,
    fpsCap: Int,
    resolution: String,
    upscaler: String,
    audioDriver: String,
    driverName: String,
    customEnvVars: List<EnvVarEntry>,
    touchOverlayEnabled: Boolean,
    touchConfig: TouchControlsConfig,
    onReturn: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RingBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (showFps) {
            Text(
                text = "$fpsCap FPS",
                style = MaterialTheme.typography.labelMedium,
                color = TapeCream,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .testTag("game_fps_overlay")
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            FncHeroHeader(
                title = stringResource(R.string.app_name),
                subtitle = stringResource(R.string.app_subtitle)
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RingSurface,
                border = BorderStroke(1.dp, RingBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Text(
                        text = if (hasNativeRuntime) {
                            stringResource(R.string.game_runtime_ready_title)
                        } else {
                            stringResource(R.string.game_runtime_missing_title)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = BeltGold
                    )
                    Text(
                        text = if (hasNativeRuntime) {
                            stringResource(R.string.game_runtime_ready_body)
                        } else {
                            stringResource(R.string.game_runtime_missing_body)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TapeCream
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LaunchEnvRow("FNC_HOME", homePath)
                    LaunchEnvRow("FNC_GAME", gamePath)
                    LaunchEnvRow("Graphics", "$resolution @ $fpsCap fps ($upscaler)")
                    LaunchEnvRow("Audio", audioDriver)
                    LaunchEnvRow("GPU Driver", driverName)
                    customEnvVars.forEach { entry ->
                        LaunchEnvRow(entry.key, entry.value.ifEmpty { "(empty)" })
                    }
                }
            }

            FncActionButton(
                label = stringResource(R.string.action_return_launcher),
                onClick = onReturn,
                primary = true,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                testTag = "game_return_button"
            )
        }

        if (touchOverlayEnabled) {
            TouchOverlayCanvas(
                controls = touchConfig.controls,
                macros = touchConfig.macros,
                isEditMode = false,
                showLiveInputHud = true,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("game_touch_overlay")
            )
        }
    }
}

@Composable
private fun LaunchEnvRow(key: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.bodySmall,
            color = MutedStone
        )
        Spacer(modifier = Modifier.widthIn(min = 12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = TapeCream
        )
    }
}
