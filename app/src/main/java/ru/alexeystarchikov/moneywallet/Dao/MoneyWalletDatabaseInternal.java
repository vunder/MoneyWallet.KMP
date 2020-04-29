package ru.alexeystarchikov.moneywallet.Dao;

import android.content.Context;
import android.os.AsyncTask;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import ru.alexeystarchikov.moneywallet.Dao.migrations.Indices;
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_1_2;
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_2_3;
import ru.alexeystarchikov.moneywallet.Dao.migrations.Triggers;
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
import ru.alexeystarchikov.moneywallet.Models.Tag;
import ru.alexeystarchikov.moneywallet.Models.TagTransaction;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.Models.Version;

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
        return Room.databaseBuilder(context, MoneyWalletDatabaseInternal.class, "moneywallet.sqlite")
                .addMigrations(Migration_1_2.MIGRATION)
                .addMigrations(Migration_2_3.MIGRATION)
//                .fallbackToDestructiveMigrationOnDowngrade()
                .addCallback(new Callback() {
                    @Override
                    public void onCreate(@NonNull SupportSQLiteDatabase db) {
                        super.onCreate(db);
                        new DatabasePopulator().populate(context, db);
//                        try {
//                            new PopulateDbTask(context, db).execute().get();
//                        } catch (ExecutionException | InterruptedException ignored) {
//                        }
                        Triggers.createTriggers(db);
                        Indices.createIndices(db);
                    }

                    @Override
                    public void onOpen(@NonNull SupportSQLiteDatabase db) {
                        super.onOpen(db);
                        new DatabaseChecker().check(context, db);
                    }
                })
                .allowMainThreadQueries()
                .build();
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
