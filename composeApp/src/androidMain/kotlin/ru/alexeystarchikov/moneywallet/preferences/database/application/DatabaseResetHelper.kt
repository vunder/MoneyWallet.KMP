package ru.alexeystarchikov.moneywallet.preferences.database.application

import androidx.compose.runtime.Stable

@Stable
class DatabaseResetHelper {
    var allData = false
    var accountsData = false
    var groupsData = false
    var transactionsData = false
    var imagesData = false
    var receiversData = false
    var categoriesData = false
    var projectsData = false
    var scheduleData = false
    var budgetsData = false
    var currenciesData = false

    var value: String?
        get() {
            val checked = HashSet<String>()
            if (allData)
                checked.add(DELETE_ALL_DATA)
            if (accountsData)
                checked.add(DELETE_ACCOUNTS)
            if (groupsData)
                checked.add(DELETE_GROUP_OF_ACCOUNTS)
            if (transactionsData)
                checked.add(DELETE_TRANSACTIONS)
            if (imagesData)
                checked.add(DELETE_IMAGES)
            if (receiversData)
                checked.add(DELETE_RECEIVERS)
            if (categoriesData)
                checked.add(DELETE_CATEGORIES)
            if (projectsData)
                checked.add(DELETE_PROJECTS)
            if (scheduleData)
                checked.add(DELETE_SCHEDULED_TRANSACTION)
            if (budgetsData)
                checked.add(DELETE_BUDGETS)
            if (currenciesData)
                checked.add(DELETE_CURRENCIES)

            return if (checked.size == 11) null else checked.joinToString(",")
        }
        set(value) {
            val checked = HashSet<String>(value?.split(",".toRegex()) ?: emptySet())
            allData =
                checked.isEmpty() || checked.contains(DELETE_ALL_DATA)
            accountsData =
                checked.isEmpty() || checked.contains(DELETE_ACCOUNTS)
            groupsData =
                checked.isEmpty() || checked.contains(DELETE_GROUP_OF_ACCOUNTS)
            transactionsData =
                checked.isEmpty() || checked.contains(DELETE_TRANSACTIONS)
            imagesData =
                checked.isEmpty() || checked.contains(DELETE_IMAGES)
            receiversData =
                checked.isEmpty() || checked.contains(DELETE_RECEIVERS)
            categoriesData =
                checked.isEmpty() || checked.contains(DELETE_CATEGORIES)
            projectsData =
                checked.isEmpty() || checked.contains(DELETE_PROJECTS)
            scheduleData =
                checked.isEmpty() || checked.contains(DELETE_SCHEDULED_TRANSACTION)
            budgetsData =
                checked.isEmpty() || checked.contains(DELETE_BUDGETS)
            currenciesData =
                checked.isEmpty() || checked.contains(DELETE_CURRENCIES)
        }

    companion object {
        const val DELETE_ALL_DATA = "DeleteAllData"
        const val DELETE_ACCOUNTS = "DeleteAccounts"
        const val DELETE_GROUP_OF_ACCOUNTS = "DeleteGroupOfAccounts"
        const val DELETE_TRANSACTIONS = "DeleteTransactions"
        const val DELETE_RECEIVERS = "DeleteReceivers"
        const val DELETE_CATEGORIES = "DeleteCategories"
        const val DELETE_PROJECTS = "DeleteProjects"
        const val DELETE_SCHEDULED_TRANSACTION = "DeleteScheduledTransactions"
        const val DELETE_BUDGETS = "DeleteBudgets"
        const val DELETE_CURRENCIES = "DeleteCurrencies"
        const val DELETE_IMAGES = "DeleteImages"
    }
}
