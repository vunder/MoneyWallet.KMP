package ru.alexeystarchikov.moneywallet.Services.Notifications;

import android.content.Context;
import android.os.Parcel;
import android.util.Pair;

import org.greenrobot.eventbus.EventBus;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

import io.reactivex.Observable;
import io.reactivex.subjects.PublishSubject;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;

public class NotificationService {

    private Context mContext;
    private File mFolder;

    public NotificationService(Context context) {
        mContext = context;
        if (mContext != null) {
            mFolder = new File(mContext.getFilesDir().getPath() + "/Handle");
        }
    }

    private PublishSubject<Pair<TransactionNotification, TransactionNotification>> mSource = PublishSubject.create();

    public void handle(TransactionNotification oldTransaction, TransactionNotification newTransaction) {
        EventBus.getDefault().post(new TransactionNotificationPair(oldTransaction, newTransaction));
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
            checkFiles();
            EventBus.getDefault().post(new TransactionNotificationPair(oldTransaction, newTransaction));
            mSource.onNext(new Pair<>(oldTransaction, newTransaction));
        } else if (mFolder != null && (mFolder.exists() || mFolder.mkdir())) {
            Parcel parcel = Parcel.obtain();
            try {
                parcel.writeByte(oldTransaction != null ? (byte)1 : 0);
                if (oldTransaction != null) {
                    parcel.writeParcelable(oldTransaction, 0);
                }
                parcel.writeByte(newTransaction != null ? (byte)1 : 0);
                if (newTransaction != null) {
                    parcel.writeParcelable(newTransaction, 0);
                }
                byte[] bytes = parcel.createByteArray();
                String filename = (mFolder.list().length + 1) + ".dat";
                File file = new File(mFolder, filename);
                FileOutputStream outputStream;
                try {
                    outputStream = new FileOutputStream(file);
                    outputStream.write(bytes);
                    outputStream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            finally {
                parcel.recycle();
            }
        }
    }

    public Observable<Pair<TransactionNotification, TransactionNotification>> queue() {
        return mSource;//.subscribeOn(Schedulers.io());
    }

    private void checkFiles() {
        if (mFolder != null && (mFolder.exists() || mFolder.mkdir())) {
            for (File file : mFolder.listFiles()) {
                byte[] buffer = null;
                try {
                    FileInputStream stream = new FileInputStream(file);
                    buffer = new byte[(int)file.length()];
                    if (stream.read(buffer) <= buffer.length) {
                        buffer = null;
                    }
                    stream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
                if (buffer != null) {
                    Parcel parcel = Parcel.obtain();
                    try {
                        parcel.unmarshall(buffer, 0, buffer.length);
                        TransactionNotification oldTransaction = null;
                        if (parcel.readByte() == 1) {
                            oldTransaction = TransactionNotification.CREATOR.createFromParcel(parcel);
                        }
                        TransactionNotification newTransaction = null;
                        if (parcel.readByte() == 1) {
                            newTransaction = TransactionNotification.CREATOR.createFromParcel(parcel);
                        }
                        EventBus.getDefault().post(new TransactionNotificationPair(oldTransaction, newTransaction));
                        mSource.onNext(new Pair<>(oldTransaction, newTransaction));
                    } finally {
                        parcel.recycle();
                    }
                }
                file.delete();
            }
        }
    }

}
