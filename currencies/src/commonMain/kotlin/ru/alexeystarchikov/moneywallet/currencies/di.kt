package ru.alexeystarchikov.moneywallet.currencies

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyInfoRepositoryImpl
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfoRepository

val currencyRepositoryModule = module {
    factoryOf(::CurrencyInfoRepositoryImpl).bind<CurrencyInfoRepository>()
}

internal val currenciesModule = module {
    includes(currencyRepositoryModule)
    viewModelOf(::CurrencyListViewModel)
    viewModelOf(::CurrencyViewModel)
}
