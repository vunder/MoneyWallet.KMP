package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlin.uuid.Uuid

interface SetAccountInterestInfoUseCase {
    suspend operator fun invoke(accountId: Uuid, day: Int, hour: Int, minute: Int): Boolean
}