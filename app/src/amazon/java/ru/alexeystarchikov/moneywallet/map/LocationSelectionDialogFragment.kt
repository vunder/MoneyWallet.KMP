package ru.alexeystarchikov.moneywallet.map

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import com.amazon.geo.mapsv2.AmazonMap
import com.amazon.geo.mapsv2.CameraUpdateFactory
import com.amazon.geo.mapsv2.MapFragment
import ru.alexeystarchikov.moneywallet.databinding.DialogLocationSelectionBinding
import com.amazon.geo.mapsv2.util.AmazonMapsRuntimeUtil
import com.amazon.geo.mapsv2.util.ConnectionResult
import com.amazon.geo.mapsv2.OnMapReadyCallback
import com.amazon.geo.mapsv2.model.LatLng
import com.amazon.geo.mapsv2.model.Marker
import com.amazon.geo.mapsv2.model.MarkerOptions

class LocationSelectionDialogFragment : LocationSelectionDialogFragmentBase(), OnMapReadyCallback {
    private var _binding: DialogLocationSelectionBinding? = null
    private val binding get() = _binding!!
    private lateinit var mapFragment: MapFragment
    private var aMap: AmazonMap? = null
    private var hMarker: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = DialogLocationSelectionBinding.inflate(LayoutInflater.from(context))
    }

    override fun bindingView(): View = binding.root

    override fun setupDialog(bundle: Bundle?) {
        super.setupDialog(bundle)

//        mapFragment = MapFragment.newInstance()
//        mapFragment = fragmentManager!!.findFragmentById(R.id.map_fragment) as MapFragment
//        fragmentManager!!.beginTransaction()
//            .add(R.id.fragment_container, mapFragment, "aaaa").commit()
    }

    override fun moveCameraTo(lat: Double, lon: Double) {
        val gLatLng = LatLng(lat, lon)
        aMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(gLatLng, ZOOM_LEVEL))
    }

    override fun onMapReady(map: AmazonMap) {
        aMap = map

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
                hMarker = aMap?.addMarker(MarkerOptions().position(it))
            } else {
                hMarker?.position = it
                hMarker?.alpha = 1f
            }
            setLocation(it.latitude, it.longitude)
        }
    }

    override fun onStart() {
        super.onStart()

//        _binding?.hMap?.onStart()
    }

    override fun onResume() {
        super.onResume()

        val resultCode = AmazonMapsRuntimeUtil.isAmazonMapsRuntimeAvailable(requireContext())
        val mapsRuntimeAvailable = resultCode == ConnectionResult.SUCCESS

        if (!mapsRuntimeAvailable) {
            AmazonMapsRuntimeUtil.getErrorDialog(resultCode, requireActivity(), 0).show()
        } else {
//            mapFragment.getMapAsync(this)
        }
//        _binding?.hMap?.onResume()
    }

    override fun onLowMemory() {
        super.onLowMemory()

//        _binding?.hMap?.onLowMemory()
    }

    override fun onPause() {
        super.onPause()

//        _binding?.hMap?.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

//        _binding?.hMap?.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()

//        _binding?.hMap?.onStop()
    }

    override fun onDestroyView() {
        super.onDestroyView()

        aMap = null
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()

//        _binding?.hMap?.onDestroy()
    }
}
