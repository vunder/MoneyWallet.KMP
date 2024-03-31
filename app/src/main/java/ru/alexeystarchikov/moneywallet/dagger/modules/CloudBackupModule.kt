package ru.alexeystarchikov.moneywallet.dagger.modules

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.data.service.MSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.YALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import javax.inject.Named

@InstallIn(ViewModelComponent::class)
@Module
class CloudBackupModule {
    @Provides
    @ViewModelScoped
    @Named("OneDriveStorageAL")
    fun provideOneDriveAuthWrapper(): AuthLayerWrapper =
        MSALWrapperImpl(
            "OneDriveStorageALWrapper",
            arrayOf("files.readwrite")
        )

    @Provides
    @ViewModelScoped
    @Named("YandexDiskStorageAL")
    fun provideYandexAuthWrapper(): AuthLayerWrapper =
        YALWrapperImpl(emptyArray())

    @Provides
    @ViewModelScoped
    @Named("GenericCloudStorage")
    fun provideGenericSyncAuthWrapper(
        preferenceAccessor: PreferenceAccessor,
        @Named("OneDriveStorageAL")
        msal: AuthLayerWrapper,
        @Named("YandexDiskStorageAL")
        yal: AuthLayerWrapper
    ): AuthLayerWrapper =
        GenericCloudStorageALWrapperImpl(preferenceAccessor, msal, yal)
}
