package ru.alexeystarchikov.moneywallet.map

import android.os.Bundle
import androidx.fragment.app.DialogFragment

open class LocationSelectionDialogFragmentBase : DialogFragment() {
    protected var locationSelectionDialogListener: ((latitude: Double, longitude: Double) -> Unit)? =
        null
    protected var mLatitude: Double? = null
    protected var mLongitude: Double? = null
    protected var mChanged = false

    fun setOnLocationSelectionDialogListener(listener: ((latitude: Double, longitude: Double) -> Unit)?) {
        locationSelectionDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mLatitude = savedInstanceState?.getDouble(ARG_LATITUDE)
        mLongitude = savedInstanceState?.getDouble(ARG_LONGITUDE)
        mChanged = savedInstanceState?.getBoolean(FIELD_CHANGED, false) ?: false
    }

    @Suppress("DEPRECATION")
    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        setupDialog(savedInstanceState ?: arguments)
    }

    protected open fun setupDialog(bundle: Bundle?) {
        mLatitude = bundle?.getDouble(ARG_LATITUDE)
        mLongitude = bundle?.getDouble(ARG_LONGITUDE)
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
