package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.support.annotation.Nullable;
import android.support.v4.app.FragmentManager;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PermissionsHelper;

public class MapsActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private Double mLatitude;
    private Double mLongitude;

    private static final String EXTRA_LATITUDE = MapsActivity.class.getName() + ".LATITUDE";
    private static final String EXTRA_LONGITUDE = MapsActivity.class.getName() + ".LONGITUDE";

    public static Intent newIntent(Context packageContext, Double latitude, Double longitude) {
        Intent intent = new Intent(packageContext, MapsActivity.class);
        if (latitude != null && longitude != null) {
            intent.putExtra(EXTRA_LATITUDE, latitude);
            intent.putExtra(EXTRA_LONGITUDE, longitude);
        }
        return  intent;
    }

    @Override
    protected void onResume() {
        super.onResume();

        PermissionsHelper.requestPermissions(this);
//        GoogleApiAvailability apiAvailability = GoogleApiAvailability.getInstance();
//        int errorCode = apiAvailability.isGooglePlayServicesAvailable(this);
//        if (errorCode != ConnectionResult.SUCCESS) {
//            Dialog errorDialog = apiAvailability
//                    .getErrorDialog(this, errorCode, REQUEST_ERROR,
//                            dialogInterface -> {
//                                finish();
//                            });
//            errorDialog.show();
//        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppThemeHelper.changeTheme(this);
        setContentView(R.layout.activity_maps);

        if (savedInstanceState != null && savedInstanceState.containsKey(EXTRA_LATITUDE) && savedInstanceState.containsKey(EXTRA_LONGITUDE)) {
            mLatitude = savedInstanceState.getDouble(EXTRA_LATITUDE);
            mLongitude = savedInstanceState.getDouble(EXTRA_LONGITUDE);
        } else {
            Bundle extras = getIntent().getExtras();
            if (extras != null && extras.containsKey(EXTRA_LATITUDE) && extras.containsKey(EXTRA_LONGITUDE)) {
                mLatitude = extras.getDouble(EXTRA_LATITUDE);
                mLongitude = extras.getDouble(EXTRA_LONGITUDE);
            }
        }

        FragmentManager fm = getSupportFragmentManager();
        SupportMapFragment mapFragment = (SupportMapFragment) fm.findFragmentById(R.id.map);
        mapFragment.getMapAsync(this);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (mLatitude != null && mLongitude != null) {
            outState.putDouble(EXTRA_LATITUDE, mLatitude);
            outState.putDouble(EXTRA_LONGITUDE, mLongitude);
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        // Add a marker and move the camera
        if (mLatitude != null && mLongitude != null) {
            LatLng position = new LatLng(mLatitude, mLongitude);
            mMap.addMarker(new MarkerOptions().position(position));
            mMap.moveCamera(CameraUpdateFactory.newLatLng(position));
        }
    }

}
