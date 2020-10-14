package ru.alexeystarchikov.moneywallet.Dialogs

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.location.Location
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.MapViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.repository.LocationRepository
import ru.alexeystarchikov.moneywallet.map.MapFragment
import ru.alexeystarchikov.moneywallet.map.huawei.HuaweiMapFragment
import ru.alexeystarchikov.moneywallet.map.NoServicesMapFragment
import javax.inject.Inject

class LocationSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var locationRepository: LocationRepository

    @Inject
    lateinit var viewModelFactory: ViewModelFactory

    private val locationObserver: LocationObserver? = null
    private var mLocationSelectionDialogListener: LocationSelectionDialogListener? = null

    //private ExtensionMap mMap;
    private var mLatitude: Double? = null
    private var mLongitude: Double? = null
    private var mChanged = false

    //private Marker mMarker;
    interface LocationSelectionDialogListener {
        fun onLocationSelected(latitude: Double, longitude: Double)
    }

    fun setOnLocationSelectionDialogListener(listener: LocationSelectionDialogListener?) {
        mLocationSelectionDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val mapFragment = MapFragment.newInstance()
        setupDialog(mapFragment.requireView(), savedInstanceState ?: arguments)
        return AlertDialog.Builder(context)
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, which: Int ->
                    if (mLocationSelectionDialogListener != null && mChanged) {
                        mLocationSelectionDialogListener!!.onLocationSelected(mLatitude!!, mLongitude!!)
                    }
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, which: Int -> dialogInterface.dismiss() }
                .setView(mapFragment.view)
                .create()
    }

    private fun setupDialog(dialogView: View, bundle: Bundle?) {
        if (bundle != null && bundle.containsKey(ARG_LATITUDE) && bundle.containsKey(ARG_LONGITUDE)) {
            mLatitude = bundle.getDouble(ARG_LATITUDE)
            mLongitude = bundle.getDouble(ARG_LONGITUDE)
            mChanged = bundle.containsKey(FIELD_CHANGED) && bundle.getBoolean(FIELD_CHANGED, false)
        } else {
            mChanged = false
        }

//        MapView mapView = dialogView.findViewById(R.id.mapView);
//        mapView.onCreate(bundle);
//        mapView.onResume();
//        mapView.getMapAsync(googleMap -> {
//            mMap = googleMap;
//            mMap.setMapType(ExtensionMap.getMAP_TYPE_NORMAL());
//            mMap.setMyLocationEnabled(true);
//            if (mMap.getUiSettings() != null)
//                mMap.getUiSettings().setMyLocationButtonEnabled(true);
//            mMap.setOnMapClickListener(latLng -> {
//                if (locationObserver != null) {
//                    locationObserver.removeObserver(mLocationObserverOwner);
//                    locationObserver = null;
//                }
//                if (mMarker == null) {
//                    mMarker = mMap.addMarker(new MarkerOptions().position(latLng));
//                } else {
//                    mMarker.setPosition(latLng);
//                }
//                mChanged = true;
//                mLatitude = latLng.getLatitude();
//                mLongitude = latLng.getLongitude();
//            });
//            // Add a marker and move the camera
//            if (mLatitude != null && mLongitude != null) {
//                mMarker = mMap.addMarker(new MarkerOptions().position(new LatLng(mLatitude, mLongitude)));
//                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(mLatitude, mLongitude), ZOOM_LEVEL));
//            } else if (getContext() != null) {
//                locationRepository.getAvailableObserver(getContext(), true)
//                        .doOnSuccess(observer -> {
//                            locationObserver = observer;
//                            locationObserver.observe(this, mLocationObserverOwner);
//                        })
//                        .subscribe();
//                    }
//        });
    }

    private var mLocationObserver: LocationObserver? = null
    private val mLocationObserverOwner: Observer<Location?> = object : Observer<Location?> {
        override fun onChanged(location: Location?) {
            mLocationObserver!!.removeObserver(this)
            mLocationObserver = null
            //            if (mMarker == null && location != null) {
//                mMap.animateCamera(
//                        CameraUpdateFactory.newLatLngZoom(
//                                new LatLng(location.getLatitude(), location.getLongitude()),
//                                ZOOM_LEVEL
//                        )
//                );
//            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (mLatitude != null && mLongitude != null) {
            outState.putDouble(ARG_LATITUDE, mLatitude!!)
            outState.putDouble(ARG_LONGITUDE, mLongitude!!)
        }
        outState.putBoolean(FIELD_CHANGED, mChanged)
    }

    companion object {
        private val ARG_LATITUDE = LocationSelectionDialogFragment::class.java.name + ".LATITUDE"
        private val ARG_LONGITUDE = LocationSelectionDialogFragment::class.java.name + ".LONGITUDE"
        private const val FIELD_CHANGED = "CHANGED"
        private const val ZOOM_LEVEL = 17
        @JvmOverloads
        fun newInstance(latitude: Double? = null, longitude: Double? = null): LocationSelectionDialogFragment {
            val fragment = LocationSelectionDialogFragment()
            val args = Bundle()
            if (latitude != null && longitude != null) {
                args.putDouble(ARG_LATITUDE, latitude)
                args.putDouble(ARG_LONGITUDE, longitude)
            }
            fragment.arguments = args
            return fragment
        }
    }
}