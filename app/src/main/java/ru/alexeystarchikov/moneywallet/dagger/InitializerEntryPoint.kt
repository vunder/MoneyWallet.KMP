package ru.alexeystarchikov.moneywallet.dagger

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import ru.alexeystarchikov.moneywallet.dagger.initializers.DatabaseInitializer

@EntryPoint
@InstallIn(SingletonComponent::class) //<-- installing in the ApplicationComponent !!
interface InitializerEntryPoint {
    fun inject(initializer: DatabaseInitializer)

    companion object {
        //a helper method to resolve the InitializerEntryPoint from the context
        fun resolve(context: Context): InitializerEntryPoint {
            val appContext = context.applicationContext ?: throw IllegalStateException()
            return EntryPointAccessors.fromApplication(
                appContext,
                InitializerEntryPoint::class.java
            )
        }
    }
}