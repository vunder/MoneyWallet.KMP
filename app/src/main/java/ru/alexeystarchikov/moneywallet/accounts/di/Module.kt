package ru.alexeystarchikov.moneywallet.accounts.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import ru.alexeystarchikov.moneywallet.accounts.application.DateFormatUseCaseImpl
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase

@Module
@InstallIn(ViewModelComponent::class)
class Module {
    @Provides
//    @ViewModelScoped
    fun provideDateFormatUseCase(@ApplicationContext context: Context): DateFormatUseCase = DateFormatUseCaseImpl(context)
}
