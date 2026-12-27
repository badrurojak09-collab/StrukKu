package com.strukku.app.print

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.OutputStream

class EscPosTest {

    @Test
    fun startsWithInitAndEndsWithFeedAndCut() {
        val data = EscPos.bytes(listOf("TOKO SAYA", "Total: Rp 10.000"))
        assertEquals(0x1B, data[0].toInt() and 0xFF)
        assertEquals(0x40, data[1].toInt() and 0xFF)

        val cut = byteArrayOf(0x1D, 0x56, 0x42, 0x00)
        assertArrayEquals(cut, data.copyOfRange(data.size - cut.size, data.size))

        // 5 baris kosong (0x0A) sebelum potong.
        val feeds = data.copyOfRange(data.size - cut.size - 5, data.size - cut.size)
        assertArrayEquals(ByteArray(5) { 0x0A }, feeds)
    }

    @Test
    fun textContentIsNotChanged() {
        val lines = listOf("TOKO SAYA", "--------------------------------", "", "")
        val data = EscPos.bytes(lines)
        val text = String(data, Charsets.ISO_8859_1)
        lines.forEach { line ->
            assertTrue(text.contains(line + "\n"))
        }
    }

    private class RecordingStream : OutputStream() {
        val bytes = ByteArrayOutputStream()
        val chunkSizes = mutableListOf<Int>()
        var flushes = 0

        override fun write(b: Int) {
            bytes.write(b)
            chunkSizes += 1
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            bytes.write(b, off, len)
            chunkSizes += len
        }

        override fun flush() {
            flushes++
        }
    }

    @Test
    fun chunkedWriterSendsAllBytesInSmallChunksWithFlush() = runBlocking {
        val data = ByteArray(200) { (it % 256).toByte() }
        val stream = RecordingStream()
        val delays = mutableListOf<Long>()

        ChunkedWriter.write(stream, data, chunkSize = 64, delayMs = 20, sleep = { delays += it })

        assertArrayEquals(data, stream.bytes.toByteArray())
        assertTrue(stream.chunkSizes.all { it in 1..64 })
        assertEquals(4, stream.chunkSizes.size)
        assertEquals(3, delays.size)
        assertTrue(delays.all { it == 20L })
        assertTrue(stream.flushes >= stream.chunkSizes.size)
    }

    @Test
    fun chunkedWriterHandlesEmptyData() = runBlocking {
        val stream = RecordingStream()
        ChunkedWriter.write(stream, ByteArray(0), sleep = { })
        assertEquals(0, stream.bytes.size())
        assertEquals(0, stream.chunkSizes.size)
    }
}
