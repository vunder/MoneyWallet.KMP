package ru.alexeystarchikov.moneywallet.data.source.availability

//import android.app.Application
//import android.content.Context
//import com.google.android.gms.common.ConnectionResult.*
//import com.google.android.gms.common.GoogleApiAvailability
//import io.reactivex.rxjava3.core.Maybe
//import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment
//import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment.GoogleMobileServices

//class GoogleServicesAvailabilityDataSource(
//        private val app: Application
//) : MobileServicesAvailabilityDataSource {
//
//    /**
//     * [GoogleApiAvailability doc](https://developers.google.com/android/reference/com/google/android/gms/common/GoogleApiAvailability)
//     */
//    override fun getState(): Maybe<MobileServiceEnvironment> = Maybe
//            .fromCallable {
//                @Suppress("MoveVariableDeclarationIntoWhen")
//                val connectionResult = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(app.applicationContext)
//                when (connectionResult) {
//                    SUCCESS -> GoogleMobileServices(false, isInstalledFromGooglePlay(app.applicationContext))
//                    SERVICE_UPDATING,
//                    SERVICE_VERSION_UPDATE_REQUIRED -> GoogleMobileServices(true, isInstalledFromGooglePlay(app.applicationContext))
//                    else -> null
//                }
//            }
//
//    private fun isInstalledFromGooglePlay(context: Context): Boolean {
//        // The package name of the app that has installed your app
////        val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
////            context.packageManager.getInstallSourceInfo(context.packageName).initiatingPackageName
////        else
////            context.packageManager.getInstallerPackageName(context.packageName)
//        return when (context.packageManager.getInstallerPackageName(context.packageName)) {
//            // Installed from Play Store
//            "com.google.android.feedback", "com.android.vending" -> true
//            // Pre-installed on non-Huawei device
//            //"com.android.vending" -> android.os.Build.MANUFACTURER != "HUAWEI"
//            else -> false
//        }
//    }
//}
