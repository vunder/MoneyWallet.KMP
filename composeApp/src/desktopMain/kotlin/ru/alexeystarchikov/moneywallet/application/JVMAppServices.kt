package ru.alexeystarchikov.moneywallet.application

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openFileSaver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import me.kosert.flowbus.GlobalBus
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.ErrorNotification
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import java.awt.Desktop
import java.io.File
import java.lang.management.ManagementFactory
import java.net.URI
import kotlin.jvm.optionals.getOrNull
import kotlin.system.exitProcess
import kotlin.use

class JVMAppServices(
    private val crashLogger: CrashLogger
) : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        if (Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
            val encodedSubject = UrlEncoderUtil.encode(subject)
            val encodedBody = UrlEncoderUtil.encode(body)
            val emailUrl = "mailto:$receiver?subject=$encodedSubject&body=$encodedBody"
            val mailUri = URI(emailUrl)
            Desktop.getDesktop().mail(mailUri)
        } else {
            GlobalBus.post(ShowSnackbarMessageEvent("no mail support"))
        }
    }

    override fun launchEmailWithAttachment(
        receiver: String,
        subject: String,
        body: String,
        attachmentPath: String
    ) {
        // mailto cannot carry attachments: open the draft and reveal the diagnostics file to attach manually
        launchEmail(receiver, subject, "$body\nPlease attach the diagnostics file from the opened folder.\n")
        try {
            File(attachmentPath).parentFile?.let { Desktop.getDesktop().open(it) }
        } catch (e: Exception) {
            crashLogger.logError(e, "launchEmailWithAttachment: cannot open folder")
        }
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
        val java = File(System.getProperty("java.home"), "bin" + File.separator + "java")
        val cmd = buildList<String> {
            // Packaged (jpackage) runtime has no bin/java; re-run the native launcher instead
            if (System.getProperty("os.name").contains("windows", true) || !java.exists()) {
                add(ProcessHandle.current().info().command().getOrNull() ?: "")
            } else {
                add(java.path)
                addAll(ManagementFactory.getRuntimeMXBean().inputArguments)
                add("-cp")
                add(ManagementFactory.getRuntimeMXBean().classPath)
                add("ru.alexeystarchikov.moneywallet.MainKt")
            }
        }
        Runtime.getRuntime().exec(cmd.toTypedArray())
        exitProcess(0)
    }

    override fun shareFile(fullPath: String, title: String, mediaType: String) {
        CoroutineScope(Dispatchers.IO).launch {
            FileKit.openFileSaver(
                suggestedName = Path(fullPath).name,
                defaultExtension = null
            )?.let { file ->
                try {
                    SystemFileSystem.sink(Path(file.file.absolutePath)).use { sink ->
                        SystemFileSystem.source(Path(fullPath)).use { source ->
                            source.buffered().use { b ->
                                b.transferTo(sink)
                            }
                        }
                    }
                    SystemFileSystem.delete(Path(fullPath))
//                    SystemFileSystem.atomicMove(Path(fullPath), Path(file.file.absolutePath))
                } catch (ex: Throwable) {
                    GlobalBus.post(ErrorNotification("Error", ex.message ?: ""))
                    crashLogger.logError(ex, "JVMAppService.shareFile")
                }
            }
        }
    }

    override fun cancelNotification(notificationId: Int) {
//        TODO("Not yet implemented")
    }

    override fun onBackPressed(): Boolean {
//        TODO("Not yet implemented")
        return false
    }
}
