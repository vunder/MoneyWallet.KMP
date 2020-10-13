package ru.alexeystarchikov.moneywallet.data.source.availability

import android.app.Application
import com.google.android.gms.common.ConnectionResult.*
import com.google.android.gms.common.GoogleApiAvailability
import io.reactivex.rxjava3.core.Maybe
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment.GoogleMobileServices

class GoogleServicesAvailabilityDataSource(
        private val app: Application
) : MobileServicesAvailabilityDataSource {

    /**
     * [GoogleApiAvailability doc](https://developers.google.com/android/reference/com/google/android/gms/common/GoogleApiAvailability)
     */
    override fun getState(): Maybe<MobileServiceEnvironment> = Maybe
            .fromCallable {
                @Suppress("MoveVariableDeclarationIntoWhen")
                val connectionResult = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(app.applicationContext)
                when (connectionResult) {
                    SUCCESS -> GoogleMobileServices(false)
                    SERVICE_UPDATING,
                    SERVICE_VERSION_UPDATE_REQUIRED -> GoogleMobileServices(true)
                    else -> null
                }
            }
}
