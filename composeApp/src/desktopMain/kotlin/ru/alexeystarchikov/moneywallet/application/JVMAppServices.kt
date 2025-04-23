package ru.alexeystarchikov.moneywallet.application

import androidx.compose.runtime.Composable
import kotlinx.io.RawSource
import ru.alexeystarchikov.moneywallet.domain.AppServices
import java.awt.Desktop
import java.io.File
import java.lang.management.ManagementFactory
import java.net.URI
import kotlin.system.exitProcess

class JVMAppServices : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        val emailUrl = "mailto:$receiver?subject=$subject&body=$body"
        val url = URI(emailUrl)
        Desktop.getDesktop().browse(url)
    }

    override fun openUrl(url: String) {
        Desktop.getDesktop().browse(URI(url))
    }

    override fun openImage(path: String) {
        Desktop.getDesktop().open(File(path))
    }

    override fun getApplicationLogs(): String {
        return "sorry, not available yet :("
    }

    override val hasDynamicColors: Boolean = false

    override fun restartApp() {
        val cmd = buildList<String> {
            add(System.getProperty("java.home") + File.separator + "bin" + File.separator + "java")
            addAll(ManagementFactory.getRuntimeMXBean().inputArguments)
            add("-cp")
            add(ManagementFactory.getRuntimeMXBean().classPath)
            add("ru.alexeystarchikov.moneywallet.MainKt")
        }
        Runtime.getRuntime().exec(cmd.toTypedArray())
        exitProcess(0)
    }

    override fun triggerRebirth() {
        TODO("Not yet implemented")
    }

    @Composable
    override fun SelectImage(onSelect: (RawSource) -> Unit, onError: (Throwable) -> Unit) {
        TODO("Not yet implemented")
    }

    @Composable
    override fun SelectFile(
        media: String,
        onSelect: (RawSource) -> Unit,
        onError: (Throwable) -> Unit
    ) {
//        JFileChooser().showOpenDialog()
//        java.awt.FileDialog()
    }

    override fun shareFile(fullPath: String, title: String, mediaType: String) {
    }

    override fun cancelNotification(notificationId: Int) {
        TODO("Not yet implemented")
    }

    override fun onBackPressed(): Boolean {
//        TODO("Not yet implemented")
        return false
    }
}