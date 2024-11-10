package ru.alexeystarchikov.moneywallet.accounts.domain

import com.benasher44.uuid.Uuid


interface GetAccountInterestInfoUseCase {
    operator fun invoke(accountId: Uuid): Triple<Int?, Int?, Int?>
}