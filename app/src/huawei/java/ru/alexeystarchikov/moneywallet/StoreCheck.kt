package ru.alexeystarchikov.moneywallet

import android.annotation.SuppressLint
import android.content.Context
import com.huawei.hms.api.HuaweiApiAvailability
import ru.alexeystarchikov.moneywallet.core.helpers.EMUI_API
import ru.alexeystarchikov.moneywallet.core.helpers.UNKNOWN_API_LEVEL

class StoreCheck : AppStoreCheck {
    @SuppressLint("PrivateApi")
    override fun checkCurrentStore(context: Context): Boolean {
//        val clazz = Class.forName("android.os.SystemProperties")
//        val get = clazz.getMethod("getInt", String::class.java, Int::class.java)
//        val currentApiLevel = get.invoke(clazz, EMUI_API, UNKNOWN_API_LEVEL) as Int

        return BuildConfig.FLAVOR.lowercase() == "huawei"
                //&& currentApiLevel > 0
                && HuaweiApiAvailability.getInstance()
            .isHuaweiMobileServicesAvailable(context) == com.huawei.hms.api.ConnectionResult.SUCCESS
    }
}
