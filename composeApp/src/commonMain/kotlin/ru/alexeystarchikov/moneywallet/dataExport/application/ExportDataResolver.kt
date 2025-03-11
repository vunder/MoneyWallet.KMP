package ru.alexeystarchikov.moneywallet.dataExport.application

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.math.BigDecimal
import kotlin.uuid.Uuid

class ExportDataResolver private constructor(
    accounts: List<Account>,
    projects: List<Project>,
    categories: List<Category>,
    receivers: List<Receiver>,
) {
    private val accountNames = accounts.associate { it.id to it.name }.toMutableMap()
    private val projectNames = projects.associate { it.id to it.fullName }.toMutableMap()
    private val categoryNames = categories.associate { it.id to it.fullName }.toMutableMap()
    private val receiverNames = receivers.associate { it.id to it.name }.toMutableMap()

    fun resolveAccount(accountId: Uuid): String =
        accountNames.getOrPut(
            key = accountId,
            defaultValue = { "(account with id $accountId does not exists)" })

    fun resolveProject(projectId: Uuid?): String? =
        if (projectId == null)
            ""
        else
            projectNames.getOrPut(
                key = projectId,
                defaultValue = { "(project with id $projectId does not exists)" })

    fun resolveCategory(categoryId: Uuid?, otherAccountId: Uuid?): String? {
        if (categoryId == null && otherAccountId == null)
            return ""

        return if (categoryId != null) {
            categoryNames.getOrPut(
                key = categoryId,
                defaultValue = { "(category with id $categoryId does not exists)" }
            )
        } else {
            resolveAccount(otherAccountId!!)
        }
    }

    fun resolveReceiver(receiverId: Uuid?): String? =
        if (receiverId == null)
            ""
        else
            receiverNames.getOrPut(
                key = receiverId,
                defaultValue = { "(receiver with id $receiverId does not exists)" }
            )

    companion object {
        suspend fun create(database: MoneyWalletDatabase): ExportDataResolver = ExportDataResolver(
            accounts = database.accountRepo.all.first(),
            projects = database.projectRepo.all.first(),
            categories = database.categoryRepo.all.first(),
            receivers = database.receiverDao.all.first(),
        )
    }
}