package ru.alexeystarchikov.moneywallet.map.google

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.map.GeoMapFactory
import ru.alexeystarchikov.moneywallet.map.MapFragment
import ru.alexeystarchikov.moneywallet.map.OnGeoMapReadyCallback
import ru.alexeystarchikov.moneywallet.map.huawei.HuaweiMapFragment

class GoogleMapFragment : Fragment(),
        OnMapReadyCallback {

    private lateinit var mapView: MapView
    private var callback: OnGeoMapReadyCallback? = null

    override fun onAttach(context: Context) {
        super.onAttach(context)
        callback = parentFragment as? OnGeoMapReadyCallback
    }

    override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_google_map, container, false).apply {
        mapView = findViewById(R.id.mv_map)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mapView.onCreate(savedInstanceState)
        mapView.getMapAsync(this)
    }

    override fun onStart() {
        super.onStart()
        mapView.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()
        mapView.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView.onDestroy()
    }

    override fun onDetach() {
        super.onDetach()
        callback = null
    }

    //region OnMapReadyCallback
    override fun onMapReady(googleMap: GoogleMap?) {
        if (googleMap != null) {
            val lat = arguments?.getDouble(MapFragment.ARG_LATITUDE)
            val lon = arguments?.getDouble(MapFragment.ARG_LONGITUDE)
            if (lat != null && lon != null) {
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), MapFragment.ZOOM_LEVEL))
            }
            val geoMap = GeoMapFactory().create(googleMap)
            callback?.onMapReady(geoMap)
        }
    }
    //endregion

    companion object {

        fun newInstance(latitude: Double? = null, longitude: Double? = null): GoogleMapFragment {
            val args = Bundle()
            if (latitude != null && longitude != null) {
                args.putDouble(MapFragment.ARG_LATITUDE, latitude)
                args.putDouble(MapFragment.ARG_LONGITUDE, longitude)
            }
            return GoogleMapFragment().apply {
                arguments = args
            }
        }
    }
}
