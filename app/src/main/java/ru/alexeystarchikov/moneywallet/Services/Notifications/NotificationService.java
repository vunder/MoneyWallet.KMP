package ru.alexeystarchikov.moneywallet.Services.Notifications;

import android.content.Context;
import android.util.Pair;

import io.reactivex.Observable;
import io.reactivex.subjects.PublishSubject;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;

public class NotificationService {

    private Context mContext;

    public NotificationService(Context context) {
        mContext = context;
    }

    private PublishSubject<Pair<TransactionNotification, TransactionNotification>> mSource = PublishSubject.create();

    public void handle(TransactionNotification oldTransaction, TransactionNotification newTransaction) {
        mSource.onNext(new Pair<>(oldTransaction, newTransaction));
    }

    public void handle(TransactionNotification oldTransaction, TransactionNotification newTransaction, boolean fromSync) {
        if (oldTransaction != null) {
            oldTransaction.FromSync = fromSync;
        }
        if (newTransaction != null) {
            newTransaction.FromSync = fromSync;
        }
        mSource.onNext(new Pair<>(oldTransaction, newTransaction));
    }

    public Observable<Pair<TransactionNotification, TransactionNotification>> queue() {
        return mSource;//.subscribeOn(Schedulers.io());
    }

}
