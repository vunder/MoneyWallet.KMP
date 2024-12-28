package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid


@OptIn(ExperimentalUuidApi::class)
interface GetAccountInterestInfoUseCase {
    operator fun invoke(accountId: Uuid): Triple<Int?, Int?, Int?>
}