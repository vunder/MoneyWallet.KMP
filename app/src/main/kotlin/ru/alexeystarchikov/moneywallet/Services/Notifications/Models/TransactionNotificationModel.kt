package ru.alexeystarchikov.moneywallet.Services.Notifications.Models

import android.os.Parcelable
import kotlinx.android.parcel.Parcelize
import ru.alexeystarchikov.moneywallet.models.*
import java.math.BigDecimal
import java.util.*

@Parcelize
data class TransactionNotificationModel(
        var Id: Int = 0,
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
        var Tags: MutableList<String>? = null
) : Parcelable