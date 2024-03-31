package ru.alexeystarchikov.moneywallet.dagger.modules

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import ru.alexeystarchikov.moneywallet.application.DatabasePreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.SharedDataPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SharedDataPreferenceAccessor

@Module
@InstallIn(ViewModelComponent::class)
class ViewModelScopedModule {
    @Provides
    @ViewModelScoped
    fun provideSharedDataPreferenceAccessor(@ApplicationContext context: Context): SharedDataPreferenceAccessor =
        SharedDataPreferenceAccessorImpl(context)

    @Provides
    @ViewModelScoped
    fun provideDatabasePreferenceAccessor(@ApplicationContext context: Context): DatabasePreferenceAccessor =
        DatabasePreferenceAccessorImpl(context)
}
