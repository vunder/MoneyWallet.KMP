package ru.alexeystarchikov.moneywallet.map

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import com.huawei.hms.maps.CameraUpdateFactory
import com.huawei.hms.maps.HuaweiMap
import com.huawei.hms.maps.MapsInitializer
import com.huawei.hms.maps.OnMapReadyCallback
import com.huawei.hms.maps.model.LatLng
import com.huawei.hms.maps.model.Marker
import com.huawei.hms.maps.model.MarkerOptions
import ru.alexeystarchikov.moneywallet.databinding.DialogLocationSelectionBinding

class LocationSelectionDialogFragment : LocationSelectionDialogFragmentBase(), OnMapReadyCallback {
    private var _binding: DialogLocationSelectionBinding? = null
    private val binding get() = _binding!!
    private var hMap: HuaweiMap? = null
    private var hMarker: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = DialogLocationSelectionBinding.inflate(LayoutInflater.from(context))
    }

    override fun bindingView(): View = binding.root

    override fun setupDialog(bundle: Bundle?) {
        MapsInitializer.initialize(requireContext())
        super.setupDialog(bundle)

        binding.hMap.onCreate(bundle?.getBundle("MapViewBundleKey"))
        binding.hMap.getMapAsync(this)
    }

    override fun moveCameraTo(lat: Double, lon: Double) {
        val gLatLng = LatLng(lat, lon)
        hMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(gLatLng, ZOOM_LEVEL))
    }

    override fun onMapReady(map: HuaweiMap) {
        hMap = map

        map.uiSettings.isZoomControlsEnabled = true
        map.uiSettings.isMyLocationButtonEnabled = true
        map.isMyLocationEnabled = true

        when {
            mLatitude != null && mLongitude != null -> {
                moveCameraTo(mLatitude!!, mLongitude!!)
                val hLatLng = LatLng(mLatitude!!, mLongitude!!)
                val alpha = if (arguments?.getBoolean(ARG_TEMP) != false) 0.6f else 1f
                hMarker = map.addMarker(MarkerOptions().position(hLatLng).alpha(alpha))
            }
            currentLocation != null -> {
                moveCameraTo(currentLocation!!.latitude, currentLocation!!.longitude)
            }
            else -> {
                needMoveCamera = true
            }
        }

        map.setOnMapClickListener {
            if (hMarker == null) {
                hMarker = hMap?.addMarker(MarkerOptions().position(it))
            } else {
                hMarker?.position = it
                hMarker?.alpha = 1f
            }
            setLocation(it.latitude, it.longitude)
        }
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
}
