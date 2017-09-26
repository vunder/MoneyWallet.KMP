package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.db.SupportSQLiteDatabase;
import android.arch.persistence.room.Database;
import android.arch.persistence.room.Room;
import android.arch.persistence.room.RoomDatabase;
import android.arch.persistence.room.migration.Migration;
import android.content.Context;
import android.support.annotation.NonNull;

import java.util.Locale;

import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountGroupPair;
import ru.alexeystarchikov.moneywallet.Models.AccountsGroup;
import ru.alexeystarchikov.moneywallet.Models.Budget;
import ru.alexeystarchikov.moneywallet.Models.BudgetAccount;
import ru.alexeystarchikov.moneywallet.Models.BudgetCategory;
import ru.alexeystarchikov.moneywallet.Models.BudgetProject;
import ru.alexeystarchikov.moneywallet.Models.BudgetReceiver;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Option;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.Models.Version;

/**
 * Created by alexe on 31.08.2017.
 */

@Database(
        entities = {
                Account.class, AccountGroupPair.class, AccountsGroup.class, BudgetAccount.class,
                BudgetCategory.class, BudgetProject.class, BudgetReceiver.class, Budget.class,
                Category.class, Currency.class, CurrencyRate.class, HistoryScheduledSplit.class,
                HistoryScheduledTransaction.class, Option.class, Project.class, Receiver.class,
                ScheduledSplit.class, ScheduledTransaction.class, Split.class, Transaction.class,
                TransactionImage.class, TransactionLocation.class, Version.class
        },
        version = 1
)
public abstract class MoneyWalletDatabase extends RoomDatabase {

    public abstract CurrencyDao getCurrencyDao();
    public abstract CurrencyRateDao getCurrencyRateDao();
    public abstract AccountDao getAccountsDao();
    public abstract CategoryDao getCategoriesDao();
    public abstract ProjectDao getProjectsDao();

    private static MoneyWalletDatabase mInstance;

    public static MoneyWalletDatabase getInstance(Context context) {
        if (mInstance == null) {
            mInstance = Room.databaseBuilder(context, MoneyWalletDatabase.class, "moneywallet.sqlite")
                    .allowMainThreadQueries()
                    .addCallback(new Callback() {
                        @Override
                        public void onCreate(@NonNull SupportSQLiteDatabase db) {
                            super.onCreate(db);

                            //Currencies
                            switch (Locale.getDefault().getCountry().toLowerCase()) {
                                case "ru":
                                    db.execSQL("INSERT INTO Currency (Name, Suffix, Digits, ISOCode, IsPrefix, IsMain) VALUES" +
                                            "('Российский рубль', '\u20BD', 2, 'RUB', 0, 1)," +
                                            "('US Dollar', '$', 2, 'USD', 1, 0)," +
                                            "('Euro', '€', 2, 'EUR', 1, 0)," +
                                            "('Pound sterling', '£', 2, 'GBP', 1, 0);");
                                    break;
                                default:
                                    db.execSQL("INSERT INTO Currency (Name, Suffix, Digits, ISOCode, IsPrefix, IsMain) VALUES" +
                                            "('US Dollar', '$', 2, 'USD', 1, 1)," +
                                            "('Euro', '€', 2, 'EUR', 1, 0)," +
                                            "('Pound sterling', '£', 2, 'GBP', 1, 0);");
                                    break;
                            }

                            //Exchange rates

                            //Accounts
                        }
                    })
                    .build();
        }

//            Currency mainCurrency = new Currency();
//            mainCurrency.setName("Рубль");
//            mainCurrency.setSuffix("р.");
//            mainCurrency.setDigits(2);
//            mainCurrency.setISOCode("RUR");
//            mainCurrency.setPrefix(false);
//            mainCurrency.setMain(true);
//            mInstance.getCurrencyDao().add(mainCurrency);
        }
        return mInstance;
    }

}
