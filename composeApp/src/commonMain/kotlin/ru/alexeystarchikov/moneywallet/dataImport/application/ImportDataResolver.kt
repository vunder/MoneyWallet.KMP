package ru.alexeystarchikov.moneywallet.dataImport.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.displayName
import kotlin.uuid.Uuid

class ImportDataResolver private constructor(
    private val accounts: List<Account>,
    private val categories: MutableList<Category>,
    private val receivers: MutableList<Receiver>,
    private val projects: MutableList<Project>
) {
    fun resolveAccountId(name: String?): Uuid? =
        name?.let { accounts.find { it.name.contains(name, true) }?.id }

    suspend fun resolveCategoryId(
        name: String?,
        amount: BigDecimal,
        database: IMoneyWalletDatabase
    ): Uuid? {
        if (name.isNullOrBlank())
            return null

        val parts = name.split(":").filter { it.isNotBlank() }.toTypedArray()
        var parentId: Uuid? = null
        var category: Category?
        for (i in parts.indices) {
            category = categories.find { it.parentId == parentId && it.name.equals(parts[i], true) }
            if (category == null) {
                category = Category(name = parts[i], income = amount > BigDecimal.ZERO)
                category.id = Uuid.new()
                category.parentId = parentId
                category.fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                database.categoryDao.add(category)
                categories.add(category)
            }
            parentId = category.id
        }
        return parentId
    }

    suspend fun resolveReceiverId(name: String?, database: IMoneyWalletDatabase): Uuid? {
        if (name.isNullOrBlank())
            return null

        val known = receivers.find { it.displayName.equals(name, true) }
            // Files exported before the receivers hierarchy have short names
            ?: receivers.find { it.name.equals(name, true) }
        if (known != null)
            return known.id

        var parent: Receiver? = null
        for (part in name.split(":").filter { it.isNotBlank() }) {
            parent = receivers.find { it.parentId == parent?.id && it.name.equals(part, true) }
                ?: Receiver(part, parent).also {
                    it.id = Uuid.new()
                    database.receiverDao.add(it)
                    receivers.add(it)
                }
        }
        return parent?.id
    }

    suspend fun resolveProjectId(name: String?, database: IMoneyWalletDatabase): Uuid? {
        if (name.isNullOrBlank())
            return null

        val parts = name.split(":").filter { it.isNotBlank() }.toTypedArray()
        var project = projects.find { it.fullName.equals(name, true) }
        var parentId = project?.id
        if (project == null) {
            if (parts.size == 1) {
                project = Project(id = Uuid.new(), name = parts[0])
                database.projectDao.add(project)
                parentId = project.id
            } else {
                for (i in parts.indices) {
                    project =
                        projects.find { it.parentId == parentId && it.name.equals(parts[i], true) }
                    if (project == null) {
                        project = Project(
                            id = Uuid.new(),
                            name = parts[i],
                            parentId = parentId,
                            fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                        )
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
        // One-shot queries, not Flow.first(): observing a table inside the import's write transaction deadlocks
        suspend fun create(database: IMoneyWalletDatabase): ImportDataResolver = ImportDataResolver(
            accounts = database.accountDao.all(),
            categories = database.categoryDao.all().toMutableList(),
            receivers = database.receiverDao.all().toMutableList(),
            projects = database.projectDao.all().toMutableList()
        )
    }
}