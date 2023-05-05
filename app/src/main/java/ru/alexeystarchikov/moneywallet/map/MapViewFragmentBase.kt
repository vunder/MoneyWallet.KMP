package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

abstract class MapViewFragmentBase : FragmentBase(), MenuProvider {
    protected val mViewModel: MapViewModel by activityViewModels()
    private var mMapItem: MenuItem? = null
    protected var mFormatter: SimpleDateFormat? = null

    private val mLocationPermissionObserver =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions())
        { allow ->
            if (allow.values.all { it }) {
                lookupForLocation()
            }
        }

    private val mLocationObserverOwner: Observer<Location?> =
        Observer {
            if (it == null)
                return@Observer

            mCurrentLocation = it
            if (mNeedMoveCamera) {
                moveCameraToCurrentLocation()
            }

            mLocationObserver.removeObservers(requireActivity())
            lifecycle.removeObserver(mLocationObserver)
        }

    private var mNeedMoveCamera = true
    private var mCurrentLocation: Location? = null

    @Inject
    lateinit var mLocationObserver: LocationObserver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycle.addObserver(mLocationObserver)
        mLocationObserver.observe(requireActivity(), mLocationObserverOwner)
        lookupForLocation()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_mapview, menu)
        mMapItem = menu.findItem(R.id.map)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        menuItem.isChecked = true
        when (menuItem.itemId) {
            R.id.map_view_markers -> {
                mMapItem?.setTitle(R.string.transactions_on_map_heatmap)
                mMapItem?.setIcon(R.drawable.ic_map_heatmap_24)
                mViewModel.viewMarkers()
            }

            R.id.map_view_heat -> {
                mMapItem?.setTitle(R.string.transactions_on_map_markers)
                mMapItem?.setIcon(R.drawable.ic_map_markers_black_24dp)
                mViewModel.viewHeatmap()
            }
        }
        return true
    }

    override fun onDestroyView() {
        lifecycle.removeObserver(mLocationObserver)
        mLocationObserver.removeObservers(requireActivity())

        super.onDestroyView()
    }

    protected fun observeMapData() {
        moveCameraToCurrentLocation()
        lifecycleScope.launch {
            val dateFormat = PreferencesHelper.getTransactionDateFormat(requireContext())
            mFormatter = SimpleDateFormat(dateFormat, Locale.getDefault())
            mViewModel.mode
                .onEach { onMapModeChanged(it) }
                .flatMapLatest { mode -> mViewModel.data.map { mode to it } }
                .collect { (mode, transactions) ->
                    val points = transactions
                        .map { GeoPos(it.location.latitude, it.location.longitude) to it }
                    if (mode == MapMode.Markers) {
                        drawMarkers(points)
                    } else if (mode == MapMode.Heatmap) {
                        drawHeatmap(points)
                    }
                }
        }
    }

    protected abstract fun doMoveMapCamera(lat: Double, lon: Double)
    protected abstract fun onMapModeChanged(mode: MapMode)
    protected abstract fun drawMarkers(points: List<Pair<GeoPos, TransactionInfo>>)
    protected abstract fun drawHeatmap(points: List<Pair<GeoPos, TransactionInfo>>)
    protected fun markerClicked(id: UUID) =
        requireContext().startActivity(TransactionActivity.newIntent(requireContext(), id))

    private fun lookupForLocation() {
        if (ActivityCompat.checkSelfPermission(
                requireActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_DENIED
            && ActivityCompat.checkSelfPermission(
                requireActivity(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_DENIED
        ) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(
                    requireActivity(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
                || ActivityCompat.shouldShowRequestPermissionRationale(
                    requireActivity(),
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            ) {
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.dialog_permissions_location_request_title)
                    .setMessage(R.string.dialog_permissions_location_request_message)
                    .setPositiveButton(R.string.dialog_permissions_request) { _: DialogInterface?, _: Int ->
                        mLocationPermissionObserver.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                    .setNegativeButton(R.string.dialog_permissions_deny, null)
                    .show()
            } else {
                mLocationPermissionObserver.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
            return
        }

        mLocationObserver.enable()
    }

    private fun moveCameraToCurrentLocation() {
        if (mCurrentLocation != null) {
            doMoveMapCamera(mCurrentLocation!!.latitude, mCurrentLocation!!.longitude)
            mNeedMoveCamera = false
        }
    }
}
