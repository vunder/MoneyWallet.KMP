package ru.alexeystarchikov.moneywallet.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.domain.DatabaseBackupNotifier
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent

// desktop has no system notifications here: progress as toasts, results as snackbars
class JVMDatabaseBackupNotifier(
    private val platform: Platform
) : DatabaseBackupNotifier {
    override suspend fun init() {}

    override suspend fun update(title: String, text: String, p: Any) = toast(text)

    override suspend fun progress(title: String, text: String, progress: Int, max: Int, p: Any) {
        val progressText = platform.formatNumber(
            (progress / max.toFloat() * 100.0).coerceAtMost(100.0),
            2
        ) + "%"
        toast("$text $progressText")
    }

    override fun genericError(title: String, text: String, subText: String) =
        snackbar(listOf(title, text, subText).filter { it.isNotBlank() }.joinToString("\n"))

    override suspend fun quotaError(title: String, text: String) = snackbar("$title\n$text")

    override suspend fun signinError(title: String, text: String) = snackbar("$title\n$text")

    override fun finish(title: String, text: String, subText: String) =
        snackbar(listOf(text, subText).filter { it.isNotBlank() }.joinToString("\n"))

    override fun cancel() {}

    private fun toast(text: String) {
        GlobalBus.post(ToastMessageEvent(text, ToastMessageEvent.ToastDurationType.SHORT))
    }

    private fun snackbar(text: String) {
        GlobalBus.post(ShowSnackbarMessageEvent(text, canDismiss = true))
    }
}
