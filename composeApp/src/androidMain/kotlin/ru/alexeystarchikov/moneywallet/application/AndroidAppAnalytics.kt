package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import sh.measure.android.Measure

class AndroidAppAnalytics : AppAnalytics {
    override fun trackScreen(name: String) =
        Measure.trackScreenView(name)
}