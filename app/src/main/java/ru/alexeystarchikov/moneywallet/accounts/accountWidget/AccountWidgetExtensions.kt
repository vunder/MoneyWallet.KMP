package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.updateAll
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import java.util.UUID

suspend fun Context.updateAllAccountWidgets() {
//    val manager = GlanceAppWidgetManager(this)
//    val widget = AccountWidget()
//    val glanceIds = manager.getGlanceIds(widget.javaClass)
    AccountWidget().updateAll(this)
}

suspend fun Context.updateAccountWidgets(accounts: Set<UUID>) {
    Log.d("account widget", "updateAll")
    val manager = GlanceAppWidgetManager(this)
    val widget = AccountWidget()
    val glanceIds = manager.getGlanceIds(widget.javaClass)
    glanceIds.forEach { glanceId ->
        val id = widget.getAppWidgetState<Preferences>(
            this,
            glanceId
        )[AccountWidget.ACCOUNT_ID_KEY]?.toUUID() ?: emptyGuid()
        if (id.isNotEmpty() && accounts.contains(id))
            widget.update(this, glanceId)
    }
}
