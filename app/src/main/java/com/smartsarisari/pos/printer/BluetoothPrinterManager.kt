package com.smartsarisari.pos.printer

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import androidx.annotation.RequiresPermission
import java.util.UUID

data class PairedPrinter(
    val name: String,
    val address: String
)

class BluetoothPrinterManager {
    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun pairedPrinters(): List<PairedPrinter> {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return emptyList()
        return adapter.bondedDevices
            .map { device ->
                PairedPrinter(
                    name = device.name ?: "Unknown Printer",
                    address = device.address
                )
            }
            .sortedWith(compareBy(PairedPrinter::name, PairedPrinter::address))
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun printReceipt(printerAddress: String, payload: ByteArray): Result<Unit> = runCatching {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: throw IllegalStateException("Bluetooth is not available on this device.")
        val device = adapter.bondedDevices.firstOrNull { it.address == printerAddress }
            ?: throw IllegalStateException("Selected printer is no longer paired.")

        adapter.cancelDiscovery()

        var socket: BluetoothSocket? = null
        try {
            socket = connectSocket(device)
            socket.outputStream.use { stream ->
                stream.write(payload)
                stream.flush()
            }
        } finally {
            runCatching { socket?.close() }
        }
    }

    fun buildEscPosReceipt(text: String): ByteArray {
        val init = byteArrayOf(0x1B, 0x40)
        val cut = byteArrayOf(0x1D, 0x56, 0x41, 0x10)
        return init + text.toByteArray() + "\n\n".toByteArray() + cut
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private fun connectSocket(device: BluetoothDevice): BluetoothSocket {
        var secureFailure: Throwable? = null

        val secureSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
        try {
            secureSocket.connect()
            return secureSocket
        } catch (error: Throwable) {
            secureFailure = error
            runCatching { secureSocket.close() }
        }

        val insecureSocket = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
        try {
            insecureSocket.connect()
            return insecureSocket
        } catch (error: Throwable) {
            secureFailure?.let(error::addSuppressed)
            runCatching { insecureSocket.close() }
            throw IllegalStateException(
                "Unable to connect to printer ${device.name ?: device.address}.",
                error
            )
        }
    }
}
