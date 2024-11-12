package ru.alexeystarchikov.moneywallet.transaction_edit.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ReceiptInfoServiceFactoryImpl
import ru.alexeystarchikov.moneywallet.transaction_edit.application.SplitDataModelFactoryImpl
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory

val transactionEditModule = module {
    singleOf(::SplitDataModelFactoryImpl).bind<SplitDataModelFactory>()
    singleOf(::ReceiptInfoServiceFactoryImpl).bind<ReceiptInfoServiceFactory>()
}

@Module
@InstallIn(ViewModelComponent::class)
class TransactionEditModule {
    @Provides
    @ViewModelScoped
    fun provideSplitDataModelFactory(
        database: MoneyWalletDatabase,
        categoryUiModelFactory: CategoryUiModelFactory
    ): SplitDataModelFactory = SplitDataModelFactoryImpl(database, categoryUiModelFactory)

    @Provides
    @ViewModelScoped
    fun provideReceiptInfoServiceFactory(): ReceiptInfoServiceFactory =
        ReceiptInfoServiceFactoryImpl()
}