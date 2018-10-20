package ru.alexeystarchikov.moneywallet.Services.Notifications;

import android.content.Context;
import android.os.Parcel;
import android.util.Pair;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import io.reactivex.Observable;
import io.reactivex.subjects.BehaviorSubject;
import io.reactivex.subjects.ReplaySubject;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;

public class NotificationService {

    private Context mContext;
    private File mFolder;

    public NotificationService(Context context) {
        mContext = context;
//        mFolder = new File(mContext.getFilesDir().getPath() + "/Handle");
    }

    private BehaviorSubject<Pair<TransactionNotification, TransactionNotification>> mSource = BehaviorSubject.create();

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
//        if (mSource.hasObservers()) {
            mSource.onNext(new Pair<>(oldTransaction, newTransaction));
//        } else if (mFolder.exists() || mFolder.mkdir()) {
//            Parcel parcel = Parcel.obtain();
//            try {
//                parcel.writeByte(oldTransaction != null ? (byte)1 : 0);
//                if (oldTransaction != null) {
//                    parcel.writeParcelable(oldTransaction, 0);
//                }
//                parcel.writeByte(newTransaction != null ? (byte)1 : 0);
//                if (newTransaction != null) {
//                    parcel.writeParcelable(newTransaction, 0);
//                }
//                byte[] bytes = parcel.createByteArray();
//                String filename = (mFolder.list().length + 1) + ".dat";
//                File file = new File(mFolder, filename);
//                FileOutputStream outputStream;
//                try {
//                    outputStream = new FileOutputStream(file);
//                    outputStream.write(bytes);
//                    outputStream.close();
//                } catch (IOException e) {
//                    e.printStackTrace();
//                }
//            }
//            finally {
//                parcel.recycle();
//            }
//        }
    }

    public Observable<Pair<TransactionNotification, TransactionNotification>> queue() {
        return mSource;//.subscribeOn(Schedulers.io());
    }

}
