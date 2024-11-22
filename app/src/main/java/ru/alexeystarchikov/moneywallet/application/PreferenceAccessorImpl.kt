package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import java.util.Locale

class PreferenceAccessorImpl : PreferenceAccessor {

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"
}
