package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.services.notifications.models.SplitNotificationModel
import kotlin.uuid.ExperimentalUuidApi

class SplitModel(
    var ID: String? = null,
    var Amount: String? = null,
    var Category: String? = null,
    var Project: String? = null,
    var Memo: String? = null
) {

    @OptIn(ExperimentalUuidApi::class)
    companion object {
        fun toSplitModel(split: SplitNotificationModel?): SplitModel? {
            if (split == null) return null
            val model = SplitModel()
            model.ID = split.id.asString()
            model.Amount = split.amount.toString()
            if (split.category != null) {
                model.Category = split.category.fullName
            }
            if (split.project != null) {
                model.Project = split.project.fullName
            }
            if (split.memo != null && split.memo.trim { it <= ' ' }.isNotBlank()) {
                model.Memo = split.memo
            }
            return model
        }
    }
}
