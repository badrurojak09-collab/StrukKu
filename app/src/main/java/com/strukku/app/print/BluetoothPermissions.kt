package com.strukku.app.print

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Izin Bluetooth untuk Android 12 ke atas. Android lama tidak perlu izin runtime. */
object BluetoothPermissions {

    private val RUNTIME = arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT
    )

    fun required(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) RUNTIME else emptyArray()

    fun isGranted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return RUNTIME.all {
            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        }
    }
}
