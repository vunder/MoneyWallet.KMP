package ru.alexeystarchikov.moneywallet.Cloud.Models

import android.os.Parcelable
import android.text.TextUtils
import kotlinx.android.parcel.Parcelize
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.SplitNotificationModel
import ru.alexeystarchikov.moneywallet.StringUtils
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
            model.ID = Integer.toString(split.Id)
            model.Amount = split.Amount.toString()
            if (split.Category != null) {
                model.Category = split.Category!!.fullName
            }
            if (split.Project != null) {
                model.Project = split.Project!!.fullName
            }
            if (split.Memo != null && !StringUtils.isEmpty(split.Memo!!.trim { it <= ' ' })) {
                model.Memo = split.Memo
            }
            return model
        }

        fun toSplit(model: SplitModel, db: MoneyWalletDatabase): Split {
            val split = Split()
            split.amount = BigDecimal.valueOf(model.Amount!!.toDouble())
            if (!StringUtils.isEmpty(model.Category)) {
                val parts = model.Category!!.split(":").toTypedArray()
                var parentId: Int? = null
                var category: Category?
                for (i in parts.indices) {
                    category = if (parentId != null) db.categoryDao.find(parts[i], parentId) else db.categoryDao.find(parts[i])
                    if (category == null) {
                        category = Category(parts[i], split.amount.compareTo(BigDecimal.ZERO) > 0)
                        category.parentId = parentId
                        val name = StringBuilder(parts[0])
                        for (j in 1 until i) {
                            name.append(":").append(parts[j])
                        }
                        if (i > 0) {
                            name.append(":").append(parts[i])
                        }
                        category.fullName = name.toString()
                        parentId = db.categoryDao.add(category).toInt()
                    } else {
                        parentId = category.id
                    }
                }
                split.categoryId = parentId
            }
            if (!StringUtils.isEmpty(model.Project)) {
                val parts = model.Project!!.split(":").toTypedArray()
                var project = db.projectDao.findFullname(model.Project)
                if (project == null) {
                    if (parts.size == 1) {
                        project = Project(parts[0], null)
                        project.id = db.projectDao.add(project).toInt()
                    } else {
                        var parentId: Int? = null
                        for (i in parts.indices) {
                            project = if (parentId != null) db.projectDao.find(parts[i], parentId) else db.projectDao.find(parts[i])
                            if (project == null) {
                                project = Project(parts[i], null)
                                project.parentId = parentId
                                val fullNameParts = Arrays.copyOfRange(parts, 0, i + 1)
                                project.fullName = TextUtils.join(":", fullNameParts)
                                parentId = db.projectDao.add(project).toInt()
                            } else {
                                parentId = project.id
                            }
                        }
                    }
                }
                if (project != null) split.projectId = project.id
            }
            if (!StringUtils.isEmpty(model.Memo)) {
                split.memo = model.Memo
            }
            return split
        }
    }
}