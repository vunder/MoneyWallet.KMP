package ru.alexeystarchikov.moneywallet.domain

import android.content.Intent

interface AndroidSubscriptionHelper : SubscriptionHelper {
    fun onActivityResult(requestCode: Int, data: Intent?)
    fun onNewIntent(intent: Intent?)
}