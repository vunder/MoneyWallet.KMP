package ru.alexeystarchikov.moneywallet.transaction_edit.di

import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ReceiptInfoServiceFactoryImpl
import ru.alexeystarchikov.moneywallet.transaction_edit.application.SplitDataModelFactoryImpl
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory

val transactionEditModule = module {
    factoryOf(::SplitDataModelFactoryImpl).bind<SplitDataModelFactory>()
    factoryOf(::ReceiptInfoServiceFactoryImpl).bind<ReceiptInfoServiceFactory>()
}