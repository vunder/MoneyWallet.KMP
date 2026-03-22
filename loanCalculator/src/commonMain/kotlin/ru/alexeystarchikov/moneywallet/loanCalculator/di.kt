package ru.alexeystarchikov.moneywallet.loanCalculator

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel

internal val loanCalculatorModule = module {
    viewModelOf(::LoanCalculatorViewModel)
}
