package ru.alexeystarchikov.moneywallet.accounts.domain

import java.util.UUID

interface GetAccountInterestInfoUseCase {
    operator fun invoke(accountId: UUID): Triple<Int?, Int?, Int?>
}