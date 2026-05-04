package ru.alexeystarchikov.moneywallet

import android.content.Context
import androidx.startup.Initializer
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.application.AppReviewLauncherImpl
import ru.alexeystarchikov.moneywallet.di.androidModule
import ru.alexeystarchikov.moneywallet.di.getFlavorModule
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.ApplicationUpdateChecker
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher

class AndroidAppInitializer : Initializer<AndroidApp> {
    override fun create(p0: Context): AndroidApp {
        setStoreFlavor(BuildConfig.FLAVOR)
        getFlavorModule = {
            module {
                factoryOf(::AppReviewLauncherImpl).bind<AppReviewLauncher>()
                singleOf(::ApplicationUpdateChecker).bind<AppUpdateCheck>()
                factoryOf(::StoreCheck).bind<AppStoreCheck>()
                includes(androidModule)
            }
        }
        getActivityClass = { MainActivity::class.java }
        return p0 as AndroidApp
    }

    override fun dependencies(): List<Class<out Initializer<*>?>?> {
        return emptyList()
    }
}
