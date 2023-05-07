//package ru.alexeystarchikov.moneywallet.map
//
//import android.os.Bundle
//import android.view.LayoutInflater
//import android.view.View
//import ru.alexeystarchikov.moneywallet.databinding.DialogLocationSelectionBinding
//import ru.rustore.geo.data.*
//
//class LocationSelectionDialogFragment : LocationSelectionDialogFragmentBase() {
//    private var _binding: DialogLocationSelectionBinding? = null
//    private val binding get() = _binding!!
//    private var ruMarker: MarkerEntity? = null
//    private var ruMap: ru.rustore.geo.Map? = null
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//
//        _binding = DialogLocationSelectionBinding.inflate(LayoutInflater.from(context))
//    }
//
//    override fun bindingView(): View = binding.root
//
//    override fun setupDialog(bundle: Bundle?) {
//        super.setupDialog(bundle)
//
//        binding.mapView.getMapAsync { map ->
//            ruMap = map
//
//            if (mLatitude != null && mLongitude != null) {
//                moveCameraTo(mLatitude!!, mLongitude!!)
////                val alpha = if (arguments?.getBoolean(ARG_TEMP) != false) 0.6f else 1f
//                ruMarker = MarkerEntity(
//                    "point",
//                    MapLocation(mLatitude, mLongitude),
//                    PresetSrc(MarkerImage.Pin)
//                )
//                map.addMarker(ruMarker!!)
//            } else if (currentLocation != null) {
//                moveCameraTo(currentLocation!!.latitude, currentLocation!!.longitude)
//            } else {
//                needMoveCamera = true
//            }
//
//            map.setOnMapClickListener { location, _ ->
//                if (ruMarker == null) {
//                    ruMarker = MarkerEntity(
//                        "point",
//                        MapLocation(location.latitude, location.longitude),
//                        PresetSrc(MarkerImage.Pin)
//                    )
//                    map.addMarker(ruMarker!!)
//                } else {
//                    map.moveMarker("point", location, false, 1.0)
////                    ruMarker?.alpha = 1f
//                }
//                setLocation(location.latitude ?: 0.0, location.longitude ?: 0.0)
//            }
//        }
//    }
//
//    override fun moveCameraTo(lat: Double, lon: Double) {
//        ruMap?.flyTo(LatLon(lat, lon), false)
//    }
//
//    override fun onDestroyView() {
//        super.onDestroyView()
//
//        ruMap = null
//        _binding = null
//    }
//
//}
