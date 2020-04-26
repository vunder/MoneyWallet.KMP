package ru.alexeystarchikov.moneywallet.Dao;

import android.content.Context;
import android.os.AsyncTask;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Dao.migrations.Indices;
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_1_2;
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_2_3;
import ru.alexeystarchikov.moneywallet.Dao.migrations.Triggers;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountGroupPair;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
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
import ru.alexeystarchikov.moneywallet.Models.Tag;
import ru.alexeystarchikov.moneywallet.Models.TagTransaction;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.Models.Version;
import ru.alexeystarchikov.moneywallet.R;

@Database(
        entities = {
                Account.class, AccountGroupPair.class, AccountsGroup.class, BudgetAccount.class,
                BudgetCategory.class, BudgetProject.class, BudgetReceiver.class, Budget.class,
                Category.class, Currency.class, CurrencyRate.class, HistoryScheduledSplit.class,
                HistoryScheduledTransaction.class, Option.class, Project.class, Receiver.class,
                ScheduledSplit.class, ScheduledTransaction.class, Split.class, Transaction.class,
                TransactionImage.class, TransactionLocation.class, Version.class, Tag.class,
                TagTransaction.class
        },
        version = 3
)
public abstract class MoneyWalletDatabaseInternal extends RoomDatabase {
    public abstract CurrencyDao getCurrencyDao();

    public abstract CurrencyRateDao getCurrencyRateDao();

    public abstract AccountDao getAccountDao();

    public abstract CategoryDao getCategoryDao();

    public abstract ProjectDao getProjectDao();

    public abstract TransactionDao getTransactionDao();

    public abstract TagDao getTagDao();

    public abstract BudgetDao getBudgetDao();

    public abstract ScheduledTransactionDao getScheduledTransactionDao();

    public abstract ReceiverDao getReceiverDao();

    public abstract OptionDao getOptionDao();

    public abstract HistoryScheduledTransactionDao getHistoryScheduledTransactionDao();

    static synchronized MoneyWalletDatabaseInternal createInstance(Context context) {
        MoneyWalletDatabaseInternal instance = Room.databaseBuilder(context, MoneyWalletDatabaseInternal.class, "moneywallet.sqlite")
                .addMigrations(Migration_1_2.MIGRATION)
                .addMigrations(Migration_2_3.MIGRATION)
//                .fallbackToDestructiveMigrationOnDowngrade()
                .addCallback(new Callback() {
                    @Override
                    public void onCreate(@NonNull SupportSQLiteDatabase db) {
                        super.onCreate(db);
                        Triggers.createTriggers(db);
                        Indices.createIndices(db);
                    }

                    @Override
                    public void onOpen(@NonNull SupportSQLiteDatabase db) {
                        super.onOpen(db);
                        new PopulateDbTask(context, db).execute();
                    }
                })
                .allowMainThreadQueries()
                .build();

        CurrencyDao currencies = instance.getCurrencyDao();
        CurrencyRateDao rates = instance.getCurrencyRateDao();
        List<Currency> currencyList = new ArrayList<>();
        Date date;
        if (!currencies.hasItems()) {
            switch (Locale.getDefault().getCountry().toLowerCase()) {
            }
        }
        CategoryDao categories = instance.getCategoryDao();
        if (!categories.hasAny()) {
            List<Category> categoryList = new ArrayList<>();
            categoryList.add(new Category(context.getString(R.string.db_category1_salary), true));
            categoryList.add(new Category(context.getString(R.string.db_category2_automobile), false));
            categoryList.add(new Category(context.getString(R.string.db_category3_food), false));
            categoryList.add(new Category(context.getString(R.string.db_category4_bills), false));
            categories.add(categoryList);
            categoryList = categories.all();
            List<Category> subCategoryList = new ArrayList<>();
            subCategoryList.add(new Category(context.getString(R.string.db_category1_sub1_basic), true,
                    categoryList.get(0)));
            subCategoryList.add(new Category(context.getString(R.string.db_category1_sub2_bonus), true,
                    categoryList.get(0)));
            subCategoryList.add(new Category(context.getString(R.string.db_category1_sub3_overtime), true,
                    categoryList.get(0)));
            subCategoryList.add(new Category(context.getString(R.string.db_category2_sub1_gasoline), false,
                    categoryList.get(1)));
            subCategoryList.add(new Category(context.getString(R.string.db_category2_sub2_repair), false,
                    categoryList.get(1)));
            subCategoryList.add(new Category(context.getString(R.string.db_category2_sub3_service), false,
                    categoryList.get(1)));
            subCategoryList.add(new Category(context.getString(R.string.db_category3_sub1_products), false,
                    categoryList.get(2)));
            subCategoryList.add(new Category(context.getString(R.string.db_category3_sub2_lunch), false,
                    categoryList.get(2)));
            subCategoryList.add(new Category(context.getString(R.string.db_category3_sub3_restaurant), false,
                    categoryList.get(2)));
            subCategoryList.add(new Category(context.getString(R.string.db_category4_sub1_internet), false,
                    categoryList.get(3)));
            subCategoryList.add(new Category(context.getString(R.string.db_category4_sub2_phone), false,
                    categoryList.get(3)));
            subCategoryList.add(new Category(context.getString(R.string.db_category4_sub3_electricity), false,
                    categoryList.get(3)));
            subCategoryList.add(new Category(context.getString(R.string.db_category4_sub4_rent), false,
                    categoryList.get(3)));
            categories.add(subCategoryList);
        }
        return instance;
    }

    private static class PopulateDbTask extends AsyncTask<Void, Void, Void> {
        private Context context;
        private SupportSQLiteDatabase supportSQLiteDatabase;

        PopulateDbTask(Context context, SupportSQLiteDatabase supportSQLiteDatabase) {
            this.context = context;
            this.supportSQLiteDatabase = supportSQLiteDatabase;
        }

        @Override
        protected Void doInBackground(Void... params) {
            new DatabasePopulator().populate(context, supportSQLiteDatabase);
            return null;
        }
    }
}
