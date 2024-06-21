package ru.alexeystarchikov.moneywallet.preferences.synchronization.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationWorkerConfiguratorImpl
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SynchronizationWorkerConfigurator

@Module
@InstallIn(ViewModelComponent::class)
class SyncDIModule {
    @Provides
    @ViewModelScoped
    fun provideSynchronizationWorkerConfigurator(@ApplicationContext context: Context): SynchronizationWorkerConfigurator =
        SynchronizationWorkerConfiguratorImpl(context)
}