package ru.alexeystarchikov.moneywallet.projection

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel

internal val projectionModule = module {
    viewModelOf(::ProjectionViewModel)
}
