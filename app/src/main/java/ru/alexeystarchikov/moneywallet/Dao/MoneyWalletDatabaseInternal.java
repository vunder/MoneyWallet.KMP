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
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_3_4;
import ru.alexeystarchikov.moneywallet.Dao.migrations.Triggers;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair;
import ru.alexeystarchikov.moneywallet.models.AccountsGroup;
import ru.alexeystarchikov.moneywallet.models.Budget;
import ru.alexeystarchikov.moneywallet.models.BudgetAccount;
import ru.alexeystarchikov.moneywallet.models.BudgetCategory;
import ru.alexeystarchikov.moneywallet.models.BudgetProject;
import ru.alexeystarchikov.moneywallet.models.BudgetReceiver;
import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.CurrencyRate;
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit;
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction;
import ru.alexeystarchikov.moneywallet.models.Option;
import ru.alexeystarchikov.moneywallet.models.Project;
import ru.alexeystarchikov.moneywallet.models.Receiver;
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.models.Split;
import ru.alexeystarchikov.moneywallet.models.Tag;
import ru.alexeystarchikov.moneywallet.models.TagTransaction;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.models.TransactionImage;
import ru.alexeystarchikov.moneywallet.models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.models.Version;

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
        version = 4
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

    static synchronized MoneyWalletDatabaseInternal createInstance(Context context, String databaseName) {
        return Room.databaseBuilder(context, MoneyWalletDatabaseInternal.class, databaseName)
                .addMigrations(
                        Migration_1_2.getMIGRATION(),
                        Migration_2_3.getMIGRATION(),
                        Migration_3_4.getMIGRATION()
                )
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
