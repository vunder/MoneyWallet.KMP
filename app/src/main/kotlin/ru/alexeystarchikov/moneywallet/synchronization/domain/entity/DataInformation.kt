package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
data class DataInformation(
        val account: Int,
        val budget: Int,
        val budgetAccount: Int,
        val budgetCategory: Int,
        val budgetProject: Int,
        val budgetReceiver: Int,
        val category: Int,
        val currency: Int,
        val currencyRate: Int,
        val historyScheduledSplit: Int,
        val historyScheduledTransaction: Int,
        val option: Int,
        val project: Int,
        val receiver: Int,
        val scheduledSplit: Int,
        val scheduledTransaction: Int,
        val split: Int,
        val tagTransaction: Int,
        val tags: Int,
        val transaction: Int,
        val transactionImage: Int,
        val transactionLocation: Int,
        val hasScope: Boolean
)
