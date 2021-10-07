package ru.alexeystarchikov.moneywallet.services.notifications.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.*
import java.math.BigDecimal
import java.util.*

@Parcelize
data class TransactionNotificationModel(
        var Id: UUID = emptyGuid(),
        var Receiver: Receiver? = null,
        var Date: Date? = null,
        var Account: Account? = null,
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
) : Parcelable
