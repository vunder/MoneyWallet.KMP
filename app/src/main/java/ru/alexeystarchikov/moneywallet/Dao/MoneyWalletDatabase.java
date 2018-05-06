package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.db.SupportSQLiteDatabase;
import android.arch.persistence.room.Database;
import android.arch.persistence.room.Room;
import android.arch.persistence.room.RoomDatabase;
import android.content.Context;
import android.support.annotation.NonNull;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;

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
                TransactionImage.class, TransactionLocation.class, Version.class
        },
        version = 1
)
public abstract class MoneyWalletDatabase extends RoomDatabase {

    public abstract CurrencyDao getCurrencyDao();
    public abstract CurrencyRateDao getCurrencyRateDao();
    public abstract AccountDao getAccountDao();
    public abstract CategoryDao getCategoryDao();
    public abstract ProjectDao getProjectDao();
    public abstract TransactionDao getTransactionDao();
    public abstract BudgetDao getBudgetDao();
    public abstract ScheduledTransactionDao getScheduledTransactionDao();
    public abstract ReceiverDao getReceiverDao();
    public abstract OptionDao getOptionDao();
    public abstract HistoryScheduledTransactionDao getHistoryScheduledTransactionDao();

    public static MoneyWalletDatabase createInstance(Context context) {
        MoneyWalletDatabase instance = Room.databaseBuilder(context, MoneyWalletDatabase.class, "moneywallet.sqlite")
                .addCallback(new Callback() {
                    @Override
                    public void onCreate(@NonNull SupportSQLiteDatabase db) {
                        super.onCreate(db);
                        //Creating triggers
                        db.execSQL("CREATE TRIGGER IF NOT EXISTS delete_transaction BEFORE DELETE ON \"Transaction\" FOR EACH ROW " +
                                "BEGIN " +
                                "  DELETE FROM Split WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                                "  DELETE FROM TransactionImage WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                                "  DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                                "END;");
                        db.execSQL("CREATE TRIGGER IF NOT EXISTS delete_scheduledtransaction BEFORE DELETE ON ScheduledTransaction FOR EACH ROW " +
                                "BEGIN " +
                                "  DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=Old.ScheduleID;" +
                                "END;");
                        db.execSQL("CREATE TRIGGER IF NOT EXISTS delete_budget BEFORE DELETE ON Budget FOR EACH ROW " +
                                "BEGIN " +
                                "  DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                                "  DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                                "  DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                                "  DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                                "END;");
                        db.execSQL("CREATE TRIGGER IF NOT EXISTS delete_account BEFORE DELETE ON Account FOR EACH ROW " +
                                "BEGIN " +
                                "  DELETE FROM AccountGroupPair WHERE AccountAccountID=Old.AccountID;" +
//TODO: Reset accounts group balance update it
                                "  DELETE FROM BudgetAccount WHERE AccountAccountID=Old.AccountID;" +
//TODO: Reset budget balance to update it
//TODO: Delete splits
//Delete transactions
                                "  DELETE FROM \"Transaction\" WHERE OtherTransactionTransactionID IN (SELECT TransactionID FROM \"Transaction\" as source WHERE source.AccountAccountID=Old.AccountID);" +
                                "  DELETE FROM \"Transaction\" WHERE AccountAccountID=Old.AccountID;" +
//Delete scheduled transactions
                                "  DELETE FROM ScheduledTransaction WHERE OtherTransactionScheduleID IN (SELECT ScheduleID FROM ScheduledTransaction as source WHERE source.AccountAccountID=Old.AccountID);" +
                                "  DELETE FROM ScheduledTransaction WHERE AccountAccountID=Old.AccountID;" +
//Delete history scheduled transactions
                                "  DELETE FROM HistoryScheduledTransaction WHERE OtherTransactionHistoryScheduleID IN (SELECT HistoryScheduleID FROM ScheduledTransaction as source WHERE source.AccountAccountID=Old.AccountID);" +
                                "  DELETE FROM HistoryScheduledTransaction WHERE AccountAccountID=Old.AccountID;" +
                                "END;");
                        db.execSQL("CREATE TRIGGER IF NOT EXISTS delete_accountsgroup BEFORE DELETE ON AccountsGroup FOR EACH ROW " +
                                "BEGIN " +
                                "  DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=Old.AccountsGroupID;" +
                                "END;");
                        db.execSQL("CREATE TRIGGER IF NOT EXISTS delete_category BEFORE DELETE ON Category FOR EACH ROW " +
                                "BEGIN " +
                                "  UPDATE Category SET ParentCategoryCategoryID=Old.ParentCategoryCategoryID WHERE ParentCategoryCategoryID=Old.CategoryID;" +
                                "  DELETE FROM BudgetCategory WHERE CategoryCategoryID=Old.CategoryID;" +
//TODO: Reset budget balance to update it
                                "  UPDATE \"Transaction\" SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                                "  UPDATE Split SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                                "  UPDATE ScheduledTransaction SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                                "  UPDATE ScheduledSplit SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                                "  UPDATE HistoryScheduledTransaction SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                                "  UPDATE HistoryScheduledSplit SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                                "END;");
                        db.execSQL("CREATE TRIGGER IF NOT EXISTS delete_project BEFORE DELETE ON Project FOR EACH ROW " +
                                "BEGIN " +
                                "  UPDATE Project SET ParentProjectProjectID=Old.ParentProjectProjectID WHERE ParentProjectProjectID=Old.ProjectID;" +
                                "  DELETE FROM BudgetProject WHERE ProjectProjectID=Old.ProjectID;" +
//TODO: Reset budget balance to update it
                                "  UPDATE \"Transaction\" SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                                "  UPDATE Split SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                                "  UPDATE ScheduledTransaction SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                                "  UPDATE ScheduledSplit SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                                "  UPDATE HistoryScheduledTransaction SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                                "  UPDATE HistoryScheduledSplit SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                                "END;");
                        db.execSQL("CREATE TRIGGER IF NOT EXISTS delete_receiver BEFORE DELETE ON Receiver FOR EACH ROW " +
                                "BEGIN " +
                                "  UPDATE \"Transaction\" SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                                "  UPDATE ScheduledTransaction SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                                "  UPDATE HistoryScheduledTransaction SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                                "  DELETE FROM BudgetReceiver WHERE ReceiverReceiverID=Old.ReceiverID;" +
                                "END;");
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
                case "us":
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, true));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 1.196, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 1.358, currencyList.get(2)));
                    break;
                case "ru":
                    currencyList.add(new Currency("Российский рубль", "₽", 2, "RUB", false, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 57.65, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 68.96, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 78.16, currencyList.get(3)));
                    break;
                case "gb":
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 0.7362, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 0.8808, currencyList.get(2)));
                    break;
                case "ua":
                    currencyList.add(new Currency("Українська гривня", "₴", 2, "UAH", false, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 26.22, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 31.36, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 35.55, currencyList.get(3)));
                    break;
                case "by":
                    currencyList.add(new Currency("Беларускі рубе́ль", "Br", 2, "BYR", false, true));
                    currencyList.add(new Currency("Российский рубль", "₽", 2, "RUB", false, false));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 0.03407, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 1.96, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 2.345, currencyList.get(3)));
                    rates.add(new CurrencyRate(date, 2.662, currencyList.get(4)));
                    break;
                case "kg":
                    currencyList.add(new Currency("Киргизский сом", "сом", 2, "KGS", false, true));
                    currencyList.add(new Currency("Российский рубль", "₽", 2, "RUB", false, false));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 1.19, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 68.48, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 81.93, currencyList.get(3)));
                    rates.add(new CurrencyRate(date, 93.02, currencyList.get(4)));
                    break;
                case "uz":
                    currencyList.add(new Currency("Узбекский сум", "сўм", 2, "UZS", false, true));
                    currencyList.add(new Currency("Российский рубль", "₽", 2, "RUB", false, false));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 139, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 8012, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 9583, currencyList.get(3)));
                    rates.add(new CurrencyRate(date, 10860, currencyList.get(4)));
                    break;
                case "br":
                    currencyList.add(new Currency("Brazilian real", "сўм", 2, "BRL", true, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 21).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 3.128, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 3.723, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 4.216, currencyList.get(3)));
                    break;
                case "za":
                    currencyList.add(new Currency("South African Rand", "R", 2, "ZAR", true, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 21).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 13.14, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 15.72, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 17.85, currencyList.get(3)));
                    break;
                case "ro":
                    currencyList.add(new Currency("Romanian leu", "lei", 2, "RON", false, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 4.06, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 4.857, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 5.515, currencyList.get(3)));
                    break;
                case "md":
                    currencyList.add(new Currency("Leu moldovenesc", "L", 2, "MDL", false, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 18.03, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 21.56, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 24.44, currencyList.get(3)));
                    break;
                case "bg":
                    currencyList.add(new Currency("Bulgarian lev", "лв", 2, "BGN", false, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 20).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 1.629, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 1.956, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 2.204, currencyList.get(3)));
                    break;
                case "ca":
                    currencyList.add(new Currency("Canadian dollar", "лв", 2, "CAD", true, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 20).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 1.223, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 1.468, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 1.655, currencyList.get(3)));
                    break;
                case "th":
                    currencyList.add(new Currency("บาท", "лв", 2, "THB", true, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 33.07, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 39.56, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 44.91, currencyList.get(3)));
                    break;
                case "pl":
                    currencyList.add(new Currency("Polish złoty", "zł", 2, "PLN", false, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 3.586, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 4.29, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 4.871, currencyList.get(3)));
                    break;
                case "in":
                    currencyList.add(new Currency("Indian rupee", "₹", 2, "INR", true, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 64.08, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 76.66, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 87.03, currencyList.get(3)));
                    break;
                case "cz":
                    currencyList.add(new Currency("Koruna Česká", "Kč", 2, "CZK", false, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 21.79, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 26.07, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 29.6, currencyList.get(3)));
                    break;
                case "tr":
                    currencyList.add(new Currency("Türk lirası", "₺", 2, "TRY", true, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 3.553, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 4.25, currencyList.get(2)));
                    rates.add(new CurrencyRate(date, 4.825, currencyList.get(3)));
                    break;
                default:
                    currencyList.add(new Currency("Euro", "€", 2, "EUR", true, true));
                    currencyList.add(new Currency("US Dollar", "$", 2, "USD", true, false));
                    currencyList.add(new Currency("Pound sterling", "£", 2, "GBP", true, false));
                    currencies.add(currencyList);
                    currencyList = instance.getCurrencyDao().getAll();
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    rates.add(new CurrencyRate(date, 1, currencyList.get(0)));
                    rates.add(new CurrencyRate(date, 0.8361, currencyList.get(1)));
                    rates.add(new CurrencyRate(date, 1.133, currencyList.get(2)));
                    break;
            }
        }
        CategoryDao categories = instance.getCategoryDao();
        if (!categories.hasItems()) {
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
            subCategoryList.add(new Category(context.getString(R.string.db_category2_sub1_gasoline), false,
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
        AccountDao accounts = instance.getAccountDao();
        if (!accounts.hasItems()) {
            Currency mainCurrency = currencies.getMainCurrency();
            accounts.add(new Account(context.getString(R.string.db_account_cash), AccountType.Cash,
                    mainCurrency));
            accounts.add(new Account(context.getString(R.string.db_account_creditcard), AccountType.CreditCard,
                    mainCurrency));
            accounts.add(new Account(context.getString(R.string.db_account_bankaccount), AccountType.BankAccount,
                    mainCurrency));
        }
        return instance;
    }
}
