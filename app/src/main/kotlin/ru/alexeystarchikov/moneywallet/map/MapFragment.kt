package ru.alexeystarchikov.moneywallet.map

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.Dialogs.viewModels.MapViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.map.google.GoogleMapFragment
import ru.alexeystarchikov.moneywallet.map.huawei.HuaweiMapFragment
import javax.inject.Inject

class MapFragment : Fragment(), OnGeoMapReadyCallback {
    @Inject
    lateinit var viewModelFactory: ViewModelFactory

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_map, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ViewModelProvider(this, viewModelFactory)[MapViewModel::class.java].apply {
            mobileServiceType.observe(viewLifecycleOwner, { result ->
                val lat = arguments?.getDouble(ARG_LATITUDE)
                val lon = arguments?.getDouble(ARG_LONGITUDE)
                val fragment = when (result.getOrNull()) {
                    MobileServiceType.Google -> GoogleMapFragment.newInstance(lat, lon)
                    MobileServiceType.Huawei -> HuaweiMapFragment.newInstance(lat, lon)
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
        val currentFragment = findFragmentById(R.id.fl_container)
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
        val ARG_LATITUDE = MapFragment::class.java.name + ".LATITUDE"
        val ARG_LONGITUDE = MapFragment::class.java.name + ".LONGITUDE"
        const val ZOOM_LEVEL = 17f

        fun newInstance(latitude: Double? = null, longitude: Double? = null): MapFragment {
            val args = Bundle()
            if (latitude != null && longitude != null) {
                args.putDouble(ARG_LATITUDE, latitude)
                args.putDouble(ARG_LONGITUDE, longitude)
            }
            return MapFragment().apply {
                arguments = args
            }
        }
    }
}
