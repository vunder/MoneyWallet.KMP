package ru.alexeystarchikov.moneywallet.AccountsWidget;

import android.content.Intent;
import android.widget.RemoteViewsService;

public class AccountsWidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new AccountsWidgetServiceFactory(getApplicationContext(), intent);
    }
}
