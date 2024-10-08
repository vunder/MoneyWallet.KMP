package ru.alexeystarchikov.moneywallet.accounts.domain

import java.util.UUID

interface SetAccountInterestInfoUseCase {
    operator fun invoke(accountId: UUID, day: Int, hour: Int, minute: Int): Boolean
}