package ru.alexeystarchikov.moneywallet.helpers

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent

class JVMScanQrCodeLauncher : ScanQrCodeLauncher {
    override fun startScanQrCode() {
        GlobalBus.post(ShowSnackbarMessageEvent("QR scan is not available yet on desktop"))
    }
}