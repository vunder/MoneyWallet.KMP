package ru.alexeystarchikov.moneywallet.services.notifications.models

import com.mimetis.dotmim.sync.UUIDSerializer
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.BigDecimalSerializer
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import java.math.BigDecimal
import java.util.*

@Serializable
class SplitNotificationModel(
    @Serializable(with = UUIDSerializer::class)
    var Id: UUID = emptyGuid(),
    @Serializable(with = BigDecimalSerializer::class)
    var Amount: BigDecimal? = null,
    var Project: Project? = null,
    var Category: Category? = null,
    var Memo: String? = null
)
