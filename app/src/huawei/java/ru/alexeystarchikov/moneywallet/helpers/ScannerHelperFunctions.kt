package ru.alexeystarchikov.moneywallet.helpers

import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher

fun tryToDownloadApp(launcher: ActivityResultLauncher<Intent>) {
    val marketUri = Uri.parse("appmarket://details?id=com.google.zxing.client.android")
    val marketIntent = Intent(Intent.ACTION_VIEW, marketUri)
    launcher.launch(marketIntent)
}
