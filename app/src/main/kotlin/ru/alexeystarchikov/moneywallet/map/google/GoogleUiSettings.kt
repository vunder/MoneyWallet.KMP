package ru.alexeystarchikov.moneywallet.map.google

import com.google.android.gms.maps.UiSettings
import ru.alexeystarchikov.moneywallet.map.UiSettingsWrapper

class GoogleUiSettings(
        private val uiSettings: UiSettings
) : UiSettingsWrapper {

    override var isZoomControlsEnabled: Boolean
        get() = uiSettings.isZoomControlsEnabled
        set(value) {
            uiSettings.isZoomControlsEnabled = value
        }

    override var isMyLocationEnabled: Boolean
        get() = uiSettings.isMyLocationButtonEnabled
        set(value) {
            uiSettings.isMyLocationButtonEnabled = value
        }
}
