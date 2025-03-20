package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutViewModel

expect val platformModule: Module

val sharedModule = module {
    viewModelOf(::AppAboutViewModel)
}