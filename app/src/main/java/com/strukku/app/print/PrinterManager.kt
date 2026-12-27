package com.strukku.app.print

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.Dispatchers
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
        var socket: BluetoothSocket? = null
        try {
            val device = adapter?.bondedDevices?.firstOrNull { it.address == address }
                ?: return@withContext Result.failure(
                    IllegalStateException("Printer tidak ditemukan. Pasangkan dulu di setelan Bluetooth.")
                )
            try {
                adapter?.cancelDiscovery()
            } catch (e: SecurityException) {
                // Tidak bisa membatalkan pencarian. Lanjutkan cetak.
            }
            val uuid = UUID.fromString(SPP_UUID)
            var s = device.createRfcommSocketToServiceRecord(uuid)
            try {
                s.connect()
            } catch (e: SecurityException) {
                throw e
            } catch (first: Exception) {
                s.close()
                // Sebagian printer murah memakai kanal 1.
                s = device.javaClass
                    .getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    .invoke(device, 1) as BluetoothSocket
                s.connect()
            }
            socket = s
            val output = s.outputStream
            output.write(data)
            output.flush()
            Result.success(Unit)
        } catch (e: SecurityException) {
            Result.failure(
                SecurityException(
                    "Izin Bluetooth ditolak. Buka Setelan > Aplikasi > Struk Toko > Izin, lalu izinkan Bluetooth."
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                socket?.close()
            } catch (e: Exception) {
                // abaikan
            }
        }
    }

    private companion object {
        const val SPP_UUID = "00001101-0000-1000-8000-00805F9B34FB"
    }
}
