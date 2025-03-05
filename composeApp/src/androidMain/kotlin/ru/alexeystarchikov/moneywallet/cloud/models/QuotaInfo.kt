package ru.alexeystarchikov.moneywallet.cloud.models

data class QuotaInfo(
    val total: Long,
    val used: Long
) {
    val remaining: Long = total - used
}
