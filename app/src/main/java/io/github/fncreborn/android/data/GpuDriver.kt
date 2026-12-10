package io.github.fncreborn.android.data

import android.content.Context
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.zip.ZipInputStream

/**
 * A user-supplied Vulkan driver (usually Mesa Turnip for Adreno GPUs), in the
 * package format other Android emulators use: a zip with a meta.json naming
 * the driver library, and the library itself. It is kept in the app's private
 * storage, the only place Android lets an app load code from.
 */
object GpuDriver {
    private const val MAX_PACKAGE_BYTES = 512L shl 20
    private const val MAX_FILES = 64

    fun folder(context: Context): File = File(context.filesDir, "gpu_driver")

    /** The installed driver's library, or null when the system driver is in use. */
    fun library(context: Context): File? {
        val meta = readMeta(folder(context)) ?: return null
        val libName = meta.optString("libraryName")
        if (libName.isEmpty()) return null
        val lib = File(folder(context), libName)
        return if (lib.isFile) lib else null
    }

    /** A name to show for the installed driver, or null when there is none. */
    fun displayName(context: Context): String? {
        if (library(context) == null) return null
        val meta = readMeta(folder(context)) ?: return null
        var name = meta.optString("name")
        val version = meta.optString("driverVersion")
        if (name.isEmpty()) {
            name = meta.optString("libraryName")
        }
        return if (version.isEmpty()) name else "$name ($version)"
    }

    /** Replaces the installed driver with the package read from zip. */
    @Throws(IOException::class)
    fun install(context: Context, zip: InputStream) {
        val staging = File(context.filesDir, "gpu_driver.new")
        deleteRecursively(staging)
        if (!staging.mkdirs()) {
            throw IOException("Could not create $staging.")
        }
        try {
            var total = 0L
            var files = 0
            val buffer = ByteArray(1 shl 16)
            ZipInputStream(zip).use { input ->
                while (true) {
                    val entry = input.nextEntry ?: break
                    if (entry.isDirectory) continue
                    // Names come from the package: keep only the file name, so
                    // nothing can be written outside the driver folder.
                    val name = File(entry.name).name
                    if (name.isEmpty() || name == "." || name == "..") continue
                    if (++files > MAX_FILES) {
                        throw IOException("This is not a GPU driver package (too many files).")
                    }
                    FileOutputStream(File(staging, name)).use { out ->
                        while (true) {
                            val count = input.read(buffer)
                            if (count <= 0) break
                            total += count
                            if (total > MAX_PACKAGE_BYTES) {
                                throw IOException("This is not a GPU driver package (too large).")
                            }
                            out.write(buffer, 0, count)
                        }
                    }
                }
            }
            val meta = readMeta(staging)
            val libraryName = meta?.optString("libraryName").orEmpty()
            if (meta == null || libraryName.isEmpty()) {
                throw IOException(
                    "This is not a GPU driver package: it has no meta.json naming a driver library."
                )
            }
            if (!File(staging, libraryName).isFile) {
                throw IOException("The driver package does not contain $libraryName.")
            }
            deleteRecursively(folder(context))
            if (!staging.renameTo(folder(context))) {
                throw IOException("Could not install the driver.")
            }
        } finally {
            deleteRecursively(staging)
        }
    }

    /**
     * The TU_DEBUG value to start the game with ("" for none). It only means
     * something to Mesa Turnip drivers; others ignore it.
     */
    fun turnipMode(context: Context): String =
        context.getSharedPreferences("gpu", Context.MODE_PRIVATE)
            .getString("turnip_debug", "") ?: ""

    fun setTurnipMode(context: Context, mode: String) {
        context.getSharedPreferences("gpu", Context.MODE_PRIVATE)
            .edit()
            .putString("turnip_debug", mode)
            .apply()
    }

    /** Goes back to the system driver. */
    fun remove(context: Context) {
        deleteRecursively(folder(context))
    }

    private fun readMeta(folder: File): JSONObject? {
        val meta = File(folder, "meta.json")
        if (!meta.isFile) return null
        return try {
            JSONObject(String(Files.readAllBytes(meta.toPath()), StandardCharsets.UTF_8))
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            null
        }
    }

    private fun deleteRecursively(file: File) {
        file.listFiles()?.forEach { child -> deleteRecursively(child) }
        file.delete()
    }
}
