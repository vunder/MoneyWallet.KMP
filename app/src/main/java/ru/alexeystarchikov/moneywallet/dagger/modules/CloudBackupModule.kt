package ru.alexeystarchikov.moneywallet.dagger.modules

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ServiceScoped
import dagger.hilt.android.scopes.ViewModelScoped
import dagger.hilt.components.SingletonComponent
import ru.alexeystarchikov.moneywallet.application.DatabasePreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactoryImpl
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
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
    @Named("OneDriveStorageAL")
    fun provideOneDriveAuthWrapper(): AuthLayerWrapper =
        MSALWrapperImpl(
            "OneDriveStorageALWrapper",
            arrayOf("files.readwrite")
        )

    @Provides
    @Singleton
    @Named("YandexDiskStorageAL")
    fun provideYandexAuthWrapper(@ApplicationContext applicationContext: Context): AuthLayerWrapper =
        YALWrapperImpl(emptyArray(), false, applicationContext)

    @Provides
    @Singleton
    @Named("GenericCloudStorageAuthenticator")
    fun provideGenericCloudStorageAuthWrapper(
        preferenceAccessor: DatabasePreferenceAccessor,
        @Named("OneDriveStorageAL")
        msal: AuthLayerWrapper,
        @Named("YandexDiskStorageAL")
        yal: AuthLayerWrapper
    ): AuthLayerWrapper =
        GenericCloudStorageALWrapperImpl(preferenceAccessor, msal, yal)

    @Provides
    @Singleton
    fun provideCloudStorageFactory(
        preferenceAccessor: DatabasePreferenceAccessor
    ): CloudStorageFactory =
        CloudStorageFactoryImpl(preferenceAccessor)

    @Provides
    @Singleton
    fun provideDatabasePreferenceAccessor(@ApplicationContext context: Context): DatabasePreferenceAccessor =
        DatabasePreferenceAccessorImpl(context)
}
