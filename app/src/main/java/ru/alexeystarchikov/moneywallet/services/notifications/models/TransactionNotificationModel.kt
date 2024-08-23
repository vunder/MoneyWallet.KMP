package ru.alexeystarchikov.moneywallet.services.notifications.models

import com.mimetis.dotmim.sync.DateSerializer
import com.mimetis.dotmim.sync.UUIDSerializer
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.BigDecimalSerializer
import ru.alexeystarchikov.moneywallet.models.*
import java.math.BigDecimal
import java.util.*

@Serializable
data class TransactionNotificationModel(
        @Serializable(with = UUIDSerializer::class)
        var Id: UUID = emptyGuid(),
        var Receiver: Receiver? = null,
        @Serializable(with = DateSerializer::class)
        var Date: Date? = null,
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
