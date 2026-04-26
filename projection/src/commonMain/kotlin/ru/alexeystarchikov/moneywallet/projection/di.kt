package ru.alexeystarchikov.moneywallet.projection

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.projection.application.AccountProjectionViewModel
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel

val projectionModule = module {
    viewModelOf(::ProjectionViewModel)
}

val accountProjectionModule = module {
    viewModelOf(::AccountProjectionViewModel)
}
