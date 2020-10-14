package ru.alexeystarchikov.moneywallet.Dialogs

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.location.Location
import android.os.Bundle
import android.view.View
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Observer
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.repository.LocationRepository
import ru.alexeystarchikov.moneywallet.map.MapFragment
import javax.inject.Inject

class LocationSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var locationRepository: LocationRepository

    private val locationObserver: LocationObserver? = null
    private var locationSelectionDialogListener: ((latitude: Double, longitude: Double) -> Unit)? = null

    //private ExtensionMap mMap;
    private var mLatitude: Double? = null
    private var mLongitude: Double? = null
    private var mChanged = false

    //private Marker mMarker;
    interface LocationSelectionDialogListener {
        fun onLocationSelected(latitude: Double, longitude: Double)
    }

    fun setOnLocationSelectionDialogListener(listener: ((latitude: Double, longitude: Double) -> Unit)?) {
        locationSelectionDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        if (savedInstanceState != null && savedInstanceState.containsKey(MapFragment.ARG_LATITUDE) && savedInstanceState.containsKey(MapFragment.ARG_LONGITUDE)) {
            mLatitude = savedInstanceState.getDouble(MapFragment.ARG_LATITUDE)
            mLongitude = savedInstanceState.getDouble(MapFragment.ARG_LONGITUDE)
            mChanged = savedInstanceState.containsKey(FIELD_CHANGED) && savedInstanceState.getBoolean(FIELD_CHANGED, false)
        } else {
            mChanged = false
        }

        val mapFragment = MapFragment.newInstance(mLatitude, mLongitude)
        setupDialog(mapFragment.requireView(), savedInstanceState ?: arguments)
        return AlertDialog.Builder(context)
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                    if (mChanged) {
                        locationSelectionDialogListener?.invoke(mLatitude!!, mLongitude!!)
                    }
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
                .setView(mapFragment.view)
                .create()
    }

    private fun setupDialog(dialogView: View, bundle: Bundle?) {
        if (bundle != null && bundle.containsKey(MapFragment.ARG_LATITUDE) && bundle.containsKey(MapFragment.ARG_LONGITUDE)) {
            mLatitude = bundle.getDouble(MapFragment.ARG_LATITUDE)
            mLongitude = bundle.getDouble(MapFragment.ARG_LONGITUDE)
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
            outState.putDouble(MapFragment.ARG_LATITUDE, mLatitude!!)
            outState.putDouble(MapFragment.ARG_LONGITUDE, mLongitude!!)
        }
        outState.putBoolean(FIELD_CHANGED, mChanged)
    }

    companion object {
        private const val FIELD_CHANGED = "CHANGED"
        private const val ZOOM_LEVEL = 17
        @JvmOverloads
        fun newInstance(latitude: Double? = null, longitude: Double? = null): LocationSelectionDialogFragment {
            val fragment = LocationSelectionDialogFragment()
            val args = Bundle()
            if (latitude != null && longitude != null) {
                args.putDouble(MapFragment.ARG_LATITUDE, latitude)
                args.putDouble(MapFragment.ARG_LONGITUDE, longitude)
            }
            fragment.arguments = args
            return fragment
        }
    }
}