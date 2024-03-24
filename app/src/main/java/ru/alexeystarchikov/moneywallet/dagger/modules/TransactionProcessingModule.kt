package ru.alexeystarchikov.moneywallet.dagger.modules

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import ru.alexeystarchikov.moneywallet.data.MemoProcessorImpl
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor

@Module
@InstallIn(ViewModelComponent::class)
abstract class TransactionProcessingModule {
    @Binds
    abstract fun providesMemoProcessor(processor: MemoProcessorImpl): MemoProcessor
}
