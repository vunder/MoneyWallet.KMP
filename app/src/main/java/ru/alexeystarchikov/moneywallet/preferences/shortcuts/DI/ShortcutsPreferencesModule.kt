package ru.alexeystarchikov.moneywallet.preferences.shortcuts.DI

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsProviderImpl
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider

@Module
@InstallIn(ViewModelComponent::class)
abstract class ShortcutsPreferencesModule {
    @Binds
    abstract fun provideShortcutsProvider(provider: ShortcutsProviderImpl): ShortcutsProvider
}
