package com.strukku.app.print

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

data class PrinterDevice(
    val name: String,
    val address: String
)

/** Kirim data struk ke printer thermal lewat Bluetooth. */
class PrinterManager(private val context: Context) {

    private val adapter: BluetoothAdapter?
        get() = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<PrinterDevice> = try {
        adapter?.bondedDevices
            ?.map { PrinterDevice(it.name ?: "Tanpa nama", it.address) }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    } catch (e: SecurityException) {
        emptyList()
    }

    @SuppressLint("MissingPermission")
    suspend fun print(address: String, data: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        val device = try {
            adapter?.bondedDevices?.firstOrNull { it.address == address }
        } catch (e: SecurityException) {
            return@withContext Result.failure(SecurityException(MSG_PERMISSION))
        } ?: return@withContext Result.failure(
            IllegalStateException("Printer tidak ditemukan. Pasangkan dulu di setelan Bluetooth.")
        )

        if (data.isEmpty()) return@withContext Result.success(Unit)

        var lastError: Throwable? = null
        for (attempt in 1..MAX_ATTEMPTS) {
            val result = printOnce(device, data)
            if (result.isSuccess) return@withContext result
            lastError = result.exceptionOrNull()
            if (lastError is SecurityException) break
            if (attempt < MAX_ATTEMPTS) delay(RETRY_DELAY_MS)
        }
        Result.failure(lastError ?: IllegalStateException("Gagal mencetak. Periksa printer."))
    }

    private suspend fun printOnce(device: BluetoothDevice, data: ByteArray): Result<Unit> {
        var socket: BluetoothSocket? = null
        try {
            try {
                adapter?.cancelDiscovery()
            } catch (e: SecurityException) {
                // Tidak bisa membatalkan pencarian. Lanjutkan cetak.
            }
            val s = connect(device)
            socket = s
            val output = s.outputStream
            // Tulis per blok kecil. Jangan baca dari socket setelah menulis:
            // printer tidak mengirim balasan, dan read bisa gagal ("read failed").
            ChunkedWriter.write(output, data)
            output.flush()
            // Beri waktu printer menghabiskan buffer sebelum socket ditutup.
            delay(DRAIN_DELAY_MS)
            return Result.success(Unit)
        } catch (e: SecurityException) {
            return Result.failure(SecurityException(MSG_PERMISSION))
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            try {
                socket?.close()
            } catch (e: Exception) {
                // abaikan
            }
        }
    }

    private fun connect(device: BluetoothDevice): BluetoothSocket {
        val uuid = UUID.fromString(SPP_UUID)
        var s = device.createRfcommSocketToServiceRecord(uuid)
        try {
            s.connect()
            return s
        } catch (e: SecurityException) {
            closeQuietly(s)
            throw e
        } catch (first: Exception) {
            closeQuietly(s)
            // Sebagian printer murah memakai kanal 1.
            val fallback = device.javaClass
                .getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                .invoke(device, 1) as BluetoothSocket
            try {
                fallback.connect()
                return fallback
            } catch (e: Exception) {
                closeQuietly(fallback)
                throw e
            }
        }
    }

    private fun closeQuietly(socket: BluetoothSocket) {
        try {
            socket.close()
        } catch (e: Exception) {
            // abaikan
        }
    }

    private companion object {
        const val SPP_UUID = "00001101-0000-1000-8000-00805F9B34FB"
        const val MAX_ATTEMPTS = 2
        const val RETRY_DELAY_MS = 400L
        const val DRAIN_DELAY_MS = 300L
        const val MSG_PERMISSION =
            "Izin Bluetooth ditolak. Buka Setelan > Aplikasi > Struk Toko > Izin, lalu izinkan Bluetooth."
    }
}
