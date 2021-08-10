package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity

interface AppUpdateCheck {
    suspend fun checkForUpdate(activity: Activity)
}
