package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.coroutines.flow.Flow

interface AppRate {
    suspend fun monitor()
    suspend fun shouldShowRateDialog(): Boolean

    /** Whether to show the dialog: the answer for the current state first, then after every change. */
    val shouldShowRateDialogFlow: Flow<Boolean>
}