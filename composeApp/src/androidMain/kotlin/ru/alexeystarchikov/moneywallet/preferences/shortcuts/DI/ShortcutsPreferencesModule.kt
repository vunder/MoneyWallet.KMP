package ru.alexeystarchikov.moneywallet.preferences.shortcuts.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsProviderImpl
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider

val shortcutsPreferencesModule = module {
    singleOf(::ShortcutsProviderImpl).bind<ShortcutsProvider>()
}