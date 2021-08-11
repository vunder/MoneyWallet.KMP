package ru.alexeystarchikov.moneywallet.data.source.availability

//import android.app.Application
//import android.content.Context
//import com.huawei.hms.api.ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED
//import com.huawei.hms.api.ConnectionResult.SUCCESS
//import com.huawei.hms.api.HuaweiApiAvailability
//import com.huawei.hms.common.ResolvableApiException
//import io.reactivex.rxjava3.core.Maybe
//import io.reactivex.rxjava3.core.Single
//import ru.alexeystarchikov.moneywallet.dagger.App
//import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment
//import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment.HuaweiMobileServices

//class HuaweiServicesAvailabilityDataSource(
//        private val app: Application,
//        private val emuiDataSource: EmuiDataSource
//) : MobileServicesAvailabilityDataSource {
//
//    /**
//     * [HuaweiApiAvailability doc](https://developer.huawei.com/consumer/en/doc/development/HMS-References/huaweiapiavailability)
//     */
//    override fun getState(): Maybe<MobileServiceEnvironment> = Maybe
//            .fromCallable<Boolean> {
//                try {
//                    when (HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(app.applicationContext)) {
//                        SUCCESS -> false
//                        SERVICE_VERSION_UPDATE_REQUIRED -> true
//                        else -> null
//                    }
//                } catch (error: ResolvableApiException) {
//                    error.startResolutionForResult((app as App).activity, 443)
//                    null
//                } catch (ignored: Exception) {
//                    null
//                }
//            }
//            .flatMapSingle { appendEmuiApiLevel(it) }
//
//    private fun appendEmuiApiLevel(
//            isUpdateRequired: Boolean
//    ): Single<HuaweiMobileServices> = emuiDataSource
//            .getEmuiApiLevel()
//            .map { HuaweiMobileServices(isUpdateRequired, it, isInstalledFromAppGallery(app.applicationContext)) }
//            .defaultIfEmpty(HuaweiMobileServices(isUpdateRequired, null, isInstalledFromAppGallery(app.applicationContext)))
//
//    private fun isInstalledFromAppGallery(context: Context): Boolean {
//        // The package name of the app that has installed your app
////        val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
////            context.packageManager.getInstallSourceInfo(context.packageName).initiatingPackageName
////        else
////            context.packageManager.getInstallerPackageName(context.packageName)
//        return when (context.packageManager.getInstallerPackageName(context.packageName)) {
//            // Installed from AppGallegy
//            "com.huawei.appmarket" -> true
//            // Pre-installed on Huawei device
//            //"com.android.vending" -> android.os.Build.MANUFACTURER == "HUAWEI"
//            else -> false
//        }
//    }
//}
