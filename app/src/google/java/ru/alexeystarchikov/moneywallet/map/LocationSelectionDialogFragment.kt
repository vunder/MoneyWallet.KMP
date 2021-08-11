package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.app.Dialog
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogLocationSelectionBinding
import ru.alexeystarchikov.moneywallet.dialogs.LocationSelectionDialogFragment

class LocationSelectionDialogFragment : LocationSelectionDialogFragmentBase(), OnMapReadyCallback {
    private var _binding: DialogLocationSelectionBinding? = null
    private val binding get() = _binding!!
    private var gMap: GoogleMap? = null
    private var gMarker: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = DialogLocationSelectionBinding.inflate(LayoutInflater.from(context))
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

    override fun setupDialog(bundle: Bundle?) {
        super.setupDialog(bundle)

        binding.gMap.onCreate(bundle)
        binding.gMap.getMapAsync(this)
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
            val gLatLng = LatLng(mLatitude!!, mLongitude!!)
            map.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                    gLatLng,
                    ZOOM_LEVEL
                )
            )
            val alpha =
                if (arguments?.getBoolean(ARG_TEMP) != false) 0.6f else 1f
            gMarker = map.addMarker(
                MarkerOptions().position(gLatLng).alpha(alpha)
            )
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
