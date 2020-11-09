package ru.alexeystarchikov.moneywallet.AccountsWidget

import android.content.Intent
import android.widget.RemoteViewsService

class AccountsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent?): RemoteViewsFactory {
        return AccountsWidgetServiceFactory(applicationContext, intent!!)
    }
}
