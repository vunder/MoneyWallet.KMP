package ru.alexeystarchikov.moneywallet.data.source.availability

import android.app.Application
import com.huawei.hms.api.ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED
import com.huawei.hms.api.ConnectionResult.SUCCESS
import com.huawei.hms.api.HuaweiApiAvailability
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.Single
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment.HuaweiMobileServices

class HuaweiServicesAvailabilityDataSource(
        private val app: Application,
        private val emuiDataSource: EmuiDataSource
) : MobileServicesAvailabilityDataSource {

    /**
     * [HuaweiApiAvailability doc](https://developer.huawei.com/consumer/en/doc/development/HMS-References/huaweiapiavailability)
     */
    override fun getState(): Maybe<MobileServiceEnvironment> = Maybe
            .fromCallable<Boolean> {
                @Suppress("MoveVariableDeclarationIntoWhen")
                val connectionResult = HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(app.applicationContext)
                when (connectionResult) {
                    SUCCESS -> false
                    SERVICE_VERSION_UPDATE_REQUIRED -> true
                    else -> null
                }
            }
            .flatMapSingle { appendEmuiApiLevel(it) }

    private fun appendEmuiApiLevel(
            isUpdateRequired: Boolean
    ): Single<HuaweiMobileServices> = emuiDataSource
            .getEmuiApiLevel()
            .map { HuaweiMobileServices(isUpdateRequired, it) }
            .defaultIfEmpty(HuaweiMobileServices(isUpdateRequired, null))
}
