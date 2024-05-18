package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback

class OpenAccountDetailsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val string = parameters[ACCOUNT_ID]
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("mwapp://account-details/$string"))
            .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(browserIntent)
    }

    companion object {
        val ACCOUNT_ID = ActionParameters.Key<String>("accountId")
    }
}