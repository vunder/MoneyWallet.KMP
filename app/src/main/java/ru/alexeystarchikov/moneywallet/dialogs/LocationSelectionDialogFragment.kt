package ru.alexeystarchikov.moneywallet.dialogs

import android.Manifest
import android.app.Dialog
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.fragment.app.DialogFragment
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogLocationSelectionBinding
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.visible

class LocationSelectionDialogFragment : DialogFragment(),
        com.google.android.gms.maps.OnMapReadyCallback,
        com.huawei.hms.maps.OnMapReadyCallback {
    private var locationSelectionDialogListener: ((latitude: Double, longitude: Double) -> Unit)? = null

    private var _binding: DialogLocationSelectionBinding? = null
    private val binding get() = _binding!!
    private var mLatitude: Double? = null
    private var mLongitude: Double? = null
    private var mChanged = false
    private var gMapView: com.google.android.gms.maps.MapView? = null
    private var gMap: com.google.android.gms.maps.GoogleMap? = null
    private var gMarker: com.google.android.gms.maps.model.Marker? = null
    private var hMapView: com.huawei.hms.maps.MapView? = null
    private var hMap: com.huawei.hms.maps.HuaweiMap? = null
    private var hMarker: com.huawei.hms.maps.model.Marker? = null

    fun setOnLocationSelectionDialogListener(listener: ((latitude: Double, longitude: Double) -> Unit)?) {
        locationSelectionDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mLatitude = savedInstanceState?.getDouble(ARG_LATITUDE)
        mLongitude = savedInstanceState?.getDouble(ARG_LONGITUDE)
        mChanged = savedInstanceState?.getBoolean(FIELD_CHANGED, false) ?: false

        _binding = DialogLocationSelectionBinding.inflate(LayoutInflater.from(context))
        gMapView = null
        hMapView = null
        when ((savedInstanceState ?: arguments)?.getInt(ARG_SERVICE)) {
            MobileServiceType.Google.ordinal -> {
                binding.gMap.visibility = View.VISIBLE
                gMapView = binding.gMap
            }
            MobileServiceType.Huawei.ordinal -> {
                binding.hMap.visibility = View.VISIBLE
                hMapView = binding.hMap
            }
            else -> binding.noServices.visibility = View.VISIBLE
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        setupDialog(savedInstanceState ?: arguments)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(requireContext())
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                    if (mChanged) {
                        locationSelectionDialogListener?.invoke(mLatitude!!, mLongitude!!)
                    }
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
                .setView(binding.root)
                .create()
    }

    private fun setupDialog(bundle: Bundle?) {
        mLatitude = bundle?.getDouble(ARG_LATITUDE)
        mLongitude = bundle?.getDouble(ARG_LONGITUDE)
        mChanged = bundle?.getBoolean(FIELD_CHANGED, false) ?: false

        if (binding.gMap.visible()) {
            binding.gMap.onCreate(bundle)
            binding.gMap.getMapAsync(this)
        } else if (binding.hMap.visible()) {
            binding.hMap.onCreate(bundle?.getBundle("MapViewBundleKey"))
            binding.hMap.getMapAsync(this)
        }
    }

    override fun onMapReady(map: com.google.android.gms.maps.GoogleMap) {
        gMap = map

        map.uiSettings.isZoomControlsEnabled = true
        map.uiSettings.isMyLocationButtonEnabled = true
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
            map.isMyLocationEnabled = true

        if (mLatitude != null && mLongitude != null) {
            val gLatLng = com.google.android.gms.maps.model.LatLng(mLatitude!!, mLongitude!!)
            map.moveCamera(com.google.android.gms.maps.CameraUpdateFactory.newLatLngZoom(gLatLng, ZOOM_LEVEL))
            val alpha = if (arguments?.getBoolean(ARG_TEMP) != false) 0.6f else 1f
            gMarker = map.addMarker(com.google.android.gms.maps.model.MarkerOptions().position(gLatLng).alpha(alpha))
        }

        map.setOnMapClickListener {
            if (gMarker == null) {
                gMarker = gMap?.addMarker(com.google.android.gms.maps.model.MarkerOptions().position(it))
            } else {
                gMarker?.position = it
                gMarker?.alpha = 1f
            }
            mChanged = true
            mLatitude = it.latitude
            mLongitude = it.longitude
        }
    }

    override fun onMapReady(map: com.huawei.hms.maps.HuaweiMap) {
        hMap = map

        map.uiSettings.isZoomControlsEnabled = true
        map.uiSettings.isMyLocationButtonEnabled = true
        map.isMyLocationEnabled = true

        if (mLatitude != null && mLongitude != null) {
            val hLatLng = com.huawei.hms.maps.model.LatLng(mLatitude!!, mLongitude!!)
            map.moveCamera(com.huawei.hms.maps.CameraUpdateFactory.newLatLngZoom(hLatLng, ZOOM_LEVEL))
            val alpha = if (arguments?.getBoolean(ARG_TEMP) != false) 0.6f else 1f
            hMarker = map.addMarker(com.huawei.hms.maps.model.MarkerOptions().position(hLatLng).alpha(alpha))
        }

        map.setOnMapClickListener {
            if (hMarker == null) {
                hMarker = hMap?.addMarker(com.huawei.hms.maps.model.MarkerOptions().position(it))
            } else {
                hMarker?.position = it
                hMarker?.alpha = 1f
            }
            mChanged = true
            mLatitude = it.latitude
            mLongitude = it.longitude
        }
    }

    override fun onStart() {
        super.onStart()
        gMapView?.onStart()
        hMapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        gMapView?.onResume()
        hMapView?.onResume()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        gMapView?.onLowMemory()
        hMapView?.onLowMemory()
    }

    override fun onPause() {
        super.onPause()
        gMapView?.onPause()
        hMapView?.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        gMapView?.onSaveInstanceState(outState)
        hMapView?.onSaveInstanceState(outState)
        if (mLatitude != null && mLongitude != null) {
            outState.putDouble(ARG_LATITUDE, mLatitude!!)
            outState.putDouble(ARG_LONGITUDE, mLongitude!!)
        }
        outState.putBoolean(FIELD_CHANGED, mChanged)
    }

    override fun onStop() {
        super.onStop()
        gMapView?.onStop()
        hMapView?.onStop()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
        gMapView?.onDestroy()
        hMapView?.onDestroy()
    }

    companion object {
        val ARG_SERVICE = LocationSelectionDialogFragment::class.java.name + ".SERVICE"
        val ARG_LATITUDE = LocationSelectionDialogFragment::class.java.name + ".LATITUDE"
        val ARG_LONGITUDE = LocationSelectionDialogFragment::class.java.name + ".LONGITUDE"
        val ARG_TEMP = LocationSelectionDialogFragment::class.java.name + ".TEMP"
        private const val FIELD_CHANGED = "CHANGED"
        private const val ZOOM_LEVEL = 17f

        fun newInstance(serviceType: MobileServiceType?, latitude: Double? = null, longitude: Double? = null, temp: Boolean = true): LocationSelectionDialogFragment {
            val fragment = LocationSelectionDialogFragment()
            fragment.arguments = Bundle().apply {
                putBoolean(ARG_TEMP, temp)
                if (serviceType != null)
                    putInt(ARG_SERVICE, serviceType.ordinal)
                if (latitude != null && longitude != null) {
                    putDouble(ARG_LATITUDE, latitude)
                    putDouble(ARG_LONGITUDE, longitude)
                }
            }
            return fragment
        }
    }
}
