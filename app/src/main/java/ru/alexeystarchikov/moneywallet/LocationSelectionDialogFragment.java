package ru.alexeystarchikov.moneywallet;

import android.app.AlertDialog;
import android.app.Dialog;
import android.arch.lifecycle.Observer;
import android.location.Location;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.DialogFragment;
import android.support.v4.app.FragmentManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.MapView;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.helpers.LocationObserver;

/**
 * Created by alexe on 20.11.2017.
 */

public class LocationSelectionDialogFragment extends DialogFragment {

    private static final String ARG_LATITUDE = LocationSelectionDialogFragment.class.getName() + ".LATITUDE";
    private static final String ARG_LONGITUDE = LocationSelectionDialogFragment.class.getName() + ".LONGITUDE";
    private static final int ZOOM_LEVEL = 17;

    private LocationSelectionDialogFragment.LocationSelectionDialogListener mLocationSelectionDialogListener;
    private GoogleMap mMap;
    private Double mLatitude;
    private Double mLongitude;
    private Marker mMarker;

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

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_location_selection, null);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getActivity())
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, which) -> {
                    if (mLocationSelectionDialogListener != null) {
                        mLocationSelectionDialogListener.onLocationSelected(mLatitude, mLongitude);
                    }
                    dialogInterface.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, which) -> {
                    dialogInterface.dismiss();
                })
                .setView(view)
                .create();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        if (bundle != null && bundle.containsKey(ARG_LATITUDE) && bundle.containsKey(ARG_LONGITUDE)) {
            mLatitude = bundle.getDouble(ARG_LATITUDE);
            mLongitude = bundle.getDouble(ARG_LONGITUDE);
        }

        MapView mapView = dialogView.findViewById(R.id.mapView);
        mapView.onCreate(bundle);
        mapView.onResume();
        mapView.getMapAsync(googleMap -> {
            mMap = googleMap;
            mMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
            mMap.setOnMapClickListener(latLng -> {
                if (mMarker == null) {
                    mLocationObserver.removeObserver(mLocationObserverOwner);
                    mLocationObserver = null;

                    mMarker = mMap.addMarker(new MarkerOptions().position(latLng));
                } else {
                    mMarker.setPosition(latLng);
                }
                mLatitude = latLng.latitude;
                mLongitude = latLng.longitude;
            });
            // Add a marker and move the camera
            if (mLatitude != null && mLongitude != null) {
                mMarker = mMap.addMarker(new MarkerOptions().position(new LatLng(mLatitude, mLongitude)));
                moveCamera(mLatitude, mLongitude);
            } else {
                mLocationObserver = new LocationObserver(getContext(), null);
                mLocationObserver.observe(this, mLocationObserverOwner);
            }
        });
    }

    private LocationObserver mLocationObserver;

    private Observer<Location> mLocationObserverOwner = new Observer<Location>() {
        @Override
        public void onChanged(@Nullable Location location) {
            mLocationObserver.removeObserver(this);
            mLocationObserver = null;
            if (mMarker == null) {
                mMarker = mMap.addMarker(new MarkerOptions().position(new LatLng(mLatitude, mLongitude)));
                if (location.getExtras() != null && location.getExtras().getByte("isTemp", (byte)0) == 0) {
                    mLatitude = location.getLatitude();
                    mLongitude = location.getLongitude();
                }
                moveCamera(location.getLatitude(), location.getLongitude());
            }
        }
    };

    private void moveCamera(double latitude, double longutude) {
        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(latitude, longutude), ZOOM_LEVEL));
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        if (mLatitude != null && mLongitude != null) {
            outState.putDouble(ARG_LATITUDE, mLatitude);
            outState.putDouble(ARG_LONGITUDE, mLongitude);
        }
    }

}
