package ru.alexeystarchikov.moneywallet.Services.notifications.models

import android.os.Parcelable
import kotlinx.android.parcel.Parcelize

@Parcelize
data class TransactionNotification(
    var Transaction: TransactionNotificationModel? = null,
    var OtherTransaction: TransactionNotificationModel? = null,
    var FromSync: Boolean = false
) : Parcelable
