package io.github.fncreborn.android

import io.github.fncreborn.android.data.EnvVarEntry
import io.github.fncreborn.android.data.IsoInstaller
import io.github.fncreborn.android.data.MacroStep
import io.github.fncreborn.android.data.TouchControlItem
import io.github.fncreborn.android.data.TouchControlType
import io.github.fncreborn.android.data.TouchControlsConfig
import io.github.fncreborn.android.data.TouchMacro
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.StandardOpenOption

class FncCoreUnitTest {
    @Test
    fun isoInstallerRejectsNonXboxImage() {
        val tempDir = Files.createTempDirectory("fnc-test").toFile()
        val fakeIso = File(tempDir, "fake.iso")
        val gameDir = File(tempDir, "game")
        try {
            fakeIso.writeBytes(ByteArray(4096) { 0 })
            val installer = IsoInstaller()
            var thrown: IOException? = null
            FileChannel.open(fakeIso.toPath(), StandardOpenOption.READ).use { channel ->
                try {
                    installer.install(channel, gameDir)
                } catch (e: IOException) {
                    thrown = e
                }
            }
            assertTrue(thrown?.message?.contains("not an Xbox 360 disc image") == true)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun isoInstallerRejectsImageMissingDefaultXex() {
        val tempDir = Files.createTempDirectory("fnc-test-xdvdfs").toFile()
        val isoFile = File(tempDir, "empty-xdvdfs.iso")
        val gameDir = File(tempDir, "game")
        try {
            val sector = 2048
            val data = ByteArray(34 * sector)
            val magic = "MICROSOFT*XBOX*MEDIA".toByteArray(Charsets.US_ASCII)
            System.arraycopy(magic, 0, data, 32 * sector, magic.size)
            // Root directory sector = 33, size = 0
            val buf = ByteBuffer.wrap(data).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            buf.putInt(32 * sector + magic.size, 33)
            buf.putInt(32 * sector + magic.size + 4, 0)
            isoFile.writeBytes(data)

            val installer = IsoInstaller()
            var thrown: IOException? = null
            FileChannel.open(isoFile.toPath(), StandardOpenOption.READ).use { channel ->
                try {
                    installer.install(channel, gameDir)
                } catch (e: IOException) {
                    thrown = e
                }
            }
            assertTrue(thrown?.message?.contains("no default.xex") == true)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun touchControlClampsScaleUpTo1000Percent() {
        val maxScale = TouchControlItem(
            id = "btn_a",
            label = "A",
            type = TouchControlType.BUTTON_A,
            xFraction = 0.5f,
            yFraction = 0.5f,
            scalePercent = 1000
        ).clamped()
        assertEquals(1000, maxScale.scalePercent)

        val overMax = maxScale.copy(scalePercent = 1500, xFraction = 2f, yFraction = -1f).clamped()
        assertEquals(1000, overMax.scalePercent)
        assertEquals(0.97f, overMax.xFraction, 0.0001f)
        assertEquals(0.04f, overMax.yFraction, 0.0001f)

        val underMin = maxScale.copy(scalePercent = 10, opacityPercent = 5).clamped()
        assertEquals(50, underMin.scalePercent)
        assertEquals(20, underMin.opacityPercent)
    }

    @Test
    fun touchControlsAndEnvVarsRoundTripSerialization() {
        val json = Json { ignoreUnknownKeys = true }
        val macro = TouchMacro(
            id = "m1",
            name = "1-2 Jab Hook",
            repeatWhileHeld = true,
            steps = listOf(
                MacroStep(id = "s1", inputs = listOf("X"), holdMs = 100L, delayAfterMs = 50L),
                MacroStep(id = "s2", inputs = listOf("Y", "RB"), holdMs = 180L, delayAfterMs = 40L)
            )
        )
        val config = TouchControlsConfig(
            controls = listOf(
                TouchControlItem(
                    id = "c1",
                    label = "1-2 Jab Hook",
                    type = TouchControlType.MACRO,
                    xFraction = 0.72f,
                    yFraction = 0.44f,
                    scalePercent = 850,
                    opacityPercent = 90,
                    macroId = "m1"
                )
            ),
            macros = listOf(macro)
        )
        val encodedConfig = json.encodeToString(config)
        val decodedConfig = json.decodeFromString<TouchControlsConfig>(encodedConfig)
        assertEquals(config, decodedConfig)

        val envVars = listOf(
            EnvVarEntry(id = "e1", key = "TU_DEBUG", value = "noconform", enabled = true),
            EnvVarEntry(id = "e2", key = "REX_LOG_LEVEL", value = "debug", enabled = false)
        )
        val encodedEnv = json.encodeToString(envVars)
        val decodedEnv = json.decodeFromString<List<EnvVarEntry>>(encodedEnv)
        assertEquals(envVars, decodedEnv)
    }
}
