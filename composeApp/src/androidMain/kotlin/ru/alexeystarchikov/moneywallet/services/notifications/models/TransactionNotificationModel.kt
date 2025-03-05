package ru.alexeystarchikov.moneywallet.services.notifications.models

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.BigDecimalSerializer
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.TransactionImage
import ru.alexeystarchikov.moneywallet.models.TransactionLocation
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Serializable
data class TransactionNotificationModel(
    @Serializable(with = UuidSerializer::class)
    var Id: Uuid = emptyGuid(),
    var Receiver: Receiver? = null,
    var Date: LocalDateTime? = null,
    var Account: Account? = null,
    @Serializable(with = BigDecimalSerializer::class)
    var Amount: BigDecimal? = null,
    var Category: Category? = null,
    var Project: Project? = null,
    var Confirmed: Boolean = false,
    var Number: String? = null,
    var Memo: String? = null,
    var Contact: String? = null,
    var Location: TransactionLocation? = null,
    var Splits: MutableList<SplitNotificationModel>? = null,
    var Images: MutableList<TransactionImage>? = null,
    var Tags: List<String>? = null
)
