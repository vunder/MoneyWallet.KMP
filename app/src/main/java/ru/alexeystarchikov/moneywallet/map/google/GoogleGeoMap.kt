package ru.alexeystarchikov.moneywallet.map.google

import ru.alexeystarchikov.moneywallet.map.GeoMap
import ru.alexeystarchikov.moneywallet.map.UiSettingsWrapper

class GoogleGeoMap(
        private val googleUiSettings: GoogleUiSettings
) : GeoMap {
    override val uiSettings: UiSettingsWrapper
        get() = googleUiSettings
}
