package ru.alexeystarchikov.moneywallet.services.notifications.models

import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import java.math.BigDecimal
import java.util.*

class SplitNotificationModel(
    var Id: UUID = emptyGuid(),
    var Amount: BigDecimal? = null,
    var Project: Project? = null,
    var Category: Category? = null,
    var Memo: String? = null
)
