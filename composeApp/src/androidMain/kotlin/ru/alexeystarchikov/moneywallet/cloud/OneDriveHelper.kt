package ru.alexeystarchikov.moneywallet.cloud

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AlertDialog
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.cloud.models.QuotaInfo
import androidx.core.net.toUri

const val QUOTA_LIMIT = 10_000_000

fun QuotaInfo.checkQuotaAndShowDialog(
    context: Context,
    minimumRemaining: Int = QUOTA_LIMIT,
    okPressHandler: (() -> Unit)? = null
) {
    if (this.remaining <= minimumRemaining) {
        //show insufficient space message
        AlertDialog.Builder(context)
            .setTitle(R.string.onedrive_insufficient_space_title)
            .setMessage(
                context.getString(
                    R.string.onedrive_insufficient_space_message,
                    this.remaining / 1024.0 / 1024.0
                )
            )
            .setPositiveButton(R.string.onedrive_insufficient_space_button) { _, _ ->
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        "https://onedrive.live.com/?v=managestorage".toUri()
                    )
                )
                okPressHandler?.invoke()
            }
            .show()
    } else {
        okPressHandler?.invoke()
    }
}
