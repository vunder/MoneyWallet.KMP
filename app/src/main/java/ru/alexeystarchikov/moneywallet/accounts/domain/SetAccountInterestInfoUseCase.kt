package ru.alexeystarchikov.moneywallet.accounts.domain

import com.benasher44.uuid.Uuid


interface SetAccountInterestInfoUseCase {
    operator fun invoke(accountId: Uuid, day: Int, hour: Int, minute: Int): Boolean
}