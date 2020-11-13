package ru.alexeystarchikov.moneywallet.Dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatCheckBox
import androidx.appcompat.widget.AppCompatTextView
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.schedulers.Schedulers
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogReceiverSelectionBinding
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.rxExtensions.RxSearchView
import java.util.*
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern
import javax.inject.Inject

class BudgetReceiverSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var mSelectionDialogListener: ((List<Receiver?>) -> Unit)? = null
    private var mAdapter: ReceiverAdapter? = null
    private var mReceivers: List<Receiver?>? = null

    fun setOnBudgetReceiverSelectionDialogListener(listener: ((List<Receiver?>) -> Unit)?) {
        mSelectionDialogListener = listener
    }

    private fun raiseSelection(receivers: List<Receiver?>) {
        mSelectionDialogListener?.invoke(receivers)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogReceiverSelectionBinding.inflate(LayoutInflater.from(context))
        setupDialog(binding, (savedInstanceState ?: arguments)!!)
        return AlertDialog.Builder(requireContext())
                .setCancelable(true)
                .setView(binding.root)
                .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                    val receivers: MutableList<Receiver?> = ArrayList()
                    if (mAdapter!!.selected.contains(null)) {
                        receivers.add(null)
                    }
                    for (receiver in mReceivers!!) {
                        if (mAdapter!!.selected.contains(receiver!!.id)) {
                            receivers.add(receiver)
                        }
                    }
                    raiseSelection(receivers)
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.cancel() }
                .create()
    }

    private fun setupDialog(binding: DialogReceiverSelectionBinding, bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        val ids: MutableList<Int?> = ArrayList()
        if (bundle.containsKey(ARG_RECEIVERS)) {
            val stringIds = bundle.getString(ARG_RECEIVERS, "").split(Pattern.quote(",").toRegex()).toTypedArray()
            for (stringId in stringIds) {
                ids.add(if (stringId == "null") null else stringId.toInt())
            }
        }
        mAdapter = ReceiverAdapter(ids)
        binding.recyclerView.adapter = mAdapter
        if (context != null) {
            mDatabase
                    .receiverDao
                    .all
                    .observe(this, { receivers: List<Receiver?>? ->
                        if (ids.isEmpty() && receivers != null) {
                            ids.add(null)
                            for (receiver in receivers) {
                                ids.add(receiver!!.id)
                            }
                        }
                        mReceivers = receivers
                        mAdapter!!.setItems(mReceivers)
                    })
        }
        RxSearchView.queryTextChangeEvents(binding.searchView)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .doOnNext { searchText: String -> queryReceivers(searchText) }
                .subscribe()
    }

    private fun queryReceivers(searchText: String) {
        if (context != null) {
            mDatabase
                    .receiverDao
                    .getAll(searchText)
                    .observe(this, { receivers: List<Receiver?>? -> mAdapter!!.setItems(receivers) })
        }
    }

    private interface ReceiverListener {
        fun onCheckReceiver(receiver: Receiver?)
        fun onUncheckReceiver(receiver: Receiver?)
    }

    private inner class ReceiverHolder(inflater: LayoutInflater, parent: ViewGroup) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_selectable_receiver, parent, false)), View.OnClickListener {
        private var mReceiver: Receiver? = null
        private var mSelected = false
        private val mNameTextView: TextView = itemView.findViewById(R.id.receiver_name)
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.receiver_selector)
        private var mListener: ReceiverListener? = null

        fun bind(receiver: Receiver?, selected: Boolean, listener: ReceiverListener?) {
            mReceiver = receiver
            mSelected = selected
            mListener = listener
            mNameTextView.text = receiver?.name ?: getString(R.string.budget_receivers_empty)
            mNameTextView.setOnClickListener(this)
            mCheckBox.isChecked = selected
            mCheckBox.setOnClickListener(this)
            itemView.setOnClickListener {
                if (mSelected) {
                    mListener?.onCheckReceiver(mReceiver)
                } else {
                    mListener?.onUncheckReceiver(mReceiver)
                }
            }
        }

        fun unbind() {
            itemView.setOnClickListener(null)
            mNameTextView.setOnClickListener(null)
            mCheckBox.setOnClickListener(null)
        }

        override fun onClick(view: View) {
            if (view.javaClass == AppCompatTextView::class.java) {
                mSelected = !mSelected
                mCheckBox.isChecked = mSelected
                itemView.performClick()
            } else if (view.javaClass == AppCompatCheckBox::class.java) {
                mSelected = mCheckBox.isChecked
                itemView.performClick()
            }
        }

    }

    private inner class ReceiverAdapter(private val mSelected: MutableList<Int?>) : RecyclerView.Adapter<ReceiverHolder>() {
        private val mReceivers: MutableList<Receiver?> = ArrayList()

        override fun getItemCount(): Int {
            return mReceivers.size
        }

        override fun onBindViewHolder(holder: ReceiverHolder, position: Int) {
            val receiver = mReceivers[position]
            holder.bind(
                    receiver,
                    mSelected.contains(receiver?.id),
                    object : ReceiverListener {
                        override fun onCheckReceiver(receiver: Receiver?) {
                            val value = receiver?.id
                            if (!mSelected.contains(value)) mSelected.add(value)
                        }

                        override fun onUncheckReceiver(receiver: Receiver?) {
                            val value = receiver?.id
                            if (mSelected.contains(value)) mSelected.remove(value)
                        }
                    }
            )
        }

        override fun onViewRecycled(holder: ReceiverHolder) {
            holder.itemView.setOnClickListener(null)
            holder.unbind()
            super.onViewRecycled(holder)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiverHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ReceiverHolder(layoutInflater, parent)
        }

        fun setItems(receivers: List<Receiver?>?) {
            mReceivers.clear()
            mReceivers.add(null)
            mReceivers.addAll(receivers!!)
            notifyDataSetChanged()
        }

        val selected: List<Int?>
            get() = mSelected
    }

    companion object {
        private val ARG_RECEIVERS = BudgetReceiverSelectionDialogFragment::class.java.name + ".RECEIVERS"

        fun newInstance(receivers: List<Receiver?>?): BudgetReceiverSelectionDialogFragment {
            val fragment = BudgetReceiverSelectionDialogFragment()
            val args = Bundle()
            if (receivers?.isNotEmpty() == true) {
                val argument = receivers.joinToString(",") { it?.id?.toString() ?: "null" }
                args.putString(ARG_RECEIVERS, argument)
            }
            fragment.arguments = args
            return fragment
        }
    }
}
