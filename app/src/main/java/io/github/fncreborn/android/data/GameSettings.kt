package io.github.fncreborn.android.data

import android.content.Context
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * Reads and changes single values in FNCReborn.toml, the file the game itself
 * reads its settings from. Everything else in the file, including comments and
 * settings changed by hand, is left as it is.
 */
object GameSettings {
    const val FRAME_RATE = "fnc_frame_rate"
    const val RESOLUTION_SCALE = "resolution_scale"
    const val FRAMES_IN_FLIGHT = "vulkan_frames_in_flight"
    const val BUTTON_MAP = "pad_button_map"
    const val PRESENT_EFFECT = "present_effect"
    const val READBACK = "readback_resolve"
    const val READBACK_SKIP = "readback_resolve_smart_skip_steady"
    const val PROFILE = "fnc_profile"
    const val AUDIO_DUMP_SECONDS = "audio_dump_seconds"
    const val AUDIO_BUFFER = "audio_device_sample_frames"
    const val AUDIO_QUEUE = "audio_maxqframes"
    const val GPU_TIMING = "vulkan_gpu_timing"

    fun file(context: Context): File = File(Storage.home(context), "FNCReborn.toml")

    private fun intPattern(key: String): Pattern =
        Pattern.compile("(?m)^(" + Pattern.quote(key) + "\\s*=\\s*)(-?\\d+)")

    private fun textPattern(key: String): Pattern =
        Pattern.compile("(?m)^(" + Pattern.quote(key) + "\\s*=\\s*)\"([^\"\n]*)\"")

    private fun flagPattern(key: String): Pattern =
        Pattern.compile("(?m)^(" + Pattern.quote(key) + "\\s*=\\s*)(true|false)")

    /** The whole-number value of key, or fallback when the file or the key is missing. */
    fun get(context: Context, key: String, fallback: Int): Int {
        return try {
            val text = String(Files.readAllBytes(file(context).toPath()), StandardCharsets.UTF_8)
            val matcher = intPattern(key).matcher(text)
            if (matcher.find()) matcher.group(2)!!.toInt() else fallback
        } catch (_: IOException) {
            fallback
        } catch (_: NumberFormatException) {
            fallback
        }
    }

    /** The text value of key, or an empty string when the file or the key is missing. */
    fun getText(context: Context, key: String): String {
        return try {
            val text = String(Files.readAllBytes(file(context).toPath()), StandardCharsets.UTF_8)
            val matcher = textPattern(key).matcher(text)
            if (matcher.find()) matcher.group(2).orEmpty() else ""
        } catch (_: IOException) {
            ""
        }
    }

    /** Sets key to a text value (which must not contain quotes or line breaks). */
    @Throws(IOException::class)
    fun setText(context: Context, key: String, value: String) {
        Storage.prepare(context)
        val configFile = file(context)
        var text = String(Files.readAllBytes(configFile.toPath()), StandardCharsets.UTF_8)
        val matcher = textPattern(key).matcher(text)
        text = if (matcher.find()) {
            matcher.replaceFirst(Matcher.quoteReplacement(matcher.group(1).orEmpty() + "\"" + value + "\""))
        } else {
            text + (if (text.endsWith("\n")) "" else "\n") + key + " = \"" + value + "\"\n"
        }
        Files.write(configFile.toPath(), text.toByteArray(StandardCharsets.UTF_8))
    }

    /** Sets key to value, creating the settings file from the template first if needed. */
    @Throws(IOException::class)
    fun set(context: Context, key: String, value: Int) {
        Storage.prepare(context)
        val configFile = file(context)
        var text = String(Files.readAllBytes(configFile.toPath()), StandardCharsets.UTF_8)
        val matcher = intPattern(key).matcher(text)
        text = if (matcher.find()) {
            matcher.replaceFirst(Matcher.quoteReplacement(matcher.group(1).orEmpty() + value))
        } else {
            text + (if (text.endsWith("\n")) "" else "\n") + key + " = " + value + "\n"
        }
        Files.write(configFile.toPath(), text.toByteArray(StandardCharsets.UTF_8))
    }

    /** The true/false value of key, or fallback when the file or the key is missing. */
    fun getFlag(context: Context, key: String, fallback: Boolean): Boolean {
        return try {
            val text = String(Files.readAllBytes(file(context).toPath()), StandardCharsets.UTF_8)
            val matcher = flagPattern(key).matcher(text)
            if (matcher.find()) matcher.group(2) == "true" else fallback
        } catch (_: IOException) {
            fallback
        }
    }

    /** Sets key to true or false. */
    @Throws(IOException::class)
    fun setFlag(context: Context, key: String, value: Boolean) {
        Storage.prepare(context)
        val configFile = file(context)
        var text = String(Files.readAllBytes(configFile.toPath()), StandardCharsets.UTF_8)
        val matcher = flagPattern(key).matcher(text)
        text = if (matcher.find()) {
            matcher.replaceFirst(Matcher.quoteReplacement(matcher.group(1).orEmpty() + value))
        } else {
            text + (if (text.endsWith("\n")) "" else "\n") + key + " = " + value + "\n"
        }
        Files.write(configFile.toPath(), text.toByteArray(StandardCharsets.UTF_8))
    }
}
