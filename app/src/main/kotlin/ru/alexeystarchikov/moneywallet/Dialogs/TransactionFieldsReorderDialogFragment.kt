package ru.alexeystarchikov.moneywallet.Dialogs

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.os.Bundle
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogTransactionFieldsReorderBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper.ActionCompletionContract
import java.util.*

class TransactionFieldsReorderDialogFragment : DialogFragment() {
    private var onApplyListener: DialogInterface.OnClickListener? = null

    fun setOnApplyListener(listener: DialogInterface.OnClickListener?) {
        onApplyListener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogTransactionFieldsReorderBinding.inflate(LayoutInflater.from(context))
        val adapter = Adapter(context)
        val helper = TouchHelper(adapter)
        val touchHelper = ItemTouchHelper(helper)
        adapter.setTouchHelper(touchHelper)
        touchHelper.attachToRecyclerView(binding.recyclerView)
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
        return AlertDialog.Builder(context)
                .setCancelable(true)
                .setTitle(R.string.transaction_editor_reordering_fields)
                .setPositiveButton(R.string.dialog_ok) { di: DialogInterface?, w: Int ->
                    adapter.saveOrder(context)
                    if (onApplyListener != null) {
                        onApplyListener!!.onClick(di, w)
                    }
                }
                .setNegativeButton(R.string.dialog_cancel, null)
                .setView(binding.root)
                .create()
    }

    private class LayoutHolder(inflater: LayoutInflater, parent: ViewGroup?, layoutId: Int) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_transaction_fields_reorder, parent, false)) {
        var imageView: ImageView = itemView.findViewById(R.id.reorder_icon)

        init {
            val container = itemView.findViewById<LinearLayout>(R.id.container_layout)
            inflater.inflate(layoutId, container, true)
        }
    }

    private inner class Adapter(context: Context?) : RecyclerView.Adapter<LayoutHolder>(), ActionCompletionContract {
        private val layouts = intArrayOf(
                R.layout.transaction_field_date_time,
                R.layout.transaction_field_amount,
                R.layout.transaction_field_category,
                R.layout.transaction_field_receiver,
                R.layout.transaction_field_account,
                R.layout.transaction_field_confirmation_and_location,
                R.layout.transaction_field_memo,
                R.layout.transaction_field_project,
                R.layout.transaction_field_number,
                R.layout.transaction_field_contact,
                R.layout.transaction_field_tags
        )
        private val map: Map<String, Int> = hashMapOf(
                "DatePicker" to R.layout.transaction_field_date_time,
                "AmountTextBox" to R.layout.transaction_field_amount,
                "CategorySelect" to R.layout.transaction_field_category,
                "ReceiverSelect" to R.layout.transaction_field_receiver,
                "AccountSelect" to R.layout.transaction_field_account,
                "ConfirmationAndLocation" to R.layout.transaction_field_confirmation_and_location,
                "MemoEdit" to R.layout.transaction_field_memo,
                "ProjectSelect" to R.layout.transaction_field_project,
                "NumberEdit" to R.layout.transaction_field_number,
                "ContactEdit" to R.layout.transaction_field_contact,
                "TagsEdit" to R.layout.transaction_field_tags
        )

        private var touchHelper: ItemTouchHelper? = null
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LayoutHolder {
            return LayoutHolder(
                    LayoutInflater.from(context),
                    parent,
                    viewType
            )
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: LayoutHolder, position: Int) {
            val dateView = holder.itemView.findViewById<TextView>(R.id.transaction_edit_date)
            if (dateView != null) {
                val dateFormat = DateFormat.getDateFormat(context)
                dateView.text = dateFormat.format(Calendar.getInstance(Locale.getDefault()).time)
            }
            val timeView = holder.itemView.findViewById<TextView>(R.id.transaction_edit_time)
            if (timeView != null) {
                val dateFormat = DateFormat.getTimeFormat(context)
                timeView.text = dateFormat.format(Calendar.getInstance(Locale.getDefault()).time)
            }
            holder.imageView.setOnLongClickListener { true }
            holder.imageView.setOnTouchListener { _: View?, motionEvent: MotionEvent ->
                if (motionEvent.actionMasked == MotionEvent.ACTION_DOWN) {
                    touchHelper!!.startDrag(holder)
                }
                false
            }
        }

        override fun getItemViewType(position: Int): Int {
            return layouts[position]
        }

        override fun getItemCount(): Int {
            return layouts.size
        }

        fun setTouchHelper(touchHelper: ItemTouchHelper?) {
            this.touchHelper = touchHelper
        }

        override fun onViewMoved(oldPosition: Int, newPosition: Int) {
            val x = layouts[oldPosition]
            layouts[oldPosition] = layouts[newPosition]
            layouts[newPosition] = x
            notifyItemMoved(oldPosition, newPosition)
        }

        override fun onViewSwiped(position: Int) {}
        fun saveOrder(context: Context?) {
            if (context == null) return
            val reversedMap: MutableMap<Int?, String> = HashMap()
            for (key in map.keys) {
                reversedMap[map[key]] = key
            }
            val orderPrefs = context.getSharedPreferences(PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE)
            val editor = orderPrefs.edit()
            editor.clear()
            for (i in layouts.indices) {
                editor.putInt(reversedMap[layouts[i]], i)
            }
            editor.apply()
        }

        init {
            if (context != null) {
                val orderPrefs = context.getSharedPreferences(PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE)
                for (key in map.keys) {
                    val position = orderPrefs.getInt(key, -1)
                    val id = map[key]
                    if (position >= 0 && id != null) {
                        layouts[position] = id
                    }
                }
            }
        }
    }
}