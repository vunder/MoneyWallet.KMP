package ru.alexeystarchikov.moneywallet.reports.models

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType

@Serializable
data class ReportDescriptor(
    val type: ReportClassType,
    val config: String,
    val name: String,
    val description: String,
    val order: Int
)
