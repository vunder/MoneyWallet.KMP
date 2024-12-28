package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid


@OptIn(ExperimentalUuidApi::class)
interface SetAccountInterestInfoUseCase {
    operator fun invoke(accountId: Uuid, day: Int, hour: Int, minute: Int): Boolean
}