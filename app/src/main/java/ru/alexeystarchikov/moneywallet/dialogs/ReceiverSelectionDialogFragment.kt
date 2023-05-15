package ru.alexeystarchikov.moneywallet.dialogs

import android.Manifest
import android.annotation.SuppressLint
import android.app.Dialog
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.databinding.DialogReceiverSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.ReceiverWithLocation
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@AndroidEntryPoint
class ReceiverSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var locationObserver: LocationObserver

    private var receiverSelectionDialogListener: ((Receiver) -> Unit)? = null
    private var adapter: ReceiverAdapter? = null
    private var adapterClosest: ClosestReceiverAdapter? = null
    private var locateReceiver = false
    private var latitude: Double? = null
    private var longitude: Double? = null
    private var _binding: DialogReceiverSelectionBinding? = null
    private val binding get() = _binding!!

    fun setOnReceiverSelectionDialogListener(listener: ((Receiver) -> Unit)?) {
        receiverSelectionDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (ActivityCompat.checkSelfPermission(
                requireActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                requireActivity(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            locateReceiver = arguments?.getBoolean(ARG_LOCATE_RECEIVER, false) ?: false
            latitude = arguments?.getDouble(ARG_LATITUDE)
            longitude = arguments?.getDouble(ARG_LONGITUDE)
        }
        locationObserver.checkLastKnowLocation = latitude == null || longitude == null
    }

    @SuppressLint("InflateParams")
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReceiverSelectionBinding.inflate(layoutInflater)
        setupDialog()
        return AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .create()
    }

    override fun onDestroy() {
        lifecycle.removeObserver(locationObserver)
        locationObserver.removeObservers(this)
        _binding = null
        receiverSelectionDialogListener = null
        super.onDestroy()
    }

    private fun setupDialog() {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        adapter = ReceiverAdapter()
        adapterClosest = ClosestReceiverAdapter()
        binding.recyclerView.adapter = ConcatAdapter(adapterClosest, adapter)
        val locationChannel = Channel<Location>()
        if (locateReceiver) {
            locationObserver.checkLastKnowLocation = latitude == null || longitude == null
            lifecycle.addObserver(locationObserver)
            locationObserver.observe(this) { t ->
                t?.let { lifecycleScope.launch { locationChannel.send(it) } }
            }
        }
        val initialLocation = Location("NULL")
        if (latitude != null && longitude != null) {
            initialLocation.provider = "DEF"
            initialLocation.latitude = latitude!!
            initialLocation.longitude = longitude!!
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    merge(
                        flowOf(""),
                        binding.searchView.queryTextChangeFlow()
                            .debounce(Settings.SEARCH_DELAY)
                            .distinctUntilChanged()
                    ),
                    merge(
                        flowOf(initialLocation),
                        locationChannel.receiveAsFlow()
                            .distinctUntilChanged { old, new ->
                                old.latitude == new.latitude &&
                                        old.longitude == new.longitude &&
                                        old.altitude == new.altitude &&
                                        old.accuracy == new.accuracy &&
                                        old.provider == new.provider
                            }
                            .onEach { location ->
                                val hasLocation = location.provider != "NULL"
                                latitude = if (hasLocation) location.latitude else null
                                longitude = if (hasLocation) location.longitude else null
                            })
                ) { text, location ->
                    Pair(text, location)
                }.collectLatest { pair ->
                    queryReceivers(pair.first)
                }
            }
        }
        val preferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
        if (preferences.getBoolean("activate_receiver_search", false)) {
            binding.searchView.isIconified = false
        }
        binding.toolbar.inflateMenu(R.menu.menu_receiver_selection)
        val addMenuItem = binding.toolbar.menu.findItem(R.id.receiver_add)
        addMenuItem.setOnMenuItemClickListener {
            lifecycleScope.launch {
                ReceiverDialogFragment.edit(parentFragmentManager, emptyGuid())
                    .filterNotNull()
                    .collect { setSelectedReceiver(it) }
            }
            true
        }
    }

    private fun queryReceivers(searchText: String) {
        var shift = 0
        if (searchText.isNotBlank()) {
            adapterClosest!!.setItems(ArrayList())
        } else if (locateReceiver && latitude != null && longitude != null) {
            val receivers = database.receiverDao.getClosestReceivers(latitude!!, longitude!!)
            shift = receivers.size
            adapterClosest!!.setLocation(latitude!!, longitude!!)
            adapterClosest!!.setItems(receivers)
        }
        lifecycleScope.launch {
            database.receiverDao.getAll(searchText)
                .collect { list ->
                    adapter!!.setItems(list)
                    val id = arguments?.getUUID(ARG_RECEIVER_ID)
                    if (id?.isNotEmpty() == true) {
                        for (i in list.indices) {
                            if (list[i].id == id) {
                                (binding.recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                                    i + shift,
                                    20
                                )
                                break
                            }
                        }
                    }
                }
        }
    }

    private fun setSelectedReceiver(receiver: Receiver) {
        receiverSelectionDialogListener?.invoke(receiver)
        dismiss()
    }

    private inner class ReceiverHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_simple_receiver,
                parent,
                false
            )
        ), View.OnClickListener {
        private val nameTextView: TextView
        private lateinit var receiver: Receiver

        fun bind(receiver: Receiver) {
            this.receiver = receiver
            nameTextView.text = this.receiver.name
        }

        override fun onClick(view: View) {
            setSelectedReceiver(receiver)
        }

        init {
            itemView.setOnClickListener(this)
            nameTextView = itemView.findViewById(R.id.receiver_name)
        }
    }

    private inner class ReceiverAdapter : RecyclerView.Adapter<ReceiverHolder>() {
        private val receivers: MutableList<Receiver> = ArrayList()
        override fun getItemCount(): Int {
            return receivers.size
        }

        override fun onBindViewHolder(holder: ReceiverHolder, position: Int) {
            val receiver = receivers[position]
            holder.bind(receiver)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiverHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ReceiverHolder(layoutInflater, parent)
        }

        fun setItems(receivers: List<Receiver>) {
            this.receivers.clear()
            this.receivers.addAll(receivers)
            notifyDataSetChanged()
        }
    }

    private inner class ClosestReceiverHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_closest_receiver,
                parent,
                false
            )
        ), View.OnClickListener {
        private val nameTextView: TextView
        private val distanceTextView: TextView
        private var receiver: ReceiverWithLocation? = null
        private val kilometerDistance = 1200

        fun bind(receiver: ReceiverWithLocation, latitude: Double, longitude: Double) {
            this.receiver = receiver
            nameTextView.text = this.receiver!!.name
            val d = getDistance(receiver.latitude, receiver.longitude, latitude, longitude)
            if (d < kilometerDistance) {
                distanceTextView.text = getString(R.string.receiver_distance_meters, d.toInt())
            } else {
                distanceTextView.text = getString(R.string.receiver_distance_kilometers, d / 1000.0)
            }
        }

        override fun onClick(view: View) {
            val r = Receiver()
            r.id = receiver!!.id
            r.name = receiver!!.name!!
            r.description = receiver!!.description
            setSelectedReceiver(r)
        }

        private fun getDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371e3 // metres
            val f1 = lat1 * Math.PI / 180 // φ, λ in radians
            val f2 = lat2 * Math.PI / 180
            val df = (lat2 - lat1) * Math.PI / 180
            val dl = (lon2 - lon1) * Math.PI / 180
            val a = sin(df / 2) * sin(df / 2) +
                    cos(f1) * cos(f2) *
                    sin(dl / 2) * sin(dl / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c // in metres
        }


        init {
            itemView.setOnClickListener(this)
            nameTextView = itemView.findViewById(R.id.receiver_name)
            distanceTextView = itemView.findViewById(R.id.distance)
        }
    }

    private inner class ClosestReceiverAdapter : RecyclerView.Adapter<ClosestReceiverHolder>() {
        private var receivers: List<ReceiverWithLocation> = ArrayList()
        private var latitude: Double? = null
        private var longitude: Double? = null
        override fun getItemCount(): Int {
            return receivers.size
        }

        override fun onBindViewHolder(holder: ClosestReceiverHolder, position: Int) {
            val receiver = receivers[position]
            holder.bind(receiver, latitude!!, longitude!!)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClosestReceiverHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ClosestReceiverHolder(layoutInflater, parent)
        }

        fun setItems(receivers: List<ReceiverWithLocation>) {
            val diffResult =
                DiffUtil.calculateDiff(ReceiverWithLocationDiffCallback(this.receivers, receivers))
            this.receivers = receivers.toList()
            diffResult.dispatchUpdatesTo(this)
        }

        fun setLocation(latitude: Double, longitude: Double) {
            this.latitude = latitude
            this.longitude = longitude
            notifyDataSetChanged()
        }

        private inner class ReceiverWithLocationDiffCallback(
            var oldItems: List<ReceiverWithLocation>,
            var newItems: List<ReceiverWithLocation>
        ) : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldItems.size

            override fun getNewListSize(): Int = newItems.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
                oldItems[oldItemPosition].id == newItems[newItemPosition].id

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
                oldItems[oldItemPosition].name == newItems[newItemPosition].name
        }
    }

    companion object {
        private val ARG_RECEIVER_ID =
            ReceiverSelectionDialogFragment::class.java.name + ".RECEIVER_ID"
        private val ARG_LOCATE_RECEIVER =
            ReceiverSelectionDialogFragment::class.java.name + ".LOCATE_RECEIVER"
        private val ARG_LATITUDE = ReceiverSelectionDialogFragment::class.java.name + ".LATITUDE"
        private val ARG_LONGITUDE = ReceiverSelectionDialogFragment::class.java.name + ".LONGITUDE"

        @JvmOverloads
        fun newInstance(
            receiver: Receiver?,
            locateReceiver: Boolean,
            latitude: Double? = null,
            longitude: Double? = null
        ): ReceiverSelectionDialogFragment {
            return newInstance(receiver?.id, locateReceiver, latitude, longitude)
        }

        @JvmOverloads
        fun newInstance(
            receiverId: UUID?,
            locateReceiver: Boolean,
            latitude: Double? = null,
            longitude: Double? = null
        ): ReceiverSelectionDialogFragment {
            val fragment = ReceiverSelectionDialogFragment()
            val args = Bundle()
            if (receiverId != null && receiverId.isNotEmpty()) args.putUUID(
                ARG_RECEIVER_ID,
                receiverId
            )
            args.putBoolean(ARG_LOCATE_RECEIVER, locateReceiver)
            if (latitude != null) args.putDouble(ARG_LATITUDE, latitude)
            if (longitude != null) args.putDouble(ARG_LONGITUDE, longitude)
            fragment.arguments = args
            return fragment
        }
    }
}
