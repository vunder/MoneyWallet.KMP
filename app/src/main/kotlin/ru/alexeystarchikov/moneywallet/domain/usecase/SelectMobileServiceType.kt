package ru.alexeystarchikov.moneywallet.domain.usecase

import io.reactivex.rxjava3.core.Maybe
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment.GoogleMobileServices
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment.HuaweiMobileServices
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.repository.MobileServicesRepository
import javax.inject.Inject

class SelectMobileServiceType @Inject internal constructor(
    private val mobileServicesRepository: MobileServicesRepository
) {

    operator fun invoke(case: Case): Maybe<MobileServiceType> = mobileServicesRepository
        .getAvailableServices()
        .map { excludeEnvironmentsByCase(case, it) }
        .flatMapMaybe { selectEnvironment(it) }
        .map { it.mobileServiceType }

    private fun excludeEnvironmentsByCase(
        case: Case,
        envs: Set<MobileServiceEnvironment>
    ): Iterable<MobileServiceEnvironment> = when (case) {
        Case.Push, Case.Map, Case.Location -> envs
        Case.Security, Case.Store -> envs.filter { !it.isUpdateRequired }
    }

    private fun selectEnvironment(
        envs: Iterable<MobileServiceEnvironment>
    ): Maybe<MobileServiceEnvironment> = Maybe
        .fromCallable {
            // emuiApiLevel >= 21 - EMUI >= 10
            envs.firstOrNull { it is HuaweiMobileServices && it.emuiApiLevel != null /*&& it.emuiApiLevel >= 21*/ && it.installedFromAppGallery == true }
                ?: envs.firstOrNull { it is GoogleMobileServices && it.installedFromGooglePlay == true }
                ?: envs.firstOrNull { it is HuaweiMobileServices && it.emuiApiLevel != null && it.emuiApiLevel >= 20 }
                ?: envs.firstOrNull { it is GoogleMobileServices }
                ?: envs.firstOrNull { it is HuaweiMobileServices }
        }

    enum class Case {
        Push, Map, Location, Store, Security
    }
}
