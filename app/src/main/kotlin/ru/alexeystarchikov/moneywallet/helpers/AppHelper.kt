package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.Intent

class AppHelper {
    companion object {
        fun triggerRebirth(context: Context, cls: Class<*>?) {
            val i = Intent(context, cls)
            i.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(i)
        }
    }
}