package ru.alexeystarchikov.moneywallet.Services;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.io.FileInputStream;
import java.io.InputStream;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Encryption;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class BackupWorker extends Worker {
    public BackupWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        return Result.success();
    }

    private byte[] prepareDatabaseBackup() {
        MoneyWalletDatabase database = MoneyWalletDatabase.createInstance(getApplicationContext());
        PreferencesHelper.backupValues(getApplicationContext(), database.getOptionDao());
        database.getOpenHelper().getWritableDatabase().execSQL("VACUUM;");
        database.close();
        InputStream is;
        byte[] data = null;
        try {
            is = new FileInputStream(getApplicationContext().getDatabasePath("moneywallet.sqlite"));
            data = Encryption.encrypt(is);
            is.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return data;
    }
}
