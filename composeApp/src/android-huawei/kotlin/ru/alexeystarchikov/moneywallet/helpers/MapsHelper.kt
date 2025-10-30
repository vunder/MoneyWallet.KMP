package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import com.huawei.hms.maps.MapsInitializer

object MapsHelper {
    fun initialize(applicationContext: Context) {
        MapsInitializer.initialize(applicationContext)
    }
}
