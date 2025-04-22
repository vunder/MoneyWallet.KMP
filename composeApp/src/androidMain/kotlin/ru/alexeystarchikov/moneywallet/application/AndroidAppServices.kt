package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.io.RawSource
import kotlinx.io.asSource
import ru.alexeystarchikov.moneywallet.AndroidApp
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.domain.AppServices
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader

class AndroidAppServices(private val context: Context) : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:".toUri()

            putExtra(Intent.EXTRA_EMAIL, arrayOf(receiver))
            if (subject.isNotBlank())
                putExtra(Intent.EXTRA_SUBJECT, subject)
            if (body.isNotBlank())
                putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(emailIntent, "Send email...").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    override fun openUrl(url: String) {
        val browserIntent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(browserIntent)
    }

    override fun openImage(path: String) {
        val file = File(path)
        val uri =
            FileProvider.getUriForFile(context, "${BuildKonfig.APPLICATION_ID}.fileProvider", file)
        val shareIntent = Intent()
            .setAction(Intent.ACTION_VIEW)
            .setDataAndType(uri, "image/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val resInfoList = context.packageManager
            .queryIntentActivities(shareIntent, PackageManager.MATCH_DEFAULT_ONLY)
        for (resolveInfo in resInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            context.grantUriPermission(
                packageName,
                uri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        context.startActivity(shareIntent)
    }

    override fun getApplicationLogs(): String = buildString {
        //write log to file
        val pid = Process.myPid()
        appendLine("Current PID=$pid").appendLine()
        try {
            val command = String.format("logcat -d -v threadtime *:*")
            val process = Runtime.getRuntime().exec(command)

            val reader = BufferedReader(InputStreamReader(process.inputStream))
            var currentLine: String?
            while ((reader.readLine().also { currentLine = it }) != null) {
//                                if (currentLine!!.contains(pid.toString())) {
                appendLine(currentLine)
//                                }
            }

            //Runtime.getRuntime().exec("logcat -d -v time -f "+file.getAbsolutePath());
        } catch (e: IOException) {
            append(e.toString())
        }


        //clear the log
        try {
            Runtime.getRuntime().exec("logcat -c")
        } catch (_: IOException) {
        }
    }

    override val hasDynamicColors: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    override fun restartApp() {
        // Recreating app main activity when changing theme
        TaskStackBuilder.create(context)
            .addNextIntent(Intent(context, MainActivity::class.java))
            .addNextIntent((context as AndroidApp).activity!!.intent)
            .startActivities()
    }

    override fun triggerRebirth() {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        context.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }

    @Composable
    override fun SelectFile(
        media: String,
        onSelect: (RawSource) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val launcher =
            rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri ->
                uri?.let {
                    try {
                        onSelect(context.contentResolver.openInputStream(uri)!!.asSource())
                    } catch (e: Throwable) {
                        onError(e)
                    }
                }
            }
        LaunchedEffect(Unit) {
            launcher.launch(media)
        }
    }

    @Composable
    override fun SelectImage(
        onSelect: (RawSource) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val picker =
            rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                uri?.let {
                    try {
                        onSelect(context.contentResolver.openInputStream(uri)!!.asSource())
                    } catch (e: Throwable) {
                        onError(e)
                    }
                }
            }
        LaunchedEffect(Unit) {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    override fun shareFile(fullPath: String, title: String, mediaType: String) {
        val file = File(fullPath)
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildKonfig.APPLICATION_ID}.fileProvider",
            file
        )
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = mediaType.ifBlank { "application/octet-stream" }
            putExtra(
                Intent.EXTRA_STREAM,
                uri
            )
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val chooser = Intent.createChooser(
            shareIntent,
            title
        )
        val resInfoList = context.packageManager
            .queryIntentActivities(chooser, PackageManager.MATCH_DEFAULT_ONLY)
        for (resolveInfo in resInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            context.grantUriPermission(
                packageName,
                uri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        context.startActivity(chooser)
    }

    override fun cancelNotification(notificationId: Int) {
        val notificationManager = NotificationManagerCompat.from(context)
        notificationManager.cancel(notificationId)
    }

    override fun onBackPressed(): Boolean {
        val act =
            ((context.applicationContext as? AndroidApp)?.activity as? androidx.activity.ComponentActivity)
        if (act != null) {
            act.onBackPressedDispatcher.onBackPressed()
            return true
        } else {
            return false
        }
    }
}