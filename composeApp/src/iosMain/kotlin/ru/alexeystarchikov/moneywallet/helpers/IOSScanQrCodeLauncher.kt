package ru.alexeystarchikov.moneywallet.helpers

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.Log

class IOSScanQrCodeLauncher : ScanQrCodeLauncher {
    override fun startScanQrCode() {
        startScannerControllerFunction()
    }
}

lateinit var startScannerControllerFunction: () -> Unit

fun found(qrcode: String) {
    Log.d("", "Found qrcode: $qrcode")
    GlobalBus.post(qrcode.parseReceipt(), retain = true)
}