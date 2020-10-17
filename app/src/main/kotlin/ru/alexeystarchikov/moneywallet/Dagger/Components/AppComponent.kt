package ru.alexeystarchikov.moneywallet.Dagger.Components

import dagger.Component
import ru.alexeystarchikov.moneywallet.*
import ru.alexeystarchikov.moneywallet.Accounts.*
import ru.alexeystarchikov.moneywallet.AccountsWidget.AccountsBalanceWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.Budgets.BudgetDetailsFragment
import ru.alexeystarchikov.moneywallet.Budgets.BudgetFragment
import ru.alexeystarchikov.moneywallet.Budgets.BudgetListFragment
import ru.alexeystarchikov.moneywallet.Dagger.Modules.AppModule
import ru.alexeystarchikov.moneywallet.Dagger.Modules.DatabaseModule
import ru.alexeystarchikov.moneywallet.Dagger.Modules.InternalInfrastructureModule
import ru.alexeystarchikov.moneywallet.Dagger.Modules.MobileServicesModule
import ru.alexeystarchikov.moneywallet.Dialogs.*
import ru.alexeystarchikov.moneywallet.Preferences.*
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.*
import ru.alexeystarchikov.moneywallet.Reports.ReportSettingsFragment
import ru.alexeystarchikov.moneywallet.Reports.ReportViewFragment
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity
import ru.alexeystarchikov.moneywallet.Reports.ReportsListFragment
import ru.alexeystarchikov.moneywallet.Reports.Views.ReportViewFragmentBase
import ru.alexeystarchikov.moneywallet.Reports.Widget.ReportWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.Services.SharedDataService
import ru.alexeystarchikov.moneywallet.Services.TransactionsWatcherService
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewFragment
import ru.alexeystarchikov.moneywallet.map.MapFragment
import ru.alexeystarchikov.moneywallet.tags.TagDialogFragment
import ru.alexeystarchikov.moneywallet.tags.TagsCatalogFragment
import javax.inject.Singleton

@Component(modules = [AppModule::class, DatabaseModule::class, InternalInfrastructureModule::class, MobileServicesModule::class])
@Singleton
interface AppComponent {
    fun inject(fragment: TransactionFragment?)
    fun inject(fragment: ReviewFragment?)
    fun inject(fragment: AccountDetailsFragment?)
    fun inject(fragment: AccountEditFragment?)
    fun inject(fragment: BudgetFragment?)
    fun inject(fragment: BudgetListFragment?)
    fun inject(fragment: CurrencyFragment?)
    fun inject(fragment: CurrencyListFragment?)
    fun inject(activity: MainActivity?)
    fun inject(fragment: SplitEditDialogFragment?)
    fun inject(fragment: ScheduledTransactionListFragment?)
    fun inject(fragment: TransactionFragmentBase?)
    fun inject(fragment: AccountSelectionDialogFragment?)
    fun inject(fragment: AmountDialogFragment?)
    fun inject(fragment: BudgetProjectSelectionDialogFragment?)
    fun inject(fragment: BudgetReceiverSelectionDialogFragment?)
    fun inject(fragment: CategorySelectionDialogFragment?)
    fun inject(fragment: ProjectSelectionDialogFragment?)
    fun inject(fragment: ReceiverSelectionDialogFragment?)
    fun inject(fragment: AccountListFragment?)
    fun inject(fragment: DatabasePreferenceFragment?)
    fun inject(service: TransactionsWatcherService?)
    fun inject(service: SharedDataService?)
    fun inject(preference: SharedDataSubscribersPreferenceDialogFragmentCompat?)
    fun inject(fragment: SharedDataPreferenceFragment?)
    fun inject(fragment: TransactionListFragment?)
    fun inject(fragment: BudgetDetailsFragment?)
    fun inject(fragment: CategoryDialogFragment?)
    fun inject(fragment: ReceiverDialogFragment?)
    fun inject(fragment: ProjectDialogFragment?)
    fun inject(fragment: LoanCalculatorOptionsFragment?)
    fun inject(fragment: LoanCalculatorChartFragment?)
    fun inject(activity: ReportsActivity?)
    fun inject(fragment: ReportsListFragment?)
    fun inject(fragment: ReportViewFragment?)
    fun inject(fragment: ReportSettingsFragment?)
    fun inject(fragment: ReportDateRangeDialogFragment?)
    fun inject(fragment: CatalogsFragment?)
    fun inject(fragment: ReceiversCatalogFragment?)
    fun inject(fragment: CategoriesCatalogFragment?)
    fun inject(fragment: ProjectsCatalogFragment?)
    fun inject(activity: AccountsBalanceWidgetConfigureActivity?)
    fun inject(fragment: ProjectsSelectionDialogFragment?)
    fun inject(fragment: ReceiversSelectionDialogFragment?)
    fun inject(fragment: CategoriesSelectionDialogFragment?)
    fun inject(fragment: CurrencyTransferDialogFragment?)
    fun inject(fragment: AccountGroupEditFragment?)
    fun inject(preference: DatabaseResetPreferenceDialogFragmentCompat?)
    fun inject(fragment: TransactionImagesFragment?)
    fun inject(fragment: ReportViewFragmentBase?)
    fun inject(fragment: AccountsSelectionDialogFragment?)
    fun inject(fragment: NewCustomReportDialogFragment?)
    fun inject(activity: SettingsActivity?)
    fun inject(fragment: ShortcutsFragment?)
    fun inject(fragment: ShortcutEditFragment?)
    fun inject(fragment: TagsSelectionDialogFragment?)
    fun inject(fragment: DebitCardEditFragment?)
    fun inject(fragment: BankAccountEditFragment?)
    fun inject(fragment: CreditCardEditFragment?)
    fun inject(fragment: DatabaseCsvExportPreferenceDialogFragmentCompat?)
    fun inject(fragment: DatabaseExcelExportPreferenceDialogFragmentCompat?)
    fun inject(activity: ReportWidgetConfigureActivity?)
    fun inject(fragment: CalendarViewFragment?)
    fun inject(dialogFragment: LocationSelectionDialogFragment?)
    fun inject(fragment: MapFragment?)
    fun inject(fragment: AppAboutFragment?)
    fun inject(fragment: SettingsFragment?)
    fun inject(fragment: TagsCatalogFragment?)
    fun inject(fragment: TagDialogFragment?)
}
