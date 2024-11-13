package ru.alexeystarchikov.moneywallet.services.notifications.models

import com.benasher44.uuid.Uuid
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.BigDecimalSerializer
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import java.math.BigDecimal

@Serializable
class SplitNotificationModel(
    @Serializable(with = UuidSerializer::class)
    val id: Uuid,
    @Serializable(with = BigDecimalSerializer::class)
    val amount: BigDecimal,
    val project: Project? = null,
    val category: Category? = null,
    val memo: String? = null
)
