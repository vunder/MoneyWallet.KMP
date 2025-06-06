package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.helpers.GooglePlaySubscriptionHelper
import ru.alexeystarchikov.moneywallet.domain.AndroidSubscriptionHelper

val androidModule = module {
    singleOf(::GooglePlaySubscriptionHelper).bind<AndroidSubscriptionHelper>()
}