package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.core.app.ActivityCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import ru.alexeystarchikov.moneywallet.databinding.DialogLocationSelectionBinding

class LocationSelectionDialogFragment : LocationSelectionDialogFragmentBase(), OnMapReadyCallback {
    private var _binding: DialogLocationSelectionBinding? = null
    private val binding get() = _binding!!
    private var gMap: GoogleMap? = null
    private var gMarker: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = DialogLocationSelectionBinding.inflate(LayoutInflater.from(context))
    }

    override fun bindingView(): View = binding.root

    override fun setupDialog(bundle: Bundle?) {
        super.setupDialog(bundle)

        binding.gMap.onCreate(bundle)
        binding.gMap.getMapAsync(this)
    }

    override fun moveCameraTo(lat: Double, lon: Double) {
        val gLatLng = LatLng(lat, lon)
        gMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(gLatLng, ZOOM_LEVEL))
    }

    override fun onMapReady(map: GoogleMap) {
        gMap = map

        map.uiSettings.isZoomControlsEnabled = true
        map.uiSettings.isMyLocationButtonEnabled = true
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
            map.isMyLocationEnabled = true

        if (mLatitude != null && mLongitude != null) {
            moveCameraTo(mLatitude!!, mLongitude!!)
            val gLatLng = LatLng(mLatitude!!, mLongitude!!)
            val alpha = if (arguments?.getBoolean(ARG_TEMP) != false) 0.6f else 1f
            gMarker = map.addMarker(MarkerOptions().position(gLatLng).alpha(alpha))
        } else if (currentLocation != null) {
            moveCameraTo(currentLocation!!.latitude, currentLocation!!.longitude)
        } else {
            needMoveCamera = true
        }

        map.setOnMapClickListener {
            if (gMarker == null) {
                gMarker = gMap?.addMarker(MarkerOptions().position(it))
            } else {
                gMarker?.position = it
                gMarker?.alpha = 1f
            }
            mChanged = true
            mLatitude = it.latitude
            mLongitude = it.longitude
        }
    }

    override fun onStart() {
        super.onStart()

        _binding?.gMap?.onStart()
    }

    override fun onResume() {
        super.onResume()

        _binding?.gMap?.onResume()
    }

    override fun onLowMemory() {
        super.onLowMemory()

        _binding?.gMap?.onLowMemory()
    }

    override fun onPause() {
        super.onPause()

        _binding?.gMap?.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        _binding?.gMap?.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()
        _binding?.gMap?.onStop()
    }

    override fun onDestroyView() {
        super.onDestroyView()

        gMap = null
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding?.gMap?.onDestroy()
    }
}
