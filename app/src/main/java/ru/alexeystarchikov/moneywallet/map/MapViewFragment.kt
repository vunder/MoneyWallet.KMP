package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding

@AndroidEntryPoint
class MapViewFragment : FragmentBase(), OnMapReadyCallback {
    private var gMap: GoogleMap? = null
    private val mViewModel: MapViewModel by activityViewModels()

    private var _binding: FragmentMapviewBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapviewBinding.inflate(inflater, container, false)
        binding.gMap.onCreate(savedInstanceState)
        binding.gMap.getMapAsync(this)
        return binding.root
    }

    override fun onMapReady(map: GoogleMap) {
        gMap = map
        map.uiSettings.isZoomControlsEnabled = true
        map.uiSettings.isMyLocationButtonEnabled = true
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
            map.isMyLocationEnabled = true

        val gLatLng = LatLng(50.053415364048966, 14.431938417255878)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(gLatLng, 17f))

        map.setOnCameraIdleListener {
            lifecycleScope.launch {
                val bounds = map.projection.visibleRegion.latLngBounds
                mViewModel.get(
                    bounds.northeast.latitude,
                    bounds.northeast.longitude,
                    bounds.southwest.latitude,
                    bounds.southwest.longitude
                ).collect { transactions ->
                    map.clear()
                    transactions.forEach {
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(it.location.latitude, it.location.longitude))
                                .title("${it.transaction.date}: ${it.transaction.amount}")
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun newInstance(): MapViewFragment =
            MapViewFragment().apply {
                arguments = Bundle()
            }
    }
}