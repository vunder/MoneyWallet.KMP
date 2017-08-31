package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Database;
import android.arch.persistence.room.Room;
import android.arch.persistence.room.RoomDatabase;
import android.content.Context;

import junit.runner.Version;

import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;
import ru.alexeystarchikov.moneywallet.Models.Option;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.Models.VersionChange;

/**
 * Created by alexe on 31.08.2017.
 */

@Database(entities = {
        Account.class, Currency.class, CurrencyRate.class, Option.class, Project.class, Receiver.class, Split.class,
        Transaction.class, TransactionImage.class, TransactionLocation.class, Version.class }, version = 1)
public abstract class MoneyWalletDatabase extends RoomDatabase {

    public abstract CurrencyRateDao getCurrencyRateDao();

    private static MoneyWalletDatabase mInstance;

    public static MoneyWalletDatabase getInstance(Context context) {
        if (mInstance == null) {
            mInstance = Room.databaseBuilder(context, MoneyWalletDatabase.class, "moneywallet.sqlite").build();
        }
        return mInstance;
    }

}
