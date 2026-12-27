package com.strukku.app.print

import kotlinx.coroutines.delay
import java.io.OutputStream

/** Tulis data ke stream printer per blok kecil, dengan flush dan jeda. */
object ChunkedWriter {

    const val CHUNK_SIZE = 64
    const val CHUNK_DELAY_MS = 20L

    suspend fun write(
        output: OutputStream,
        data: ByteArray,
        chunkSize: Int = CHUNK_SIZE,
        delayMs: Long = CHUNK_DELAY_MS,
        sleep: suspend (Long) -> Unit = { delay(it) }
    ) {
        val size = chunkSize.coerceAtLeast(1)
        var offset = 0
        while (offset < data.size) {
            val count = minOf(size, data.size - offset)
            output.write(data, offset, count)
            output.flush()
            offset += count
            if (offset < data.size) sleep(delayMs)
        }
        output.flush()
    }
}
