package io.github.fncreborn.android.data

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.charset.StandardCharsets
import java.util.ArrayDeque
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Copies the game's files out of the user's own Xbox 360 disc image (XDVDFS).
 * Refuses images whose default.xex is not the one this port was built from,
 * and writes default.xex last so an interrupted install is not mistaken for a
 * finished one.
 */
class IsoInstaller {
    companion object {
        private const val SECTOR = 2048
        private val MAGIC = "MICROSOFT*XBOX*MEDIA".toByteArray(StandardCharsets.US_ASCII)

        // Where the game partition starts in the disc image layouts in circulation
        // (bare partition, XGD1, XGD2, XGD3).
        private val PARTITION_OFFSETS = longArrayOf(0x0L, 0xFD90000L, 0x2080000L, 0x18300000L)
        private const val ATTRIBUTE_DIRECTORY = 0x10
        private const val MAX_DEPTH = 32

        // The executable this port is recompiled from: Fight Night Champion
        // (USA, Europe), title 45410915.
        private const val EXPECTED_XEX_SIZE = 16887808L
        private const val EXPECTED_XEX_FNV1A = 0x62671F5229F6E1B5L
    }

    val bytesDone = AtomicLong()
    val bytesTotal = AtomicLong()
    val cancel = AtomicBoolean()

    private class Entry(
        val path: String,
        val offset: Long,
        val size: Long
    )

    /** Installs into gameFolder. Throws IOException with a message meant for the user. */
    @Throws(IOException::class)
    fun install(iso: FileChannel, gameFolder: File) {
        val partition = findPartition(iso)
        val root = read(iso, partition + 32L * SECTOR + MAGIC.size, 8)
        val files = ArrayList<Entry>()
        listDirectory(
            iso = iso,
            partition = partition,
            sector = root.getInt(0).toLong() and 0xFFFFFFFFL,
            size = root.getInt(4).toLong() and 0xFFFFFFFFL,
            prefix = "",
            depth = 0,
            files = files
        )

        var xex: Entry? = null
        var total = 0L
        val others = ArrayList<Entry>()
        for (file in files) {
            // Console system update data: not part of the game.
            if (file.path.lowercase().startsWith("\$systemupdate/")) {
                continue
            }
            if (file.path.equals("default.xex", ignoreCase = true)) {
                xex = file
            } else {
                others.add(file)
            }
            total += file.size
        }
        if (xex == null) {
            throw IOException("The disc image has no default.xex, so it is not a game disc.")
        }
        if (xex.size != EXPECTED_XEX_SIZE) {
            throw IOException(
                "This disc image is a different game or a different release. " +
                    "This port needs Fight Night Champion (USA, Europe) for Xbox 360."
            )
        }
        bytesTotal.set(total)
        bytesDone.set(0)

        if (!gameFolder.isDirectory && !gameFolder.mkdirs()) {
            throw IOException("Could not create $gameFolder.")
        }
        if (gameFolder.usableSpace < total) {
            throw IOException(
                "Not enough free space: the game needs ${total shr 20} MB in $gameFolder."
            )
        }
        for (file in others) {
            copyOut(iso, file, File(gameFolder, file.path), hashIt = false)
        }
        // Checked while being copied under a temporary name, so a wrong
        // executable is never left behind as default.xex.
        val partial = File(gameFolder, "default.xex.partial")
        val hash = copyOut(iso, xex, partial, hashIt = true)
        if (hash != EXPECTED_XEX_FNV1A) {
            partial.delete()
            throw IOException(
                "This disc image is a different release of the game. " +
                    "This port needs Fight Night Champion (USA, Europe) for Xbox 360."
            )
        }
        val target = File(gameFolder, "default.xex")
        if (!partial.renameTo(target)) {
            throw IOException("Could not finish the installation in $gameFolder.")
        }
    }

    @Throws(IOException::class)
    private fun read(iso: FileChannel, offset: Long, size: Int): ByteBuffer {
        val buffer = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
        while (buffer.hasRemaining()) {
            val count = iso.read(buffer, offset + buffer.position())
            if (count < 0) {
                throw IOException("The disc image ends unexpectedly (it may be incomplete).")
            }
        }
        buffer.flip()
        return buffer
    }

    @Throws(IOException::class)
    private fun findPartition(iso: FileChannel): Long {
        val isoSize = iso.size()
        for (offset in PARTITION_OFFSETS) {
            if (offset + 32L * SECTOR + MAGIC.size > isoSize) {
                continue
            }
            val magic = read(iso, offset + 32L * SECTOR, MAGIC.size)
            if (magic == ByteBuffer.wrap(MAGIC)) {
                return offset
            }
        }
        throw IOException("This file is not an Xbox 360 disc image (no game partition found).")
    }

    // A directory is a binary tree of entries inside one table. Every table
    // offset is visited once, so a damaged image cannot cause an endless loop.
    @Throws(IOException::class)
    private fun listDirectory(
        iso: FileChannel,
        partition: Long,
        sector: Long,
        size: Long,
        prefix: String,
        depth: Int,
        files: MutableList<Entry>
    ) {
        if (size == 0L) return
        if (depth > MAX_DEPTH || size > (64L shl 20)) {
            throw IOException("The disc image has a damaged directory structure.")
        }
        val table = read(iso, partition + sector * SECTOR, size.toInt())
        val visited = BooleanArray((size / 4).toInt() + 1)
        val pending = ArrayDeque<Int>()
        pending.push(0)
        while (pending.isNotEmpty()) {
            val position = pending.pop()
            if (position + 14 > size || visited[position / 4]) {
                continue
            }
            visited[position / 4] = true
            val left = table.getShort(position).toInt() and 0xFFFF
            val right = table.getShort(position + 2).toInt() and 0xFFFF
            if (left == 0xFFFF) {
                continue
            }
            val startSector = table.getInt(position + 4).toLong() and 0xFFFFFFFFL
            val length = table.getInt(position + 8).toLong() and 0xFFFFFFFFL
            val attributes = table.get(position + 12).toInt() and 0xFF
            val nameLength = table.get(position + 13).toInt() and 0xFF
            if (position + 14 + nameLength > size) {
                continue
            }
            val nameBytes = ByteArray(nameLength)
            for (i in 0 until nameLength) {
                nameBytes[i] = table.get(position + 14 + i)
            }
            val name = String(nameBytes, StandardCharsets.ISO_8859_1)
            if (left != 0) pending.push(left * 4)
            if (right != 0) pending.push(right * 4)

            // Names come from the image, so nothing in them may leave the
            // install folder.
            if (name.isEmpty() || name == "." || name == ".." ||
                name.indexOf('/') >= 0 || name.indexOf('\\') >= 0 || name.indexOf('\u0000') >= 0
            ) {
                throw IOException("The disc image contains an unsafe file name.")
            }
            val path = prefix + name
            if ((attributes and ATTRIBUTE_DIRECTORY) != 0) {
                listDirectory(iso, partition, startSector, length, "$path/", depth + 1, files)
            } else {
                files.add(Entry(path, partition + startSector * SECTOR, length))
            }
        }
    }

    /** Copies one file out of the image; returns its FNV-1a hash when asked to compute it. */
    @Throws(IOException::class)
    private fun copyOut(
        iso: FileChannel,
        file: Entry,
        destination: File,
        hashIt: Boolean
    ): Long {
        val parent = destination.parentFile
        if (parent != null && !parent.isDirectory && !parent.mkdirs()) {
            throw IOException("Could not create $parent.")
        }
        var hash = -0x340d631b7bdddcdbL // 0xCBF29CE484222325UL as signed Long
        val buffer = ByteBuffer.allocate(4 shl 20)
        FileOutputStream(destination).use { out ->
            val target = out.channel
            var remaining = file.size
            var position = file.offset
            while (remaining > 0) {
                if (cancel.get()) {
                    throw IOException("Installation cancelled.")
                }
                buffer.clear()
                buffer.limit(minOf(remaining, buffer.capacity().toLong()).toInt())
                val count = iso.read(buffer, position)
                if (count <= 0) {
                    throw IOException("The disc image ends unexpectedly (it may be incomplete).")
                }
                buffer.flip()
                if (hashIt) {
                    val bytes = buffer.array()
                    for (i in 0 until count) {
                        hash = (hash xor (bytes[i].toLong() and 0xFFL)) * 0x100000001B3L
                    }
                }
                while (buffer.hasRemaining()) {
                    target.write(buffer)
                }
                position += count
                remaining -= count
                bytesDone.addAndGet(count.toLong())
            }
        }
        return hash
    }
}
