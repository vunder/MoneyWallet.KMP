package ru.alexeystarchikov.moneywallet.Dialogs

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.MapViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory
import ru.alexeystarchikov.moneywallet.databinding.DialogLocationSelectionBinding
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.map.MapFragment
import javax.inject.Inject

class LocationSelectionDialogFragment : DialogFragment(),
        com.google.android.gms.maps.OnMapReadyCallback,
        com.huawei.hms.maps.OnMapReadyCallback {
    @Inject
    lateinit var viewModelFactory: ViewModelFactory

    private var locationSelectionDialogListener: ((latitude: Double, longitude: Double) -> Unit)? = null

    private var binding: DialogLocationSelectionBinding? = null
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

        (requireActivity().application as App).appComponent.inject(this)

        mLatitude = savedInstanceState?.getDouble(MapFragment.ARG_LATITUDE)
        mLongitude = savedInstanceState?.getDouble(MapFragment.ARG_LONGITUDE)
        mChanged = savedInstanceState?.getBoolean(FIELD_CHANGED, false) ?: false

        binding = DialogLocationSelectionBinding.inflate(LayoutInflater.from(context))
        ViewModelProvider(this, viewModelFactory)[MapViewModel::class.java].apply {
            mobileServiceType.observe(this@LocationSelectionDialogFragment, { result ->
                when (result.getOrNull()) {
                    MobileServiceType.Google -> binding?.gMap?.visibility = View.VISIBLE
                    MobileServiceType.Huawei -> binding?.hMap?.visibility = View.VISIBLE
                    else -> binding?.noServices?.visibility = View.VISIBLE
                }
                setupDialog(savedInstanceState ?: arguments)
            })
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(context)
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                    if (mChanged) {
                        locationSelectionDialogListener?.invoke(mLatitude!!, mLongitude!!)
                    }
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
                .setView(binding?.root)
                .create()
    }

    private fun setupDialog(bundle: Bundle?) {
        if (bundle != null && bundle.containsKey(MapFragment.ARG_LATITUDE) && bundle.containsKey(MapFragment.ARG_LONGITUDE)) {
            mLatitude = bundle.getDouble(MapFragment.ARG_LATITUDE)
            mLongitude = bundle.getDouble(MapFragment.ARG_LONGITUDE)
            mChanged = bundle.containsKey(FIELD_CHANGED) && bundle.getBoolean(FIELD_CHANGED, false)
        } else {
            mChanged = false
        }

        if (binding?.gMap?.visibility == View.VISIBLE) {
            binding?.gMap?.onCreate(bundle)
            binding?.gMap?.onResume()
            binding?.gMap?.getMapAsync(this)
        } else if (binding?.hMap?.visibility == View.VISIBLE) {
            binding?.hMap?.onCreate(bundle?.getBundle("MapViewBundleKey"))
            binding?.hMap?.onResume()
            binding?.hMap?.getMapAsync(this)
        }
    }

    @SuppressLint("MissingPermission")
    override fun onMapReady(map: com.google.android.gms.maps.GoogleMap) {
        gMap = map

        map.uiSettings.isZoomControlsEnabled = true
        map.uiSettings.isMyLocationButtonEnabled = true
        map.isMyLocationEnabled = true

        if (mLatitude != null && mLongitude != null) {
            val gLatLng = com.google.android.gms.maps.model.LatLng(mLatitude!!, mLongitude!!)
            map.moveCamera(com.google.android.gms.maps.CameraUpdateFactory.newLatLngZoom(gLatLng, ZOOM_LEVEL.toFloat()))
            val alpha = if (arguments?.getBoolean(MapFragment.ARG_TEMP) != false) 0.6f else 1f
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
            map.moveCamera(com.huawei.hms.maps.CameraUpdateFactory.newLatLngZoom(hLatLng, ZOOM_LEVEL.toFloat()))
            val alpha = if (arguments?.getBoolean(MapFragment.ARG_TEMP) != false) 0.6f else 1f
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
            outState.putDouble(MapFragment.ARG_LATITUDE, mLatitude!!)
            outState.putDouble(MapFragment.ARG_LONGITUDE, mLongitude!!)
        }
        outState.putBoolean(FIELD_CHANGED, mChanged)
    }

    override fun onStop() {
        super.onStop()
        gMapView?.onStop()
        hMapView?.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
        gMapView?.onDestroy()
        hMapView?.onDestroy()
    }

    companion object {
        private const val FIELD_CHANGED = "CHANGED"
        private const val ZOOM_LEVEL = 17

        @JvmOverloads
        fun newInstance(latitude: Double? = null, longitude: Double? = null, temp: Boolean = true): LocationSelectionDialogFragment {
            val fragment = LocationSelectionDialogFragment()
            val args = Bundle().apply {
                putBoolean(MapFragment.ARG_TEMP, temp)
            }
            if (latitude != null && longitude != null) {
                args.putDouble(MapFragment.ARG_LATITUDE, latitude)
                args.putDouble(MapFragment.ARG_LONGITUDE, longitude)
            }
            fragment.arguments = args
            return fragment
        }
    }
}