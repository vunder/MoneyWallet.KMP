package ru.alexeystarchikov.moneywallet.transactions.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsScreen
import androidx.core.net.toUri

class ViewAllTransactionsAction: ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val browserIntent = Intent(Intent.ACTION_VIEW,
            "mwapp://${TransactionsScreen.List.route}/Total".toUri())
            .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(browserIntent)
    }
}