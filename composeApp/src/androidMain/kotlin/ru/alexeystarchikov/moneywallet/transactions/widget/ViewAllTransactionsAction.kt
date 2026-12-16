package ru.alexeystarchikov.moneywallet.transactions.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import ru.alexeystarchikov.moneywallet.models.KpiDrillDown
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsRoutes
import androidx.core.net.toUri

class ViewAllTransactionsAction: ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val browserIntent = Intent(Intent.ACTION_VIEW,
            TransactionsRoutes.List.deepLinkUri(KpiDrillDown.Total).toUri())
            .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(browserIntent)
    }
}
