package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.db.SupportSQLiteDatabase;
import android.arch.persistence.room.Database;
import android.arch.persistence.room.Room;
import android.arch.persistence.room.RoomDatabase;
import android.arch.persistence.room.migration.Migration;
import android.content.ContentValues;
import android.content.Context;
import android.support.annotation.NonNull;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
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
                    .build();
        }

        CurrencyDao currencies = mInstance.getCurrencyDao();
        CurrencyRateDao rates = mInstance.getCurrencyRateDao();
        List<Currency> currencyList = new ArrayList<>();
        Date date = Calendar.getInstance().getTime();
        if (currencies.getAllCurrencies().size() == 0) {
            switch (Locale.getDefault().getCountry().toLowerCase()) {
                case "ru":
                    currencyList.add(new Currency("Российский рубль", "₽", 2, "RUB", false, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 57.65, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 68.96, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 78.16, currencyList.get(3)));
                    break;
                case "us":
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, true));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 1.196, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 1.358, currencyList.get(2)));
                    break;
                default:
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 0.8361, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 1.133, currencyList.get(2)));
                    break;
            }
        }
        return mInstance;
    }

}
