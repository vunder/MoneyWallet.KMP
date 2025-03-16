package ru.alexeystarchikov.moneywallet.dataImport.application

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.math.BigDecimal
import kotlin.uuid.Uuid

class ImportDataResolver private constructor(
    private val accounts: List<Account>,
    private val categories: MutableList<Category>,
    private val receivers: MutableList<Receiver>,
    private val projects: MutableList<Project>
) {
    fun resolveAccountId(name: String?): Uuid? =
        name?.let { accounts.find { it.name.contains(name, true) }?.id }

    fun resolveCategoryId(name: String?, amount: BigDecimal, database: MoneyWalletDatabase): Uuid? {
        if (name.isNullOrBlank())
            return null

        val parts = name.split(":").filter { it.isNotBlank() }.toTypedArray()
        var parentId: Uuid? = null
        var category: Category?
        for (i in parts.indices) {
            category = categories.find { it.parentId == parentId && it.name.equals(parts[i], true) }
            if (category == null) {
                category = Category(parts[i], amount > BigDecimal.ZERO)
                category.parentId = parentId
                category.fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                runBlocking {
                    database.categoryDao.add(category)
                }
                categories.add(category)
            }
            parentId = category.id
        }
        return parentId
    }

    fun resolveReceiverId(name: String?, database: MoneyWalletDatabase): Uuid? {
        if (name.isNullOrBlank())
            return null

        val receiver = receivers.find { it.name.equals(name, true) } ?: run {
            val newReceiver = Receiver(name)
            database.receiverDao.add(newReceiver)
            receivers.add(newReceiver)
            newReceiver
        }
        return receiver.id
    }

    fun resolveProjectId(name: String?, database: MoneyWalletDatabase): Uuid? {
        if (name.isNullOrBlank())
            return null

        val parts = name.split(":").filter { it.isNotBlank() }.toTypedArray()
        var project = projects.find { it.fullName.equals(name, true) }
        var parentId = project?.id
        if (project == null) {
            if (parts.size == 1) {
                project = Project(parts[0])
                database.projectDao.add(project)
                parentId = project.id
            } else {
                for (i in parts.indices) {
                    project =
                        projects.find { it.parentId == parentId && it.name.equals(parts[i], true) }
                    if (project == null) {
                        project = Project(parts[i], null)
                        project.parentId = parentId
                        project.fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                        database.projectDao.add(project)
                        projects.add(project)
                    }
                    parentId = project.id
                }
            }
        }
        return parentId
    }

    companion object {
        suspend fun create(database: MoneyWalletDatabase): ImportDataResolver = ImportDataResolver(
            accounts = database.accountRepo.all.first(),
            categories = database.categoryRepo.all.first().toMutableList(),
            receivers = database.receiverDao.all.first().toMutableList(),
            projects = database.projectRepo.all.first().toMutableList()
        )
    }
}