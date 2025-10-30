package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlin.uuid.Uuid

interface GetAccountInterestInfoUseCase {
    suspend operator fun invoke(accountId: Uuid): AccountInterestParameters
}