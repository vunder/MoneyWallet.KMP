package ru.alexeystarchikov.moneywallet.dagger.components

import dagger.Component
import ru.alexeystarchikov.moneywallet.*
import ru.alexeystarchikov.moneywallet.accounts.*
import ru.alexeystarchikov.moneywallet.accountsWidget.AccountsBalanceWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.budgets.BudgetDetailsFragment
import ru.alexeystarchikov.moneywallet.budgets.BudgetFragment
import ru.alexeystarchikov.moneywallet.budgets.BudgetListFragment
import ru.alexeystarchikov.moneywallet.dialogs.*
import ru.alexeystarchikov.moneywallet.preferences.*
import ru.alexeystarchikov.moneywallet.Reports.*
import ru.alexeystarchikov.moneywallet.Reports.dialogs.*
import ru.alexeystarchikov.moneywallet.Reports.views.ReportViewFragmentBase
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewFragment
import ru.alexeystarchikov.moneywallet.cloud.CloudServiceWrapper
import ru.alexeystarchikov.moneywallet.currencies.CurrencyFragment
import ru.alexeystarchikov.moneywallet.currencies.CurrencyListFragment
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dagger.modules.*
import ru.alexeystarchikov.moneywallet.map.LocationSelectionDialogFragmentBase
import ru.alexeystarchikov.moneywallet.services.*
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.tags.TagDialogFragment
import ru.alexeystarchikov.moneywallet.tags.TagsCatalogFragment
import ru.alexeystarchikov.moneywallet.viewModels.ViewModelFactory
import javax.inject.Singleton

@Component(modules = [AppModule::class, DatabaseModule::class, InternalInfrastructureModule::class, MobileServicesModule::class, SynchronizationModule::class])
@Singleton
interface AppComponent {
//    fun viewModelsFactory(): ViewModelFactory

//    fun inject(fragment: TransactionFragment?)
//    fun inject(fragment: DashboardFragment?)
//    fun inject(fragment: AccountDetailsFragment?)
//    fun inject(fragment: AccountEditFragment?)
//    fun inject(fragment: BudgetFragment?)
//    fun inject(fragment: BudgetListFragment?)
//    fun inject(fragment: CurrencyFragment?)
//    fun inject(fragment: CurrencyListFragment?)
//    fun inject(activity: MainActivity?)
//    fun inject(fragment: SplitEditDialogFragment?)
//    fun inject(fragment: ScheduledTransactionListFragment?)
//    fun inject(fragment: TransactionFragmentBase?)
//    fun inject(fragment: AccountSelectionDialogFragment?)
//    fun inject(fragment: AmountDialogFragment?)
//    fun inject(fragment: BudgetProjectSelectionDialogFragment?)
//    fun inject(fragment: BudgetReceiverSelectionDialogFragment?)
//    fun inject(fragment: CategorySelectionDialogFragment?)
//    fun inject(fragment: ProjectSelectionDialogFragment?)
//    fun inject(fragment: ReceiverSelectionDialogFragment?)
//    fun inject(fragment: AccountListFragment?)
//    fun inject(fragment: DatabasePreferenceFragment?)
//    fun inject(service: TransactionsWatcherService?)
//    fun inject(service: SharedDataService?)
//    fun inject(preference: SharedDataSubscribersPreferenceDialogFragmentCompat?)
//    fun inject(fragment: SharedDataPreferenceFragment?)
//    fun inject(fragment: TransactionListFragment?)
//    fun inject(fragment: BudgetDetailsFragment?)
//    fun inject(fragment: CategoryDialogFragment?)
//    fun inject(fragment: ReceiverDialogFragment?)
//    fun inject(fragment: ProjectDialogFragment?)
//    fun inject(fragment: LoanCalculatorOptionsFragment?)
//    fun inject(fragment: LoanCalculatorChartFragment?)
//    fun inject(activity: ReportsActivity?)
//    fun inject(fragment: ReportsListFragment?)
//    fun inject(fragment: ReportsSimpleListFragment?)
//    fun inject(fragment: ReportViewFragment?)
//    fun inject(fragment: ReportSettingsFragment?)
//    fun inject(fragment: ReportDateRangeDialogFragment?)
//    fun inject(fragment: CatalogsFragment?)
//    fun inject(fragment: ReceiversCatalogFragment?)
//    fun inject(fragment: CategoriesCatalogFragment?)
//    fun inject(fragment: ProjectsCatalogFragment?)
//    fun inject(activity: AccountsBalanceWidgetConfigureActivity?)
//    fun inject(fragment: ProjectsSelectionDialogFragment?)
//    fun inject(fragment: ReceiversSelectionDialogFragment?)
//    fun inject(fragment: CategoriesSelectionDialogFragment?)
//    fun inject(fragment: CurrencyTransferDialogFragment?)
//    fun inject(fragment: AccountGroupEditFragment?)
//    fun inject(preference: DatabaseResetPreferenceDialogFragmentCompat?)
//    fun inject(fragment: TransactionImagesFragment?)
//    fun inject(fragment: ReportViewFragmentBase?)
//    fun inject(fragment: AccountsSelectionDialogFragment?)
//    fun inject(fragment: NewCustomReportDialogFragment?)
//    fun inject(activity: SettingsActivity?)
//    fun inject(fragment: ShortcutsFragment?)
//    fun inject(fragment: ShortcutEditFragment?)
//    fun inject(fragment: TagsSelectionDialogFragment?)
//    fun inject(fragment: DebitCardEditFragment?)
//    fun inject(fragment: BankAccountEditFragment?)
//    fun inject(fragment: CreditCardEditFragment?)
//    fun inject(fragment: DatabaseCsvExportPreferenceDialogFragmentCompat?)
//    fun inject(fragment: DatabaseExcelExportPreferenceDialogFragmentCompat?)
//    fun inject(activity: ReportWidgetConfigureActivity?)
//    fun inject(fragment: CalendarViewFragment?)
//    fun inject(fragment: AppAboutFragment?)
//    fun inject(fragment: SettingsFragment?)
//    fun inject(fragment: TagsCatalogFragment?)
//    fun inject(fragment: TagDialogFragment?)
//    fun inject(fragment: BudgetCategorySelectionDialogFragment?)
//    fun inject(fragment: BudgetAccountSelectionDialogFragment?)
//    fun inject(fragment: SynchronizationPreferenceFragment?)
//    fun inject(app: App?)
//    fun inject(worker: SynchronizationWorker?)
//    fun inject(wrapper: CloudServiceWrapper?)
//    fun inject(wrapper: BackupWorker?)
//    fun inject(wrapper: DatabaseMaintenanceWorker?)
//    fun inject(wrapper: ScheduledTransactionsWorker?)
//    fun inject(activity: SignInHandlerActivity?)
//    fun inject(fragment: SavedBackupBottomSheetFragment?)
//    fun inject(fragment: LocationSelectionDialogFragmentBase?)
//    fun inject(fragment: DepositEditFragment?)
}
