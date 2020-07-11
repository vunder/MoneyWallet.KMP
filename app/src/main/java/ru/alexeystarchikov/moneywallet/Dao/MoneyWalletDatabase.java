package ru.alexeystarchikov.moneywallet.Dao;

import android.content.Context;
import android.database.Cursor;

import androidx.sqlite.db.SupportSQLiteOpenHelper;
import androidx.sqlite.db.SupportSQLiteQuery;

public class MoneyWalletDatabase {
    public CurrencyDao getCurrencyDao() {
        return mDatabaseInternal.getCurrencyDao();
    }
    public CurrencyRateDao getCurrencyRateDao(){
        return mDatabaseInternal.getCurrencyRateDao();
    }
    public AccountDao getAccountDao(){
        return mDatabaseInternal.getAccountDao();
    }
    public CategoryDao getCategoryDao(){
        return mDatabaseInternal.getCategoryDao();
    }
    public ProjectDao getProjectDao(){
        return mDatabaseInternal.getProjectDao();
    }
    public TransactionDao getTransactionDao(){
        return mDatabaseInternal.getTransactionDao();
    }
    public TagDao getTagDao(){
        return mDatabaseInternal.getTagDao();
    }
    public BudgetDao getBudgetDao(){
        return mDatabaseInternal.getBudgetDao();
    }
    public ScheduledTransactionDao getScheduledTransactionDao(){
        return mDatabaseInternal.getScheduledTransactionDao();
    }
    public ReceiverDao getReceiverDao(){
        return mDatabaseInternal.getReceiverDao();
    }
    public OptionDao getOptionDao(){
        return mDatabaseInternal.getOptionDao();
    }
    public HistoryScheduledTransactionDao getHistoryScheduledTransactionDao(){
        return mDatabaseInternal.getHistoryScheduledTransactionDao();
    }

    public static synchronized MoneyWalletDatabase createInstance(Context context) {
        return new MoneyWalletDatabase(MoneyWalletDatabaseInternal.createInstance(context, "moneywallet.sqlite"));
    }

    public static synchronized MoneyWalletDatabase createInstance(Context context, String databaseName) {
        return new MoneyWalletDatabase(MoneyWalletDatabaseInternal.createInstance(context, databaseName));
    }

    private MoneyWalletDatabaseInternal mDatabaseInternal;

    public MoneyWalletDatabase(MoneyWalletDatabaseInternal db) {
        mDatabaseInternal = db;
    }

    public void recreate(Context context) {
        mDatabaseInternal = MoneyWalletDatabaseInternal.createInstance(context, "moneywallet.sqlite");
    }

    //Exposing Room methods
    public void close() {
        mDatabaseInternal.close();
    }

    public SupportSQLiteOpenHelper getOpenHelper() {
        return mDatabaseInternal.getOpenHelper();
    }

    public Cursor query(String query, Object[] args) {
        return mDatabaseInternal.query(query, args);
    }

    public Cursor query(SupportSQLiteQuery query) {
        return mDatabaseInternal.query(query);
    }
}
