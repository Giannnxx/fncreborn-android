package io.github.fncreborn.android.ui.launcher

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.fncreborn.android.GameActivity
import io.github.fncreborn.android.data.EnvVarRepository
import io.github.fncreborn.android.data.GameSettings
import io.github.fncreborn.android.data.GpuDriver
import io.github.fncreborn.android.data.IsoInstaller
import io.github.fncreborn.android.data.LauncherPreferences
import io.github.fncreborn.android.data.Storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import kotlin.math.roundToInt

data class LauncherUiState(
    val isInstalling: Boolean = false,
    val installDoneMb: Long = 0L,
    val installTotalMb: Long = 0L,
    val installProgress: Float = 0f,
    val hasAllFilesAccess: Boolean = false,
    val isGameInstalled: Boolean = false,
    val oldGamePath: String? = null,
    val gpuDriverName: String? = null,
    val errorMessage: String = "",
    val frameRate: Int = 30,
    val resolutionScale: Int = 1,
    val upscalerLabel: String = "FSR 1 (sharp)",
    val queuedFrames: Int = 2,
    val readbackLabel: String = "careful",
    val readbackNote: String = "Default",
    val showFps: Boolean = false,
    val audioDriver: String = "",
    val audioBufferFrames: Int = 2048,
    val turnipModeLabel: String = "automatic",
    val audioDumpSeconds: Int = 0,
    val profilerEnabled: Boolean = false,
    val touchOverlayEnabled: Boolean = true,
    val enabledEnvVarCount: Int = 0
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        private val FRAME_RATES = intArrayOf(30, 40, 50, 60, 120)
        private val SCALES = intArrayOf(1, 2)
        private val QUEUED_FRAMES = intArrayOf(2, 1, 3)
        private val AUDIO_DUMP_SECONDS = intArrayOf(0, 30)
        private val AUDIO_BUFFERS = intArrayOf(2048, 4096, 1024)
        private val UPSCALERS = arrayOf(
            "fsr" to "FSR 1 (sharp)",
            "cas" to "CAS (sharpening)",
            "bilinear" to "bilinear (soft)"
        )
        private val READBACK_LABELS = arrayOf("fast", "careful", "full", "off")
        private val READBACK_NOTES = arrayOf(
            "Fighters and ring ropes can disappear for a moment",
            "Default",
            "Slowest",
            "Test only: clothing and skin may break"
        )
        private val TURNIP_MODES = arrayOf(
            "" to "automatic",
            "sysmem" to "direct (sysmem)",
            "gmem" to "tiled (gmem)"
        )
    }

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var activeInstaller: IsoInstaller? = null
    private var progressJob: Job? = null

    init {
        useCarefulReadbackOnce()
        refresh()
    }

    fun refresh(clearMessage: Boolean = false) {
        val context = getApplication<Application>()
        val upscalerIdx = currentUpscalerIndex()
        val readbackIdx = currentReadbackIndex()
        val turnipIdx = currentTurnipIndex()

        _uiState.update { current ->
            current.copy(
                isInstalling = activeInstaller != null,
                hasAllFilesAccess = Storage.hasAllFilesAccess(),
                isGameInstalled = Storage.isGameInstalled(context),
                oldGamePath = Storage.oldGameFolder(context)?.absolutePath,
                gpuDriverName = GpuDriver.displayName(context),
                errorMessage = if (clearMessage) "" else current.errorMessage,
                frameRate = GameSettings.get(context, GameSettings.FRAME_RATE, 30),
                resolutionScale = GameSettings.get(context, GameSettings.RESOLUTION_SCALE, 1),
                upscalerLabel = UPSCALERS[upscalerIdx].second,
                queuedFrames = GameSettings.get(context, GameSettings.FRAMES_IN_FLIGHT, QUEUED_FRAMES[0]),
                readbackLabel = READBACK_LABELS[readbackIdx],
                readbackNote = READBACK_NOTES[readbackIdx],
                showFps = LauncherPreferences.showFps(context),
                audioDriver = LauncherPreferences.audioDriver(context),
                audioBufferFrames = GameSettings.get(context, GameSettings.AUDIO_BUFFER, AUDIO_BUFFERS[0]),
                turnipModeLabel = TURNIP_MODES[turnipIdx].second,
                audioDumpSeconds = GameSettings.get(context, GameSettings.AUDIO_DUMP_SECONDS, 0),
                profilerEnabled = GameSettings.getFlag(context, GameSettings.PROFILE, false),
                touchOverlayEnabled = LauncherPreferences.isTouchOverlayEnabled(context),
                enabledEnvVarCount = EnvVarRepository.load(context).count { it.enabled }
            )
        }
    }

    fun requestAllFilesAccessIntent(): Intent {
        val context = getApplication<Application>()
        return Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun installIso(uri: Uri) {
        if (activeInstaller != null) return
        val context = getApplication<Application>()
        val gameDir = Storage.gameFolder(context)
        val running = IsoInstaller()
        activeInstaller = running

        _uiState.update {
            it.copy(
                isInstalling = true,
                installDoneMb = 0L,
                installTotalMb = 0L,
                installProgress = 0f,
                errorMessage = ""
            )
        }

        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (activeInstaller === running) {
                val total = running.bytesTotal.get()
                val done = running.bytesDone.get()
                val progress = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                _uiState.update {
                    it.copy(
                        installDoneMb = done shr 20,
                        installTotalMb = total shr 20,
                        installProgress = progress
                    )
                }
                delay(250)
            }
        }

        viewModelScope.launch {
            val error = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                        Storage.prepare(context)
                        FileInputStream(descriptor.fileDescriptor).use { stream ->
                            stream.channel.use { channel ->
                                running.install(channel, gameDir)
                            }
                        }
                    } ?: throw IOException("Could not open the selected file.")
                    ""
                } catch (e: IOException) {
                    e.message ?: e.toString()
                } catch (e: RuntimeException) {
                    e.message ?: e.toString()
                }
            }
            activeInstaller = null
            progressJob?.cancel()
            _uiState.update {
                it.copy(
                    isInstalling = false,
                    errorMessage = error
                )
            }
            refresh()
        }
    }

    fun cancelInstall() {
        activeInstaller?.cancel?.set(true)
    }

    fun installGpuDriver(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val error = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        GpuDriver.install(context, input)
                    } ?: throw IOException("Could not open the selected file.")
                    ""
                } catch (e: IOException) {
                    e.message ?: e.toString()
                } catch (e: RuntimeException) {
                    e.message ?: e.toString()
                }
            }
            _uiState.update { it.copy(errorMessage = error) }
            refresh()
        }
    }

    fun useSystemGpuDriver() {
        val context = getApplication<Application>()
        GpuDriver.remove(context)
        refresh(clearMessage = true)
    }

    fun cycleFrameRate() = cycleInt(GameSettings.FRAME_RATE, FRAME_RATES)

    fun cycleResolutionScale() = cycleInt(GameSettings.RESOLUTION_SCALE, SCALES)

    fun cycleQueuedFrames() = cycleInt(GameSettings.FRAMES_IN_FLIGHT, QUEUED_FRAMES)

    fun cycleAudioDump() = cycleInt(GameSettings.AUDIO_DUMP_SECONDS, AUDIO_DUMP_SECONDS)

    fun cycleUpscaler() {
        val context = getApplication<Application>()
        val next = UPSCALERS[(currentUpscalerIndex() + 1) % UPSCALERS.size].first
        updateSetting { GameSettings.setText(context, GameSettings.PRESENT_EFFECT, next) }
    }

    fun toggleFpsCounter() {
        val context = getApplication<Application>()
        LauncherPreferences.setShowFps(context, !LauncherPreferences.showFps(context))
        refresh()
    }

    fun toggleAudioDriver() {
        val context = getApplication<Application>()
        val next = if (LauncherPreferences.audioDriver(context).isEmpty()) "openslES" else ""
        LauncherPreferences.setAudioDriver(context, next)
        refresh()
    }

    fun cycleAudioBuffer() {
        val context = getApplication<Application>()
        cycleInt(GameSettings.AUDIO_BUFFER, AUDIO_BUFFERS)
        val buffer = GameSettings.get(context, GameSettings.AUDIO_BUFFER, AUDIO_BUFFERS[0])
        updateSetting {
            GameSettings.set(context, GameSettings.AUDIO_QUEUE, (buffer / 128).coerceIn(8, 64))
        }
    }

    fun cycleTurnipMode() {
        val context = getApplication<Application>()
        val next = TURNIP_MODES[(currentTurnipIndex() + 1) % TURNIP_MODES.size].first
        GpuDriver.setTurnipMode(context, next)
        refresh()
    }

    fun cycleReadback() {
        val context = getApplication<Application>()
        val next = (currentReadbackIndex() + 1) % READBACK_LABELS.size
        updateSetting {
            GameSettings.setText(
                context,
                GameSettings.READBACK,
                when (next) {
                    3 -> "none"
                    2 -> "full"
                    else -> "smart"
                }
            )
            GameSettings.setFlag(context, GameSettings.READBACK_SKIP, next == 0)
        }
    }

    fun toggleProfiler() {
        val context = getApplication<Application>()
        updateSetting {
            val on = !GameSettings.getFlag(context, GameSettings.PROFILE, false)
            GameSettings.setFlag(context, GameSettings.PROFILE, on)
            GameSettings.setFlag(context, GameSettings.GPU_TIMING, on)
        }
    }

    fun toggleTouchOverlay() {
        val context = getApplication<Application>()
        LauncherPreferences.setTouchOverlayEnabled(
            context,
            !LauncherPreferences.isTouchOverlayEnabled(context)
        )
        refresh()
    }

    fun prepareAndLaunchGame(onReadyToLaunch: (Intent) -> Unit) {
        val context = getApplication<Application>()
        try {
            Storage.prepare(context)
            val profile = GameSettings.getFlag(context, GameSettings.PROFILE, false)
            if (profile != GameSettings.getFlag(context, GameSettings.GPU_TIMING, false)) {
                GameSettings.setFlag(context, GameSettings.GPU_TIMING, profile)
            }
            _uiState.update { it.copy(errorMessage = "") }
            onReadyToLaunch(Intent(context, GameActivity::class.java))
        } catch (e: IOException) {
            _uiState.update { it.copy(errorMessage = e.message ?: e.toString()) }
        }
    }

    private fun cycleInt(key: String, values: IntArray) {
        val context = getApplication<Application>()
        val current = GameSettings.get(context, key, values[0])
        val idx = values.indexOf(current)
        val next = values[(if (idx >= 0) idx + 1 else 0) % values.size]
        updateSetting { GameSettings.set(context, key, next) }
    }

    private inline fun updateSetting(block: () -> Unit) {
        try {
            block()
            _uiState.update { it.copy(errorMessage = "") }
        } catch (e: IOException) {
            _uiState.update { it.copy(errorMessage = e.message ?: e.toString()) }
        }
        refresh()
    }

    private fun currentUpscalerIndex(): Int {
        val effect = GameSettings.getText(getApplication(), GameSettings.PRESENT_EFFECT)
        val idx = UPSCALERS.indexOfFirst { it.first == effect }
        return if (idx >= 0) idx else UPSCALERS.lastIndex
    }

    private fun currentReadbackIndex(): Int {
        val context = getApplication<Application>()
        val mode = GameSettings.getText(context, GameSettings.READBACK)
        if (mode == "none") return 3
        if (mode != "smart") return 2
        return if (GameSettings.getFlag(context, GameSettings.READBACK_SKIP, false)) 0 else 1
    }

    private fun currentTurnipIndex(): Int {
        val mode = GpuDriver.turnipMode(getApplication())
        val idx = TURNIP_MODES.indexOfFirst { it.first == mode }
        return if (idx >= 0) idx else 0
    }

    private fun useCarefulReadbackOnce() {
        val context = getApplication<Application>()
        if (LauncherPreferences.isReadbackCarefulDefaultApplied(context)) return
        try {
            if (Storage.isGameInstalled(context) ||
                File(Storage.home(context), "FNCReborn.toml").isFile
            ) {
                if (currentReadbackIndex() == 0) {
                    GameSettings.setFlag(context, GameSettings.READBACK_SKIP, false)
                }
            }
            LauncherPreferences.markReadbackCarefulDefaultApplied(context)
        } catch (_: IOException) {
            // Tried again on the next start.
        }
    }

    fun audioBufferMillis(frames: Int): Int = (frames / 48.0).roundToInt()
}
