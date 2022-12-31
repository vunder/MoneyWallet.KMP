package ru.alexeystarchikov.moneywallet.dagger.modules

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@InstallIn(SingletonComponent::class)
@Module(includes = [ViewModelModule::class])
interface AppModule {
    //class AppModule(private val mApplication: Application) {
//    @Provides
//    @Singleton
//    fun provideApplication(): Application {
//        return mApplication
//    }
//    @Provides
//    @Singleton
//    fun provideApplication(application: Application): Application = application
}
