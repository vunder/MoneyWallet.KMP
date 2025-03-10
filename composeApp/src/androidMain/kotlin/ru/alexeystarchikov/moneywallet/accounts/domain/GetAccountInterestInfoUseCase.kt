package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlin.uuid.Uuid

interface GetAccountInterestInfoUseCase {
    operator fun invoke(accountId: Uuid): Triple<Int?, Int?, Int?>
}