package ru.alexeystarchikov.moneywallet.cloud.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.services.notifications.models.SplitNotificationModel
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Split
import java.math.BigDecimal
import java.util.*

@Parcelize
class SplitModel(
    var ID: String? = null,
    var Amount: String? = null,
    var Category: String? = null,
    var Project: String? = null,
    var Memo: String? = null
) : Parcelable {

    companion object {
        fun toSplitModel(split: SplitNotificationModel?): SplitModel? {
            if (split == null) return null
            val model = SplitModel()
            model.ID = split.Id.asString()
            model.Amount = split.Amount.toString()
            if (split.Category != null) {
                model.Category = split.Category!!.fullName
            }
            if (split.Project != null) {
                model.Project = split.Project!!.fullName
            }
            if (split.Memo != null && split.Memo!!.trim { it <= ' ' }.isNotBlank()) {
                model.Memo = split.Memo
            }
            return model
        }

        fun toSplit(model: SplitModel, db: MoneyWalletDatabase): Split {
            val split = Split()
            split.amount = BigDecimal.valueOf(model.Amount!!.toDouble())
            if (!model.Category.isNullOrBlank()) {
                val parts = model.Category!!.split(":").toTypedArray()
                var parentId: UUID? = null
                var category: Category?
                for (i in parts.indices) {
                    category = if (parentId != null) db.categoryDao.findExact(
                        parts[i],
                        parentId
                    ) else db.categoryDao.findExact(parts[i])
                    if (category == null) {
                        category = Category(parts[i], split.amount > BigDecimal.ZERO)
                        category.parentId = parentId
                        category.fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                        db.categoryDao.add(category)
                    }
                    parentId = category.id
                }
                split.categoryId = parentId
            }
            if (!model.Project.isNullOrBlank()) {
                val parts = model.Project!!.split(":").toTypedArray()
                var project = db.projectDao.findFullname(model.Project!!)
                var parentId = project?.id
                if (project == null) {
                    if (parts.size == 1) {
                        project = Project(parts[0])
                        db.projectDao.add(project)
                        parentId = project.id
                    } else {
                        for (i in parts.indices) {
                            project =
                                if (parentId != null)
                                    db.projectDao.findExact(parts[i], parentId)
                                else
                                    db.projectDao.findExact(parts[i])
                            if (project == null) {
                                project = Project(parts[i])
                                project.parentId = parentId
                                project.fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                                db.projectDao.add(project)
                            }
                            parentId = project.id
                        }
                    }
                }
                split.projectId = parentId
            }
            if (!model.Memo.isNullOrBlank()) {
                split.memo = model.Memo
            }
            return split
        }
    }
}
