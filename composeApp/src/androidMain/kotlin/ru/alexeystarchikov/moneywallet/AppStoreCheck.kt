package ru.alexeystarchikov.moneywallet

import android.content.Context

interface AppStoreCheck {
    fun checkCurrentStore(context: Context): Boolean
}
