package ru.alexeystarchikov.moneywallet.transactions.widget

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen

class EditTransactionAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        parameters[TRANSACTION_ID]?.toUUID()?.let { id ->
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                "mwapp://${TransactionEditScreen.EditorScreen.edit(id)}".toUri()
            ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
            context.startActivity(browserIntent)
        }
    }

    companion object {
        val TRANSACTION_ID = ActionParameters.Key<String>("transactionId")
    }
}