package ru.alexeystarchikov.moneywallet.map

import android.app.Dialog
import android.content.DialogInterface
import android.location.Location
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Observer
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import javax.inject.Inject

abstract class LocationSelectionDialogFragmentBase : DialogFragment() {
    private val locationObserverOwner: Observer<Location> =
        Observer {
            if (it == null)
                return@Observer

            currentLocation = it
            if (needMoveCamera) {
                moveCameraTo(it.latitude, it.longitude)
                needMoveCamera = false
            }
//            lifecycle.removeObserver(locationObserver)
            locationObserver.removeObservers(this)
        }

    private var locationSelectionDialogListener: ((latitude: Double, longitude: Double) -> Unit)? =
        null
    private var mChanged = false
    protected var mLatitude: Double? = null
    protected var mLongitude: Double? = null
    protected var needMoveCamera = false
    protected var currentLocation: Location? = null

    @Inject
    lateinit var locationObserver: LocationObserver

    protected fun setLocation(latitude: Double, longitude: Double) {
        mLatitude = latitude
        mLongitude = longitude
        mChanged = true
    }

    fun setOnLocationSelectionDialogListener(listener: ((latitude: Double, longitude: Double) -> Unit)?) {
        locationSelectionDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)

        loadFromBundle(savedInstanceState)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        if (savedInstanceState?.containsKey(ARG_LATITUDE) != true) {
            locationObserver.observe(this, locationObserverOwner)
//            lifecycle.addObserver(locationObserver)
        }

        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                if (mChanged) {
                    locationSelectionDialogListener?.invoke(mLatitude!!, mLongitude!!)
                }
                dialogInterface.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
            .setView(bindingView())
            .create()
    }

    @Suppress("DEPRECATION")
    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        setupDialog(savedInstanceState ?: arguments)
    }

    override fun onDestroy() {
//        lifecycle.removeObserver(locationObserver)
        locationObserver.removeObservers(this)
        super.onDestroy()
    }

    protected open fun setupDialog(bundle: Bundle?) {
        loadFromBundle(bundle)
    }

    protected abstract fun bindingView(): View

    protected abstract fun moveCameraTo(lat: Double, lon: Double)

    private fun loadFromBundle(bundle: Bundle?) {
        if (bundle != null) {
            mLatitude =
                if (bundle.containsKey(ARG_LATITUDE)) bundle.getDouble(ARG_LATITUDE) else null
            mLongitude =
                if (bundle.containsKey(ARG_LONGITUDE)) bundle.getDouble(ARG_LONGITUDE) else null
        } else {
            mLatitude = null
            mLongitude = null
        }
        mChanged = bundle?.getBoolean(FIELD_CHANGED, false) ?: false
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
        val ARG_LATITUDE = LocationSelectionDialogFragmentBase::class.java.name + ".LATITUDE"
        val ARG_LONGITUDE = LocationSelectionDialogFragmentBase::class.java.name + ".LONGITUDE"
        val ARG_TEMP = LocationSelectionDialogFragmentBase::class.java.name + ".TEMP"
        private const val FIELD_CHANGED = "CHANGED"
        const val ZOOM_LEVEL = 17f

        fun newInstance(
            latitude: Double? = null,
            longitude: Double? = null,
            temp: Boolean = true
        ): LocationSelectionDialogFragmentBase {
            val fragment = LocationSelectionDialogFragment()
            fragment.arguments = Bundle().apply {
                putBoolean(ARG_TEMP, temp)
                if (latitude != null && longitude != null) {
                    putDouble(ARG_LATITUDE, latitude)
                    putDouble(ARG_LONGITUDE, longitude)
                }
            }
            return fragment
        }
    }
}
