package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class EscPosPrinter(private val context: Context) {

    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private fun getBluetoothAdapter(): BluetoothAdapter? {
        val manager = context.getSystemService(BluetoothManager::class.java)
        return manager?.adapter
    }

    fun hasConnectPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun getBluetoothStatus(): BluetoothStatus {
        val adapter = getBluetoothAdapter() ?: return BluetoothStatus.Unavailable
        if (!hasConnectPermission()) return BluetoothStatus.NoPermission
        return try {
            if (adapter.isEnabled) BluetoothStatus.Ready else BluetoothStatus.Disabled
        } catch (_: SecurityException) {
            BluetoothStatus.NoPermission
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedPrinters(): Result<List<PairedPrinter>> {
        val adapter = getBluetoothAdapter()
            ?: return Result.failure(IllegalStateException("Bluetooth unavailable"))
        if (!hasConnectPermission()) {
            return Result.failure(SecurityException("Permission missing"))
        }
        return try {
            val bonded = adapter.bondedDevices.orEmpty()
                .map { device ->
                    PairedPrinter(
                        name = device.name?.takeIf { it.isNotBlank() } ?: device.address,
                        address = device.address
                    )
                }
                .sortedBy { it.name.lowercase(Locale.ROOT) }
            Result.success(bonded)
        } catch (e: SecurityException) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        printerAddress: String,
        shopTitle: String,
        tokenNumber: Int,
        customerName: String,
        customerPhone: String,
        formattedDate: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val adapter = getBluetoothAdapter()
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth unavailable"))
        if (!hasConnectPermission()) {
            return@withContext Result.failure(SecurityException("Bluetooth permission denied"))
        }
        try {
            val device = adapter.getRemoteDevice(printerAddress)
            val payload = buildReceiptBytes(
                title = shopTitle,
                token = tokenNumber,
                customerName = customerName,
                customerPhone = customerPhone,
                formattedDate = formattedDate
            )
            device.createRfcommSocketToServiceRecord(sppUuid).use { socket ->
                socket.connect()
                val out = socket.outputStream
                out.write(payload)
                out.flush()
                delay(1500)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun buildReceiptBytes(
        title: String,
        token: Int,
        customerName: String,
        customerPhone: String,
        formattedDate: String
    ): ByteArray {
        val out = ByteArrayOutputStream()
        // ESC @ (Initialize), ESC a 1 (Center align)
        out.write(byteArrayOf(0x1B, 0x40, 0x1B, 0x61, 1))
        if (title.isNotBlank()) {
            writeLine(out, 0x01, title)
        }
        writeLine(out, 0x00, DIVIDER)
        writeLine(out, 0x00, "TOKEN NO")
        writeLine(out, 0x33, token.toString())
        writeLine(out, 0x00, DIVIDER)
        writeLine(out, 0x01, customerName)
        writeLine(out, 0x00, customerPhone)
        writeLine(out, 0x00, formattedDate)
        // ESC d 4 (Feed 4 lines), GS V 66 0 (Partial cut)
        out.write(byteArrayOf(0x1B, 0x64, 4, 0x1D, 0x56, 0x42, 0))
        return out.toByteArray()
    }

    private fun writeLine(out: ByteArrayOutputStream, sizeCommand: Int, text: String) {
        out.write(byteArrayOf(0x1D, 0x21, sizeCommand.toByte()))
        out.write("$text\n".toByteArray(StandardCharsets.US_ASCII))
    }

    companion object {
        private const val DIVIDER = "--------------------------------"

        fun formatTimestamp(timeMs: Long = System.currentTimeMillis()): String {
            return SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.US).format(Date(timeMs))
        }
    }
}
