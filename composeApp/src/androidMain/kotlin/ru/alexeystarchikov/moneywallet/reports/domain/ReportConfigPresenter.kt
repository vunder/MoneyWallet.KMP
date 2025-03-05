package ru.alexeystarchikov.moneywallet.reports.domain

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ReportConfigPresenter(
    val type: ReportClassType,
    val configName: String? = null
) : Parcelable
