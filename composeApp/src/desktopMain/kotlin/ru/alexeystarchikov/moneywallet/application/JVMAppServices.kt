package ru.alexeystarchikov.moneywallet.application

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openFileSaver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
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

    override fun shareFile(fullPath: String, title: String, mediaType: String) {
        CoroutineScope(Dispatchers.Main).launch {
            FileKit.openFileSaver(Path(fullPath).name)?.let { file ->
                SystemFileSystem.atomicMove(Path(fullPath), Path(file.file.absolutePath))
            }
        }
    }

    override fun cancelNotification(notificationId: Int) {
        TODO("Not yet implemented")
    }

    override fun onBackPressed(): Boolean {
//        TODO("Not yet implemented")
        return false
    }

    override fun openAppPermissionsSettings() {
//        TODO("Not yet implemented")
    }
}