package io.github.fncreborn.android.data

import android.content.Context
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets

/**
 * Where the game files, saves, settings and log live on the device. The game
 * files go to the app's private storage: shared storage is read through
 * Android's FUSE layer, which made streamed sound and cutscenes run dry. Saves,
 * settings and the log stay in the FNCReborn folder, where the user can reach
 * them.
 */
object Storage {
    /** True when the app may use a folder the user can reach with a file manager. */
    fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()

    /**
     * The FNCReborn folder: /sdcard/FNCReborn once "all files access" is
     * granted, otherwise the app's own external folder (reachable over USB).
     */
    fun home(context: Context): File {
        if (hasAllFilesAccess()) {
            return File(Environment.getExternalStorageDirectory(), "FNCReborn")
        }
        return context.getExternalFilesDir(null) ?: context.filesDir
    }

    fun gameFolder(context: Context): File = File(context.filesDir, "game")

    /** Where versions up to 0.1.1 installed the game files; null when there is no copy there. */
    fun oldGameFolder(context: Context): File? {
        val old = File(home(context), "game")
        return if (File(old, "default.xex").isFile) old else null
    }

    fun isGameInstalled(context: Context): Boolean =
        File(gameFolder(context), "default.xex").isFile

    /** Creates the folder and, on first use, the settings file from the bundled template. */
    @Throws(IOException::class)
    fun prepare(context: Context) {
        val homeDir = home(context)
        if (!homeDir.isDirectory && !homeDir.mkdirs()) {
            throw IOException("Could not create $homeDir")
        }
        val config = File(homeDir, "FNCReborn.toml")
        if (config.exists()) {
            return
        }
        context.assets.open("FNCReborn.toml").use { input ->
            FileOutputStream(config).use { out ->
                val text = String(input.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("@HOME@", homeDir.absolutePath)
                out.write(text.toByteArray(StandardCharsets.UTF_8))
            }
        }
    }
}
