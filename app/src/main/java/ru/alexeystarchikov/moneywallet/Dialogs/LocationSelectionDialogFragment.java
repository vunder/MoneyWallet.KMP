package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;

import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.Observer;

import android.location.Location;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.View;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver;
import ru.alexeystarchikov.moneywallet.domain.repository.LocationRepository;

public class LocationSelectionDialogFragment extends DialogFragment {

    private static final String ARG_LATITUDE = LocationSelectionDialogFragment.class.getName() + ".LATITUDE";
    private static final String ARG_LONGITUDE = LocationSelectionDialogFragment.class.getName() + ".LONGITUDE";
    private static final String FIELD_CHANGED = "CHANGED";
    private static final int ZOOM_LEVEL = 17;

    @Inject
    LocationRepository locationRepository;

    private LocationObserver locationObserver;
    private LocationSelectionDialogFragment.LocationSelectionDialogListener mLocationSelectionDialogListener;
    //private ExtensionMap mMap;
    private Double mLatitude;
    private Double mLongitude;
    private boolean mChanged;
    //private Marker mMarker;

    public interface LocationSelectionDialogListener {
        void onLocationSelected(double latitude, double longitude);
    }

    public void setOnLocationSelectionDialogListener(LocationSelectionDialogFragment.LocationSelectionDialogListener listener) {
        mLocationSelectionDialogListener = listener;
    }

    public LocationSelectionDialogFragment() {
    }

    public static LocationSelectionDialogFragment newInstance() {
        return newInstance(null, null);
    }

    public static LocationSelectionDialogFragment newInstance(Double latitude, Double longitude) {
        LocationSelectionDialogFragment fragment = new LocationSelectionDialogFragment();
        Bundle args = new Bundle();
        if (latitude != null && longitude != null) {
            args.putDouble(ARG_LATITUDE, latitude);
            args.putDouble(ARG_LONGITUDE, longitude);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ((App) getActivity().getApplication()).getAppComponent().inject(this);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_location_selection, null);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, which) -> {
                    if (mLocationSelectionDialogListener != null && mChanged) {
                        mLocationSelectionDialogListener.onLocationSelected(mLatitude, mLongitude);
                    }
                    dialogInterface.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, which) -> dialogInterface.dismiss())
                .setView(view)
                .create();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        if (bundle != null && bundle.containsKey(ARG_LATITUDE) && bundle.containsKey(ARG_LONGITUDE)) {
            mLatitude = bundle.getDouble(ARG_LATITUDE);
            mLongitude = bundle.getDouble(ARG_LONGITUDE);
            mChanged = bundle.containsKey(FIELD_CHANGED) && bundle.getBoolean(FIELD_CHANGED, false);
        } else {
            mChanged = false;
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

    private LocationObserver mLocationObserver;

    private Observer<Location> mLocationObserverOwner = new Observer<Location>() {
        @Override
        public void onChanged(@Nullable Location location) {
            mLocationObserver.removeObserver(this);
            mLocationObserver = null;
//            if (mMarker == null && location != null) {
//                mMap.animateCamera(
//                        CameraUpdateFactory.newLatLngZoom(
//                                new LatLng(location.getLatitude(), location.getLongitude()),
//                                ZOOM_LEVEL
//                        )
//                );
//            }
        }
    };

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        if (mLatitude != null && mLongitude != null) {
            outState.putDouble(ARG_LATITUDE, mLatitude);
            outState.putDouble(ARG_LONGITUDE, mLongitude);
        }
        outState.putBoolean(FIELD_CHANGED, mChanged);
    }

}
