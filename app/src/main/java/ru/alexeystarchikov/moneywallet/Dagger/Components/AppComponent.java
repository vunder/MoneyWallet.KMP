package ru.alexeystarchikov.moneywallet.Dagger.Components;

import javax.inject.Singleton;

import dagger.Component;
import ru.alexeystarchikov.moneywallet.AccountDetailsFragment;
import ru.alexeystarchikov.moneywallet.AccountEditFragment;
import ru.alexeystarchikov.moneywallet.AccountListFragment;
import ru.alexeystarchikov.moneywallet.BudgetDetailsFragment;
import ru.alexeystarchikov.moneywallet.BudgetFragment;
import ru.alexeystarchikov.moneywallet.BudgetListFragment;
import ru.alexeystarchikov.moneywallet.CurrencyFragment;
import ru.alexeystarchikov.moneywallet.CurrencyListFragment;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.AppModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.DatabaseModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.InternalInfrastructureModule;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CategoryDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.LoanCalculatorChartFragment;
import ru.alexeystarchikov.moneywallet.LoanCalculatorOptionsFragment;
import ru.alexeystarchikov.moneywallet.MainActivity;
import ru.alexeystarchikov.moneywallet.Preferences.SettingsActivity;
import ru.alexeystarchikov.moneywallet.Preferences.SyncSubscribersPreference;
import ru.alexeystarchikov.moneywallet.ReviewFragment;
import ru.alexeystarchikov.moneywallet.ScheduledTransactionListFragment;
import ru.alexeystarchikov.moneywallet.Services.TransactionsSynchronizationService;
import ru.alexeystarchikov.moneywallet.Services.TransactionsWatcherService;
import ru.alexeystarchikov.moneywallet.SplitEditDialogFragment;
import ru.alexeystarchikov.moneywallet.TransactionFragment;
import ru.alexeystarchikov.moneywallet.TransactionFragmentBase;
import ru.alexeystarchikov.moneywallet.TransactionListFragment;

@Component(modules = { AppModule.class, DatabaseModule.class, InternalInfrastructureModule.class })
@Singleton
public interface AppComponent {
    void inject(TransactionFragment fragment);
    void inject(ReviewFragment fragment);
    void inject(AccountDetailsFragment fragment);
    void inject(AccountEditFragment fragment);
    void inject(BudgetFragment fragment);
    void inject(BudgetListFragment fragment);
    void inject(CurrencyFragment fragment);
    void inject(CurrencyListFragment fragment);
    void inject(MainActivity activity);
    void inject(SplitEditDialogFragment fragment);
    void inject(ScheduledTransactionListFragment fragment);
    void inject(TransactionFragmentBase fragment);
    void inject(AccountSelectionDialogFragment fragment);
    void inject(AmountDialogFragment fragment);
    void inject(BudgetProjectSelectionDialogFragment fragment);
    void inject(BudgetReceiverSelectionDialogFragment fragment);
    void inject(CategorySelectionDialogFragment fragment);
    void inject(ProjectSelectionDialogFragment fragment);
    void inject(ReceiverSelectionDialogFragment fragment);
    void inject(AccountListFragment fragment);
    void inject(SettingsActivity.DatabasePreferenceFragment fragment);
    void inject(TransactionsWatcherService service);
    void inject(TransactionsSynchronizationService service);
    void inject(SyncSubscribersPreference preference);
    void inject(SettingsActivity.SynchronizationPreferenceFragment fragment);
    void inject(TransactionListFragment fragment);
    void inject(BudgetDetailsFragment fragment);
    void inject(CategoryDialogFragment fragment);
    void inject(ReceiverDialogFragment fragment);
    void inject(ProjectDialogFragment fragment);
    void inject(LoanCalculatorOptionsFragment fragment);
    void inject(LoanCalculatorChartFragment fragment);
}
