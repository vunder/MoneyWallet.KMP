package ru.alexeystarchikov.moneywallet.accountsWidget

import android.content.Intent
import android.widget.RemoteViewsService

class AccountsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        AccountsWidgetServiceFactory(applicationContext, intent)
}
