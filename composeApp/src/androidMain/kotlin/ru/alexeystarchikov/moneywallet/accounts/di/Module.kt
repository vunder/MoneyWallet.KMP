package ru.alexeystarchikov.moneywallet.accounts.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.accounts.application.CalculateInterestUseCaseImpl
import ru.alexeystarchikov.moneywallet.accounts.application.DateFormatUseCaseImpl
import ru.alexeystarchikov.moneywallet.accounts.application.GetAccountInterestInfoUseCaseImpl
import ru.alexeystarchikov.moneywallet.accounts.application.SetAccountInterestInfoUseCaseImpl
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.SetAccountInterestInfoUseCase
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
val accountsModule = module {
    singleOf(::DateFormatUseCaseImpl).bind<DateFormatUseCase>()
    factoryOf(::GetAccountInterestInfoUseCaseImpl).bind<GetAccountInterestInfoUseCase>()
    factoryOf(::SetAccountInterestInfoUseCaseImpl).bind<SetAccountInterestInfoUseCase>()
    factoryOf(::CalculateInterestUseCaseImpl).bind<CalculateInterestUseCase>()
}