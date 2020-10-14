package ru.alexeystarchikov.moneywallet.map

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.MapViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.map.google.GoogleMapFragment
import ru.alexeystarchikov.moneywallet.map.huawei.HuaweiMapFragment

class MapFragment : Fragment(), OnGeoMapReadyCallback {
    override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_map, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ViewModelProvider(this)[MapViewModel::class.java].apply {
            mobileServiceType.observe(viewLifecycleOwner, { result ->
                val fragment = when (result.getOrNull()) {
                    MobileServiceType.Google -> GoogleMapFragment.newInstance()
                    MobileServiceType.Huawei -> HuaweiMapFragment.newInstance()
                    else -> NoServicesMapFragment.newInstance()
                }
                replaceFragment(fragment)
            })
        }
    }

    //region OnGeoMapReadyCallback
    override fun onMapReady(geoMap: GeoMap) {
        geoMap.uiSettings.isZoomControlsEnabled = true
    }
    //endregion

    private fun replaceFragment(fragment: Fragment): Boolean = childFragmentManager.run {
        val currentFragment = findFragmentById(R.id.content)
        if (currentFragment?.javaClass != fragment.javaClass) {
            beginTransaction()
                    .replace(R.id.fl_container, fragment)
                    .commit()
            true
        } else {
            false
        }
    }

    companion object {
        fun newInstance(): MapFragment = MapFragment()
    }
}
