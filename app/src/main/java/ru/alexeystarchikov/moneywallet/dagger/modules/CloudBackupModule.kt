package ru.alexeystarchikov.moneywallet.dagger.modules

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GenericALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.MSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.YALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import javax.inject.Named
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
class CloudBackupModule {
    @Provides
    @Singleton
    @Named("OneDriveStorage")
    fun provideSyncAuthWrapper(): AuthLayerWrapper =
        MSALWrapperImpl(
            "SyncMSALWrapper",
            arrayOf(
                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
            )
        )

    @Provides
    @Singleton
    @Named("YandexDiskStorage")
    fun provideYALWrapper(): AuthLayerWrapper =
        YALWrapperImpl(
            arrayOf(
                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
            )
        )

    @Provides
    @Singleton
    @Named("GenericCloudStorage")
    fun provideGenericSyncAuthWrapper(
        preferenceAccessor: PreferenceAccessor,
        @Named("Sync")
        msal: AuthLayerWrapper,
        @Named("YSync")
        yal: AuthLayerWrapper
    ): AuthLayerWrapper =
        GenericALWrapperImpl(preferenceAccessor, msal, yal)
}
