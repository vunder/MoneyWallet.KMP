package ru.alexeystarchikov.moneywallet.services.notifications.models

import android.os.Parcelable
import kotlinx.android.parcel.Parcelize
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import java.math.BigDecimal

@Parcelize
class SplitNotificationModel(
        var Id: Int = 0,
        var Amount: BigDecimal? = null,
        var Project: Project? = null,
        var Category: Category? = null,
        var Memo: String? = null
) : Parcelable
