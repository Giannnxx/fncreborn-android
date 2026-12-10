package io.github.fncreborn.android.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class EnvVarEntry(
    val id: String = UUID.randomUUID().toString(),
    val key: String,
    val value: String,
    val enabled: Boolean = true
)

data class EnvVarPreset(
    val key: String,
    val value: String,
    val description: String
)

object EnvVarRepository {
    private const val FILE_NAME = "custom_env_vars.json"
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    val PRESETS = listOf(
        EnvVarPreset("TU_DEBUG", "noconform", "Mesa Turnip debug flags (comma-separated)"),
        EnvVarPreset("MESA_VK_WSI_PRESENT_MODE", "immediate", "Disable Vulkan WSI vsync wait"),
        EnvVarPreset("SDL_LOG_PRIORITY", "verbose", "Enable verbose SDL3 diagnostic logging"),
        EnvVarPreset("REX_LOG_LEVEL", "debug", "Increase ReXGlue runtime log verbosity"),
        EnvVarPreset("VK_LOADER_DEBUG", "error", "Log Vulkan loader warnings and errors")
    )

    fun load(context: Context): List<EnvVarEntry> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.isFile) return emptyList()
        return try {
            json.decodeFromString<List<EnvVarEntry>>(file.readText())
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, entries: List<EnvVarEntry>) {
        val file = File(context.filesDir, FILE_NAME)
        file.writeText(json.encodeToString(entries))
    }
}
