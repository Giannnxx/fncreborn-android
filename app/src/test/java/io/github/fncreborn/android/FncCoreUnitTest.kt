package io.github.fncreborn.android

import io.github.fncreborn.android.data.IsoInstaller
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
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
}
