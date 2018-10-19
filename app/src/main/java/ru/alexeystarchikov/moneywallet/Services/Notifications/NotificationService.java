package ru.alexeystarchikov.moneywallet.Services.Notifications;

import android.content.Context;
import android.util.Pair;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;

import io.reactivex.Observable;
import io.reactivex.subjects.PublishSubject;
import ru.alexeystarchikov.moneywallet.Cloud.XmlGeneratorFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;

public class NotificationService {

    private Context mContext;
    private File mFolder;

    public NotificationService(Context context) {
        mContext = context;
        mFolder = new File(mContext.getFilesDir().getPath() + "/Handle");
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
        if (mSource.hasObservers()) {
            mSource.onNext(new Pair<>(oldTransaction, newTransaction));
        } else if (mFolder.exists() || mFolder.mkdir()) {
            byte[] bytes = XmlGeneratorFactory.SerializeTransaction(oldModel, newModel, sender, subscriber);
            String filename = Long.toString(Calendar.getInstance().getTime().getTime()) + ".xml";
            File file = new File(mFolder, filename);
            FileOutputStream outputStream = new FileOutputStream(file);
            outputStream.write(bytes);
            outputStream.close();
        }
    }

    public Observable<Pair<TransactionNotification, TransactionNotification>> queue() {
        return mSource;//.subscribeOn(Schedulers.io());
    }

}
