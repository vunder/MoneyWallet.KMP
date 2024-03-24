package ru.alexeystarchikov.moneywallet.dagger.modules

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import ru.alexeystarchikov.moneywallet.application.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.ApplicationPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.SharedDataPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SharedDataPreferenceAccessor
import javax.inject.Singleton

@Module
@InstallIn(ViewModelComponent::class)
class ViewModelScopedModule {
    @Provides
    @ViewModelScoped
    fun provideApplicationPreferenceAccessor(@ApplicationContext context: Context): ApplicationPreferenceAccessor =
        ApplicationPreferenceAccessorImpl(context)

    @Provides
    @ViewModelScoped
    fun provideSharedDataPreferenceAccessor(@ApplicationContext context: Context): SharedDataPreferenceAccessor =
        SharedDataPreferenceAccessorImpl(context)
}
