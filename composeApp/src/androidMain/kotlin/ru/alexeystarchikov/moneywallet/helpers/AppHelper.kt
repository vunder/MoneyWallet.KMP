package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.Intent

object AppHelper {
    @JvmStatic
    fun triggerRebirth(context: Context, cls: Class<*>?) {
        val intent = Intent(context, cls).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        context.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }
}