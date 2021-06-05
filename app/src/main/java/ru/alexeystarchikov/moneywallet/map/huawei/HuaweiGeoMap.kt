package ru.alexeystarchikov.moneywallet.map.huawei

import ru.alexeystarchikov.moneywallet.map.GeoMap
import ru.alexeystarchikov.moneywallet.map.UiSettingsWrapper

class HuaweiGeoMap(
        private val huaweiUiSettings: HuaweiUiSettings
) : GeoMap {
    override val uiSettings: UiSettingsWrapper
        get() = huaweiUiSettings
}
