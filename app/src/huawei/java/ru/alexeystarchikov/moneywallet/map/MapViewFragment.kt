package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import com.huawei.hms.maps.CameraUpdateFactory
import com.huawei.hms.maps.HuaweiMap
import com.huawei.hms.maps.OnMapReadyCallback
import com.huawei.hms.maps.model.LatLng
import com.huawei.hms.maps.model.MarkerOptions
import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding
import ru.alexeystarchikov.moneywallet.helpers.asString

class MapViewFragment : MapViewFragmentBase(), OnMapReadyCallback {
    private var hMap: HuaweiMap? = null

    private var _binding: FragmentMapviewBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapviewBinding.inflate(inflater, container, false)
        binding.hMap.onCreate(savedInstanceState?.getBundle("MapViewBundleKey"))
        binding.hMap.getMapAsync(this)
        return binding.root
    }

    override fun onStart() {
        super.onStart()

        _binding?.hMap?.onStart()
    }

    override fun onResume() {
        super.onResume()

        _binding?.hMap?.onResume()
    }

    override fun onLowMemory() {
        super.onLowMemory()

        _binding?.hMap?.onLowMemory()
    }

    override fun onPause() {
        super.onPause()

        _binding?.hMap?.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        _binding?.hMap?.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()

        _binding?.hMap?.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()

        _binding?.hMap?.onDestroy()
        hMap = null
        _binding = null
    }

    override fun doMoveMapCamera(lat: Double, lon: Double) {
        hMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 17f))
    }

    override fun onMapReady(map: HuaweiMap?) {
        hMap = map
        map?.uiSettings?.isZoomControlsEnabled = true
        map?.uiSettings?.isMyLocationButtonEnabled = true
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            map?.isMyLocationEnabled = true
        }

        map?.setOnCameraIdleListener {
            val bounds = map.projection.visibleRegion.latLngBounds
            mViewModel.setBounds(
                GeoBounds(
                    bounds.southwest.latitude, bounds.southwest.longitude,
                    bounds.northeast.latitude, bounds.northeast.longitude
                )
            )
        }

        observeMapData()
    }

    override fun onMapModeChanged(mode: MapMode) {
        hMap?.clear()
        hMap?.setMarkersClustering(mode == MapMode.Markers)
    }

    override fun drawMarkers(points: List<Pair<GeoPos, TransactionInfo>>) {
        points.forEach {
            hMap?.addMarker(
                MarkerOptions()
                    .position(LatLng(it.first.lat, it.first.lon))
                    .clusterable(true)
                    .title(
                        "${mFormatter?.format(it.second.transaction.date)}: ${
                            it.second.currency.amountToText(
                                it.second.transaction.amount
                            )
                        }"
                    )
                    .snippet(it.second.transaction.id.asString())
            )
        }
    }

    override fun drawHeatmap(points: List<Pair<GeoPos, TransactionInfo>>) {

//        TODO("Not yet implemented")
    }

    companion object {
        fun newInstance(): MapViewFragment =
            MapViewFragment().apply {
                arguments = Bundle()
            }
    }
}
